package com.domanitech.accountability.modules.identity.user.service;

import com.domanitech.accountability.modules.audit.enums.AuditAction;
import com.domanitech.accountability.modules.audit.service.AuditService;
import com.domanitech.accountability.modules.identity.role.repository.RoleRepository;
import com.domanitech.accountability.modules.identity.user.entity.UserEntity;
import com.domanitech.accountability.modules.identity.user.entity.UserRoleEntity;
import com.domanitech.accountability.modules.identity.user.entity.UserRoleId;
import com.domanitech.accountability.modules.identity.user.mapper.UserMapper;
import com.domanitech.accountability.modules.identity.user.repository.UserRepository;
import com.domanitech.accountability.modules.identity.user.repository.UserRoleRepository;
import com.domanitech.accountability.modules.identity.user.request.ChangePasswordRequest;
import com.domanitech.accountability.modules.identity.user.request.UpdateProfileRequest;
import com.domanitech.accountability.modules.identity.user.request.UserRequest;
import com.domanitech.accountability.modules.identity.user.response.UserNameResponse;
import com.domanitech.accountability.modules.identity.user.response.UserResponse;
import com.domanitech.accountability.shared.exception.http.BadRequestException;
import com.domanitech.accountability.shared.exception.http.ConflictException;
import com.domanitech.accountability.shared.exception.http.NotFoundException;
import lombok.RequiredArgsConstructor;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;
import java.util.stream.Collectors;

/**
 * Serviço responsável pelas operações de gerenciamento de usuários, incluindo criação,
 * consulta, atualização de perfil, troca de senha e remoção, com registro de auditoria.
 */
@Service
@RequiredArgsConstructor
public class UserService {

    private final UserRepository     repository;
    private final UserRoleRepository userRoleRepository;
    private final RoleRepository     roleRepository;
    private final PasswordEncoder    encoder;
    private final AuditService       auditService;

    // ─── Queries ──────────────────────────────────────────────────────────────

    /**
     * Busca um usuário pelo seu endereço de e-mail.
     *
     * @param email endereço de e-mail do usuário
     * @return {@link UserResponse} com os dados do usuário encontrado
     * @throws NotFoundException se nenhum usuário for encontrado com o e-mail informado
     */
    public UserResponse findByEmail(String email) {
        UserEntity user = repository.findByEmail(email)
                .orElseThrow(() -> new NotFoundException("Usuário não encontrado"));
        return toResponse(user);
    }

    /**
     * Busca um usuário pelo seu identificador único.
     *
     * @param id UUID do usuário
     * @return {@link UserResponse} com os dados do usuário encontrado
     * @throws NotFoundException se nenhum usuário for encontrado com o ID informado
     */
    public UserResponse findById(UUID id) {
        return toResponse(findEntity(id));
    }

    /**
     * Retorna a lista completa de usuários cadastrados no sistema.
     *
     * @return lista de {@link UserResponse} com os dados de todos os usuários
     */
    public List<UserResponse> findAll() {
        return repository.findAll().stream()
                .map(this::toResponse)
                .collect(Collectors.toList());
    }

    /**
     * Retorna a lista simplificada de todos os usuários contendo apenas ID e nome de exibição,
     * utilizada em seletores e autocompletar da interface.
     *
     * @return lista de {@link UserNameResponse} com ID e username de todos os usuários
     */
    public List<UserNameResponse> findAllNames() {
        return repository.findAll().stream()
                .map(u -> new UserNameResponse(u.getId(), u.getUsername()))
                .collect(Collectors.toList());
    }

    // ─── Commands ─────────────────────────────────────────────────────────────

    /**
     * Cria um novo usuário, codifica sua senha, atribui automaticamente a role padrão {@code USER}
     * e registra a ação de auditoria.
     *
     * @param req dados do novo usuário (username, e-mail e senha)
     * @return {@link UserResponse} com os dados do usuário criado
     * @throws ConflictException se o e-mail informado já estiver em uso
     */
    @Transactional
    public UserResponse createUser(UserRequest req) {
        if (repository.existsByEmail(req.email())) {
            throw new ConflictException("Este e-mail já está em uso.");
        }

        UserEntity user = UserMapper.toEntity(req);
        user.setPassword(encoder.encode(req.password()));
        UserEntity saved = repository.save(user);

        // Auto-assign the default USER role
        roleRepository.findByName("USER").ifPresent(defaultRole ->
                userRoleRepository.save(UserRoleEntity.builder()
                        .id(new UserRoleId(saved.getId(), defaultRole.getId()))
                        .user(saved)
                        .role(defaultRole)
                        .build())
        );

        auditService.log(AuditAction.CREATE, "USER", saved.getId().toString(),
                "Usuário criado: " + saved.getUsername() + " (" + saved.getEmail() + ")");
        return toResponse(saved);
    }

    /**
     * Atualiza os dados de um usuário existente (username, e-mail e, opcionalmente, senha),
     * com validação de unicidade do e-mail e registro de auditoria.
     *
     * @param id  UUID do usuário a ser atualizado
     * @param req novos dados do usuário
     * @return {@link UserResponse} com os dados atualizados
     * @throws NotFoundException se o usuário não for encontrado
     * @throws ConflictException se o novo e-mail já estiver em uso por outro usuário
     */
    @Transactional
    public UserResponse updateUser(UUID id, UserRequest req) {
        UserEntity existing = findEntity(id);

        if (!existing.getEmail().equals(req.email()) && repository.existsByEmail(req.email())) {
            throw new ConflictException("Este e-mail já está em uso.");
        }

        existing.setUsername(req.username());
        existing.setEmail(req.email());

        if (req.password() != null && !req.password().isBlank()) {
            existing.setPassword(encoder.encode(req.password()));
        }

        UserEntity updated = repository.save(existing);
        auditService.log(AuditAction.UPDATE, "USER", id.toString(),
                "Usuário atualizado: " + updated.getUsername() + " (" + updated.getEmail() + ")");
        return toResponse(updated);
    }

    /**
     * Atualiza o perfil do usuário autenticado (username e telefone opcional).
     *
     * @param email e-mail do usuário autenticado
     * @param req   dados de atualização do perfil
     * @return {@link UserResponse} com os dados do perfil atualizado
     * @throws NotFoundException se o usuário não for encontrado com o e-mail informado
     */
    public UserResponse updateProfile(String email, UpdateProfileRequest req) {
        UserEntity user = repository.findByEmail(email)
                .orElseThrow(() -> new NotFoundException("Usuário não encontrado"));
        user.setUsername(req.username());
        if (req.phone() != null) user.setPhone(req.phone());
        return toResponse(repository.save(user));
    }

    /**
     * Altera a senha do usuário autenticado após validar a senha atual e registra a ação de auditoria.
     *
     * @param email e-mail do usuário autenticado
     * @param req   objeto contendo a senha atual e a nova senha desejada
     * @throws NotFoundException   se o usuário não for encontrado com o e-mail informado
     * @throws BadRequestException se a senha atual informada estiver incorreta
     */
    public void changePassword(String email, ChangePasswordRequest req) {
        UserEntity user = repository.findByEmail(email)
                .orElseThrow(() -> new NotFoundException("Usuário não encontrado"));
        if (!encoder.matches(req.currentPassword(), user.getPassword())) {
            throw new BadRequestException("Senha atual incorreta.");
        }
        user.setPassword(encoder.encode(req.newPassword()));
        repository.save(user);
        auditService.log(AuditAction.CHANGE_PASSWORD, "USER", user.getId().toString(),
                "Senha alterada: " + user.getEmail());
    }

    /**
     * Remove um usuário do sistema pelo ID e registra a ação de auditoria.
     *
     * @param id UUID do usuário a ser removido
     * @throws NotFoundException se o usuário não for encontrado com o ID informado
     */
    @Transactional
    public void deleteUser(UUID id) {
        UserEntity existing = findEntity(id);
        auditService.log(AuditAction.DELETE, "USER", id.toString(),
                "Usuário removido: " + existing.getUsername() + " (" + existing.getEmail() + ")");
        repository.delete(existing);
    }

    // ─── Private helpers ──────────────────────────────────────────────────────

    private UserEntity findEntity(UUID id) {
        return repository.findById(id)
                .orElseThrow(() -> new NotFoundException("Usuário não encontrado: " + id));
    }

    private UserResponse toResponse(UserEntity user) {
        List<String> roles = userRoleRepository.findByUser_Id(user.getId()).stream()
                .map(ur -> ur.getRole().getName())
                .toList();
        return UserMapper.toResponse(user, roles);
    }
}

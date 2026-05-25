package com.domanitech.accountability.modules.identity.role.service;

import com.domanitech.accountability.modules.audit.enums.AuditAction;
import com.domanitech.accountability.modules.audit.service.AuditService;
import com.domanitech.accountability.modules.identity.role.entity.RoleEntity;
import com.domanitech.accountability.modules.identity.role.mapper.RoleMapper;
import com.domanitech.accountability.modules.identity.role.repository.RoleRepository;
import com.domanitech.accountability.modules.identity.role.request.CreateRoleRequest;
import com.domanitech.accountability.modules.identity.role.response.RoleResponse;
import com.domanitech.accountability.shared.exception.http.ConflictException;
import com.domanitech.accountability.shared.exception.http.NotFoundException;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.UUID;

/**
 * Serviço responsável pelo gerenciamento de roles do sistema, oferecendo operações
 * de criação, consulta, atualização e remoção com registro de auditoria.
 */
@Service
@RequiredArgsConstructor
public class RoleService {

    private final RoleRepository repository;
    private final AuditService auditService;

    /**
     * Cria uma nova role no sistema, garantindo unicidade pelo nome.
     *
     * @param request dados da nova role (nome e descrição)
     * @return {@link RoleResponse} com os dados da role criada
     * @throws ConflictException se já existir uma role com o mesmo nome
     */
    public RoleResponse create(CreateRoleRequest request) {
        repository.findByName(request.name()).ifPresent(r -> {
            throw new ConflictException("Role '" + request.name() + "' já existe.");
        });

        RoleEntity role = RoleEntity.builder()
                .name(request.name())
                .description(request.description())
                .build();

        RoleEntity saved = repository.save(role);
        auditService.log(AuditAction.CREATE, "ROLE", saved.getId().toString(),
                "Role criada: " + saved.getName());
        return RoleMapper.toResponse(saved);
    }

    /**
     * Retorna a lista de todas as roles cadastradas no sistema.
     *
     * @return lista de {@link RoleResponse} com todas as roles
     */
    public List<RoleResponse> findAll() {
        return repository.findAll().stream()
                .map(RoleMapper::toResponse)
                .toList();
    }

    /**
     * Busca uma role pelo ID e retorna a entidade, utilizado internamente por outros serviços.
     *
     * @param id UUID da role
     * @return entidade {@link RoleEntity} encontrada
     * @throws NotFoundException se nenhuma role for encontrada com o ID informado
     */
    public RoleEntity findById(UUID id) {
        return repository.findById(id)
                .orElseThrow(() -> new NotFoundException("Role não encontrada: " + id));
    }

    /**
     * Busca uma role pelo ID e retorna o DTO de resposta.
     *
     * @param id UUID da role
     * @return {@link RoleResponse} com os dados da role encontrada
     * @throws NotFoundException se nenhuma role for encontrada com o ID informado
     */
    public RoleResponse findByIdAsResponse(UUID id) {
        return RoleMapper.toResponse(findById(id));
    }

    /**
     * Atualiza o nome e a descrição de uma role existente e registra a ação de auditoria.
     *
     * @param id      UUID da role a ser atualizada
     * @param request novos dados da role (nome e descrição)
     * @return {@link RoleResponse} com os dados atualizados
     * @throws NotFoundException se nenhuma role for encontrada com o ID informado
     */
    public RoleResponse update(UUID id, CreateRoleRequest request) {
        RoleEntity role = findById(id);
        role.setName(request.name());
        role.setDescription(request.description());
        RoleEntity saved = repository.save(role);
        auditService.log(AuditAction.UPDATE, "ROLE", id.toString(),
                "Role atualizada: " + saved.getName());
        return RoleMapper.toResponse(saved);
    }

    /**
     * Remove uma role do sistema pelo ID e registra a ação de auditoria.
     *
     * @param id UUID da role a ser removida
     * @throws NotFoundException se nenhuma role for encontrada com o ID informado
     */
    public void delete(UUID id) {
        RoleEntity role = findById(id);
        auditService.log(AuditAction.DELETE, "ROLE", id.toString(),
                "Role removida: " + role.getName());
        repository.deleteById(id);
    }
}

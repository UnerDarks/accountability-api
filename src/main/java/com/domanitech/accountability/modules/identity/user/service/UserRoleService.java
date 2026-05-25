package com.domanitech.accountability.modules.identity.user.service;

import com.domanitech.accountability.modules.audit.enums.AuditAction;
import com.domanitech.accountability.modules.audit.service.AuditService;
import com.domanitech.accountability.modules.identity.role.entity.RoleEntity;
import com.domanitech.accountability.modules.identity.role.repository.RoleRepository;
import com.domanitech.accountability.modules.identity.user.entity.UserEntity;
import com.domanitech.accountability.modules.identity.user.entity.UserRoleEntity;
import com.domanitech.accountability.modules.identity.user.entity.UserRoleId;
import com.domanitech.accountability.modules.identity.user.mapper.UserRoleMapper;
import com.domanitech.accountability.modules.identity.user.repository.UserRepository;
import com.domanitech.accountability.modules.identity.user.repository.UserRoleRepository;
import com.domanitech.accountability.modules.identity.user.response.UserRoleResponse;
import com.domanitech.accountability.shared.exception.http.ConflictException;
import com.domanitech.accountability.shared.exception.http.NotFoundException;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;

/**
 * Serviço responsável pelo gerenciamento das associações entre usuários e roles,
 * permitindo atribuir, remover e consultar as roles de um usuário com registro de auditoria.
 */
@Service
@RequiredArgsConstructor
public class UserRoleService {

    private final UserRoleRepository userRoleRepository;
    private final UserRepository     userRepository;
    private final RoleRepository     roleRepository;
    private final AuditService       auditService;

    /**
     * Atribui uma role a um usuário, validando se a associação já existe,
     * e registra a ação de auditoria.
     *
     * @param userId UUID do usuário que receberá a role
     * @param roleId UUID da role a ser atribuída
     * @throws ConflictException se a role já estiver atribuída ao usuário
     * @throws NotFoundException se o usuário ou a role não forem encontrados
     */
    @Transactional
    public void assignRole(UUID userId, UUID roleId) {
        if (userRoleRepository.existsByUser_IdAndRole_Id(userId, roleId)) {
            throw new ConflictException("Role já atribuída a este usuário.");
        }

        UserEntity user = userRepository.findById(userId)
                .orElseThrow(() -> new NotFoundException("Usuário não encontrado: " + userId));

        RoleEntity role = roleRepository.findById(roleId)
                .orElseThrow(() -> new NotFoundException("Role não encontrada: " + roleId));

        userRoleRepository.save(
                UserRoleEntity.builder()
                        .id(new UserRoleId(userId, roleId))
                        .user(user)
                        .role(role)
                        .build()
        );

        auditService.log(AuditAction.ASSIGN_ROLE, "USER_ROLE", userId.toString(),
                "Role '" + role.getName() + "' atribuída ao usuário: " + user.getUsername());
    }

    /**
     * Remove uma role previamente atribuída a um usuário e registra a ação de auditoria.
     *
     * @param userId UUID do usuário que terá a role removida
     * @param roleId UUID da role a ser removida
     * @throws NotFoundException se a associação usuário-role não for encontrada,
     *                           ou se o usuário ou a role não existirem
     */
    @Transactional
    public void removeRole(UUID userId, UUID roleId) {
        if (!userRoleRepository.existsByUser_IdAndRole_Id(userId, roleId)) {
            throw new NotFoundException("Associação usuário-role não encontrada.");
        }

        UserEntity user = userRepository.findById(userId)
                .orElseThrow(() -> new NotFoundException("Usuário não encontrado: " + userId));
        RoleEntity role = roleRepository.findById(roleId)
                .orElseThrow(() -> new NotFoundException("Role não encontrada: " + roleId));

        userRoleRepository.deleteByUser_IdAndRole_Id(userId, roleId);

        auditService.log(AuditAction.REMOVE_ROLE, "USER_ROLE", userId.toString(),
                "Role '" + role.getName() + "' removida do usuário: " + user.getUsername());
    }

    /**
     * Retorna a lista de roles atribuídas a um usuário.
     *
     * @param userId UUID do usuário
     * @return lista de {@link UserRoleResponse} com as roles do usuário
     */
    @Transactional(readOnly = true)
    public List<UserRoleResponse> getRoles(UUID userId) {
        return userRoleRepository.findByUser_Id(userId).stream()
                .map(UserRoleMapper::toResponse)
                .toList();
    }
}

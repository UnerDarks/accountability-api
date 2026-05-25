package com.domanitech.accountability.modules.identity.role.service;

import com.domanitech.accountability.modules.identity.permission.entity.PermissionEntity;
import com.domanitech.accountability.modules.identity.permission.mapper.PermissionMapper;
import com.domanitech.accountability.modules.identity.permission.repository.PermissionRepository;
import com.domanitech.accountability.modules.identity.permission.response.PermissionResponse;
import com.domanitech.accountability.modules.identity.role.entity.RoleEntity;
import com.domanitech.accountability.modules.identity.role.entity.RolePermission;
import com.domanitech.accountability.modules.identity.role.entity.RolePermissionId;
import com.domanitech.accountability.modules.identity.role.repository.RolePermissionRepository;
import com.domanitech.accountability.modules.identity.role.repository.RoleRepository;
import com.domanitech.accountability.shared.exception.http.ConflictException;
import com.domanitech.accountability.shared.exception.http.NotFoundException;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;

/**
 * Serviço responsável pelo gerenciamento das associações entre roles e permissões,
 * permitindo atribuir, remover e consultar as permissões de uma role específica.
 */
@Service
@RequiredArgsConstructor
public class RolePermissionService {

    private final RolePermissionRepository rolePermissionRepository;
    private final RoleRepository           roleRepository;
    private final PermissionRepository     permissionRepository;

    /**
     * Atribui uma permissão a uma role, validando se a associação já existe previamente.
     *
     * @param roleId       UUID da role que receberá a permissão
     * @param permissionId UUID da permissão a ser atribuída
     * @throws ConflictException se a permissão já estiver atribuída à role
     * @throws NotFoundException se a role ou a permissão não forem encontradas
     */
    @Transactional
    public void assignPermission(UUID roleId, UUID permissionId) {
        if (rolePermissionRepository.existsByRole_IdAndPermission_Id(roleId, permissionId)) {
            throw new ConflictException("Permissão já atribuída a esta role.");
        }

        RoleEntity role = roleRepository.findById(roleId)
                .orElseThrow(() -> new NotFoundException("Role não encontrada: " + roleId));

        PermissionEntity permission = permissionRepository.findById(permissionId)
                .orElseThrow(() -> new NotFoundException("Permissão não encontrada: " + permissionId));

        rolePermissionRepository.save(
                RolePermission.builder()
                        .id(new RolePermissionId(roleId, permissionId))
                        .role(role)
                        .permission(permission)
                        .build()
        );
    }

    /**
     * Remove uma permissão previamente atribuída a uma role.
     *
     * @param roleId       UUID da role que terá a permissão removida
     * @param permissionId UUID da permissão a ser removida
     * @throws NotFoundException se a associação role-permissão não for encontrada
     */
    @Transactional
    public void removePermission(UUID roleId, UUID permissionId) {
        if (!rolePermissionRepository.existsByRole_IdAndPermission_Id(roleId, permissionId)) {
            throw new NotFoundException("Associação role-permissão não encontrada.");
        }
        rolePermissionRepository.deleteByRole_IdAndPermission_Id(roleId, permissionId);
    }

    /**
     * Retorna a lista de permissões atribuídas a uma role específica.
     *
     * @param roleId UUID da role
     * @return lista de {@link PermissionResponse} com as permissões da role
     */
    @Transactional(readOnly = true)
    public List<PermissionResponse> getPermissionsByRole(UUID roleId) {
        return rolePermissionRepository.findByRole_Id(roleId).stream()
                .map(rp -> PermissionMapper.toResponse(rp.getPermission()))
                .toList();
    }
}

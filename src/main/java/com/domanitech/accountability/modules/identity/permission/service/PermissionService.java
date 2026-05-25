package com.domanitech.accountability.modules.identity.permission.service;

import com.domanitech.accountability.modules.audit.enums.AuditAction;
import com.domanitech.accountability.modules.audit.service.AuditService;
import com.domanitech.accountability.modules.identity.permission.entity.PermissionEntity;
import com.domanitech.accountability.modules.identity.permission.mapper.PermissionMapper;
import com.domanitech.accountability.modules.identity.permission.repository.PermissionRepository;
import com.domanitech.accountability.modules.identity.permission.request.CreatePermissionRequest;
import com.domanitech.accountability.modules.identity.permission.response.PermissionResponse;
import com.domanitech.accountability.shared.exception.http.ConflictException;
import com.domanitech.accountability.shared.exception.http.NotFoundException;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.UUID;

/**
 * Serviço responsável pelo gerenciamento de permissões granulares do sistema,
 * identificadas pelo triplo módulo:recurso:ação, com registro de auditoria nas operações de escrita.
 */
@Service
@RequiredArgsConstructor
public class PermissionService {

    private final PermissionRepository repository;
    private final AuditService auditService;

    /**
     * Cria uma nova permissão garantindo unicidade pela combinação de módulo, recurso e ação.
     *
     * @param req dados da nova permissão (módulo, recurso e ação)
     * @return {@link PermissionResponse} com os dados da permissão criada
     * @throws ConflictException se já existir uma permissão com a mesma combinação módulo:recurso:ação
     */
    public PermissionResponse create(CreatePermissionRequest req) {
        repository.findByModuleAndResourceAndAction(req.module(), req.resource(), req.action())
                .ifPresent(p -> {
                    throw new ConflictException("Permissão já existe: " + req.module() + ":" + req.resource() + ":" + req.action());
                });

        PermissionEntity permission = PermissionEntity.builder()
                .module(req.module())
                .resource(req.resource())
                .action(req.action())
                .build();

        PermissionEntity saved = repository.save(permission);
        auditService.log(AuditAction.CREATE, "PERMISSION", saved.getId().toString(),
                "Permissão criada: " + saved.getModule() + ":" + saved.getResource() + ":" + saved.getAction());
        return PermissionMapper.toResponse(saved);
    }

    /**
     * Retorna a lista de todas as permissões cadastradas no sistema.
     *
     * @return lista de {@link PermissionResponse} com todas as permissões
     */
    public List<PermissionResponse> findAll() {
        return repository.findAll()
                .stream()
                .map(PermissionMapper::toResponse)
                .toList();
    }

    /**
     * Busca uma permissão pelo ID.
     *
     * @param id UUID da permissão
     * @return {@link PermissionResponse} com os dados da permissão encontrada
     * @throws NotFoundException se nenhuma permissão for encontrada com o ID informado
     */
    public PermissionResponse findById(UUID id) {
        PermissionEntity permission = repository.findById(id)
                .orElseThrow(() -> new NotFoundException("Permissão não encontrada: " + id));
        return PermissionMapper.toResponse(permission);
    }

    /**
     * Remove uma permissão do sistema pelo ID e registra a ação de auditoria.
     *
     * @param id UUID da permissão a ser removida
     * @throws NotFoundException se nenhuma permissão for encontrada com o ID informado
     */
    public void delete(UUID id) {
        PermissionEntity permission = repository.findById(id)
                .orElseThrow(() -> new NotFoundException("Permissão não encontrada: " + id));
        auditService.log(AuditAction.DELETE, "PERMISSION", id.toString(),
                "Permissão removida: " + permission.getModule() + ":" + permission.getResource() + ":" + permission.getAction());
        repository.deleteById(id);
    }
}

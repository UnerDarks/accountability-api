package com.domanitech.accountability.modules.project.service;

import com.domanitech.accountability.modules.project.entity.ProjectEntity;
import com.domanitech.accountability.modules.project.enums.ProjectStatus;
import com.domanitech.accountability.modules.project.mapper.ProjectMapper;
import com.domanitech.accountability.modules.project.repository.ProjectRepository;
import com.domanitech.accountability.modules.project.request.CreateProjectRequest;
import com.domanitech.accountability.modules.project.request.UpdateProjectRequest;
import com.domanitech.accountability.modules.project.response.ProjectResponse;
import com.domanitech.accountability.shared.exception.http.ConflictException;
import com.domanitech.accountability.shared.exception.http.NotFoundException;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.ThreadLocalRandom;

/**
 * Serviço responsável pelo gerenciamento de projetos no sistema de prestação de contas.
 * Controla o ciclo de vida dos projetos, incluindo geração automática de código único e filtragem por status.
 */
@Service
@Slf4j
@RequiredArgsConstructor
public class ProjectService {

    private final ProjectRepository repository;

    /**
     * Cria um novo projeto com código único gerado automaticamente no formato {@code PRJ-YYYY-NNNN}.
     *
     * @param req dados necessários para criação do projeto
     * @return representação do projeto criado
     * @throws ConflictException caso já exista um projeto com o mesmo nome
     */
    @Transactional
    public ProjectResponse create(CreateProjectRequest req) {
        if (repository.existsByName(req.name())) {
            throw new ConflictException("Project '%s' already exists".formatted(req.name()));
        }
        String code = generateUniqueCode();
        ProjectEntity entity = ProjectMapper.toEntity(req, code);
        ProjectEntity saved = repository.save(entity);
        log.info("Project {} created — code: {}", saved.getName(), saved.getCode());
        return ProjectMapper.toResponse(saved);
    }

    /**
     * Retorna todos os projetos cadastrados, ordenados do mais recente para o mais antigo.
     *
     * @return lista de todos os projetos
     */
    @Transactional(readOnly = true)
    public List<ProjectResponse> listAll() {
        return repository.findAllByOrderByCreatedAtDesc()
                .stream()
                .map(ProjectMapper::toResponse)
                .toList();
    }

    /**
     * Retorna apenas os projetos com status {@code ACTIVE}, ordenados do mais recente para o mais antigo.
     *
     * @return lista de projetos ativos
     */
    @Transactional(readOnly = true)
    public List<ProjectResponse> listActive() {
        return repository.findByStatusOrderByCreatedAtDesc(ProjectStatus.ACTIVE)
                .stream()
                .map(ProjectMapper::toResponse)
                .toList();
    }

    /**
     * Busca um projeto pelo seu identificador único.
     *
     * @param id identificador do projeto
     * @return representação do projeto encontrado
     * @throws NotFoundException caso o projeto não seja encontrado
     */
    @Transactional(readOnly = true)
    public ProjectResponse findById(UUID id) {
        return ProjectMapper.toResponse(getOrThrow(id));
    }

    /**
     * Atualiza os dados de um projeto existente.
     *
     * @param id  identificador do projeto a ser atualizado
     * @param req dados de atualização do projeto
     * @return representação do projeto atualizado
     * @throws NotFoundException caso o projeto não seja encontrado
     * @throws ConflictException caso o novo nome já esteja em uso por outro projeto
     */
    @Transactional
    public ProjectResponse update(UUID id, UpdateProjectRequest req) {
        ProjectEntity entity = getOrThrow(id);
        if (!entity.getName().equals(req.name()) && repository.existsByName(req.name())) {
            throw new ConflictException("Project '%s' already exists".formatted(req.name()));
        }
        ProjectMapper.updateEntity(entity, req);
        return ProjectMapper.toResponse(repository.save(entity));
    }

    /**
     * Remove permanentemente um projeto do sistema.
     *
     * @param id identificador do projeto a ser excluído
     * @throws NotFoundException caso o projeto não seja encontrado
     */
    @Transactional
    public void delete(UUID id) {
        ProjectEntity entity = getOrThrow(id);
        repository.delete(entity);
        log.info("Project {} deleted", entity.getCode());
    }

    // ── helpers ──────────────────────────────────────────────────────────────

    private ProjectEntity getOrThrow(UUID id) {
        return repository.findById(id)
                .orElseThrow(() -> new NotFoundException("Project %s not found".formatted(id)));
    }

    private String generateUniqueCode() {
        int year = LocalDate.now().getYear();
        String code;
        do {
            int seq = ThreadLocalRandom.current().nextInt(1000, 9999);
            code = "PRJ-%d-%d".formatted(year, seq);
        } while (repository.existsByCode(code));
        return code;
    }
}

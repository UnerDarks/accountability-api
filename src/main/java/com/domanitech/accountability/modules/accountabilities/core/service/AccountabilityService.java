package com.domanitech.accountability.modules.accountabilities.core.service;

import com.domanitech.accountability.infrastructure.messaging.event.AccountabilityReportUploadedEvent;
import com.domanitech.accountability.infrastructure.storage.service.StorageService;
import org.springframework.context.ApplicationEventPublisher;
import com.domanitech.accountability.modules.accountabilities.core.entity.AccountabilityEntity;
import com.domanitech.accountability.modules.accountabilities.core.enums.AccountabilityStatus;
import com.domanitech.accountability.modules.accountabilities.core.mapper.AccountabilityMapper;
import com.domanitech.accountability.modules.accountabilities.core.repository.AccountabilityRepository;
import com.domanitech.accountability.modules.accountabilities.core.request.CreateAccountabilityRequest;
import com.domanitech.accountability.modules.accountabilities.core.request.UpdateAccountabilityRequest;
import com.domanitech.accountability.modules.accountabilities.core.response.AccountabilityResponse;
import com.domanitech.accountability.modules.accountabilities.historic.service.AccountabilityHistoricService;
import com.domanitech.accountability.modules.identity.user.entity.UserEntity;
import com.domanitech.accountability.modules.identity.user.repository.UserRepository;
import com.domanitech.accountability.modules.project.entity.ProjectEntity;
import com.domanitech.accountability.modules.project.repository.ProjectRepository;
import com.domanitech.accountability.shared.exception.http.ConflictException;
import com.domanitech.accountability.shared.exception.http.NotFoundException;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.time.Instant;
import java.time.Year;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.ThreadLocalRandom;

/**
 * Serviço principal do módulo de prestações de contas.
 * Gerencia o ciclo de vida completo de uma accountability: criação, leitura, atualização,
 * exclusão (cancelamento lógico), upload de relatório e envio para revisão.
 */
@Service
@RequiredArgsConstructor
public class AccountabilityService {

    private final AccountabilityRepository repository;
    private final UserRepository userRepository;
    private final ProjectRepository projectRepository;
    private final StorageService storageService;
    private final ApplicationEventPublisher eventPublisher;
    private final AccountabilityHistoricService historicService;

    // ── CRUD ──────────────────────────────────────────────────────────────────

    /**
     * Cria uma nova prestação de contas para o usuário autenticado.
     * Gera um código único no formato ACC-YYYY-NNNN e registra o evento inicial no histórico.
     *
     * @param req       dados necessários para criação da accountability
     * @param userEmail e-mail do usuário autenticado (obtido do token JWT)
     * @return representação da accountability recém-criada
     * @throws ConflictException  se já existir uma accountability com o mesmo título
     * @throws NotFoundException  se o usuário ou o projeto informado não forem encontrados
     */
    @Transactional
    public AccountabilityResponse create(CreateAccountabilityRequest req, String userEmail) {

        if (repository.existsByTitle(req.title())) {
            throw new ConflictException("Title %s already exists".formatted(req.title()));
        }

        UserEntity user = userRepository.findByEmail(userEmail)
                .orElseThrow(() -> new NotFoundException("User not found"));

        String code = generateUniqueCode();
        AccountabilityEntity entity = AccountabilityMapper.toEntity(req, code);
        entity.setUser(user);

        if (req.projectId() != null) {
            ProjectEntity project = projectRepository.findById(req.projectId())
                    .orElseThrow(() -> new NotFoundException("Project %s not found".formatted(req.projectId())));
            entity.setProject(project);
        }

        AccountabilityEntity saved = repository.save(entity);

        // Histórico: criação — sem fromStatus (evento inicial)
        historicService.record(
                saved,
                null,
                AccountabilityStatus.DRAFT,
                user.getId(),
                user.getUsername(),
                AccountabilityHistoricService.ROLE_USUARIO,
                null
        );

        return AccountabilityMapper.toResponse(saved);
    }

    /**
     * Busca uma accountability pelo seu identificador único.
     *
     * @param id identificador UUID da accountability
     * @return representação da accountability encontrada
     * @throws NotFoundException se nenhuma accountability com o ID informado existir
     */
    public AccountabilityResponse findById(UUID id) {
        AccountabilityEntity entity = repository.findById(id)
                .orElseThrow(() -> new NotFoundException("Accountability %s not found".formatted(id)));
        return AccountabilityMapper.toResponse(entity);
    }

    /**
     * Retorna todas as accountabilities cadastradas no sistema.
     *
     * @return lista de representações de todas as accountabilities
     */
    public List<AccountabilityResponse> findAll() {
        return repository.findAll()
                .stream()
                .map(AccountabilityMapper::toResponse)
                .toList();
    }

    /**
     * Atualiza os dados de uma accountability existente.
     * Caso o status seja alterado, registra a transição no histórico.
     *
     * @param id  identificador UUID da accountability a ser atualizada
     * @param req dados de atualização
     * @return representação atualizada da accountability
     * @throws NotFoundException  se a accountability não for encontrada
     * @throws ConflictException  se o novo título já estiver em uso por outra accountability
     */
    @Transactional
    public AccountabilityResponse update(UUID id, UpdateAccountabilityRequest req) {

        AccountabilityEntity entity = repository.findById(id)
                .orElseThrow(() -> new NotFoundException("Accountability %s not found".formatted(id)));

        if (!entity.getTitle().equals(req.title()) && repository.existsByTitle(req.title())) {
            throw new ConflictException("Title %s already exists".formatted(req.title()));
        }

        AccountabilityStatus previousStatus = entity.getStatus();
        AccountabilityMapper.updateEntity(entity, req);
        AccountabilityEntity saved = repository.save(entity);

        // Histórico: registra se o status mudou via update direto
        if (req.status() != null && req.status() != previousStatus) {
            historicService.record(
                    saved,
                    previousStatus,
                    req.status(),
                    null,
                    AccountabilityHistoricService.ROLE_SISTEMA,
                    AccountabilityHistoricService.ROLE_SISTEMA,
                    null
            );
        }

        return AccountabilityMapper.toResponse(saved);
    }

    /**
     * Realiza o cancelamento lógico de uma accountability, alterando seu status para CANCELLED
     * e registrando o timestamp de exclusão e a transição no histórico.
     *
     * @param id identificador UUID da accountability a ser cancelada
     * @throws NotFoundException se a accountability não for encontrada
     */
    @Transactional
    public void delete(UUID id) {
        AccountabilityEntity entity = repository.findById(id)
                .orElseThrow(() -> new NotFoundException("Accountability %s not found".formatted(id)));

        AccountabilityStatus previousStatus = entity.getStatus();
        entity.setStatus(AccountabilityStatus.CANCELLED);
        entity.setDeletedAt(Instant.now());
        AccountabilityEntity saved = repository.save(entity);

        // Histórico: cancelamento
        historicService.record(
                saved,
                previousStatus,
                AccountabilityStatus.CANCELLED,
                null,
                AccountabilityHistoricService.ROLE_SISTEMA,
                AccountabilityHistoricService.ROLE_SISTEMA,
                null
        );
    }

    // ── Report ────────────────────────────────────────────────────────────────

    /**
     * Realiza o upload do arquivo de relatório (planilha Excel) vinculado a uma accountability.
     * Caso já exista um relatório anterior, o arquivo é substituído no storage.
     * Publica um evento {@code AccountabilityReportUploadedEvent} após o armazenamento.
     *
     * @param id   identificador UUID da accountability
     * @param file arquivo de relatório enviado pelo cliente
     * @return representação atualizada da accountability com os dados do relatório
     * @throws RuntimeException  se o arquivo estiver vazio
     * @throws NotFoundException se a accountability não for encontrada
     */
    @Transactional
    public AccountabilityResponse uploadReport(UUID id, MultipartFile file) {
        if (file.isEmpty()) throw new RuntimeException("File is empty");

        AccountabilityEntity entity = repository.findById(id)
                .orElseThrow(() -> new NotFoundException("Accountability not found"));

        if (entity.getReportStoragePath() != null) {
            storageService.delete(entity.getReportStoragePath());
        }

        String extension = getExtension(file.getOriginalFilename());
        String fileName = "report-" + id + extension;
        String path = "accountabilities/" + id + "/reports/" + fileName;

        String storagePath = storageService.upload(path, file);

        entity.setReportStoragePath(storagePath);
        entity.setReportFileUrl(storageService.buildUrl(storagePath));
        entity.setReportFileName(file.getOriginalFilename() != null ? file.getOriginalFilename() : fileName);

        AccountabilityEntity saved = repository.save(entity);

        eventPublisher.publishEvent(AccountabilityReportUploadedEvent.builder()
                .accountabilityId(saved.getId())
                .filePath(storagePath)
                .build());

        return AccountabilityMapper.toResponse(saved);
    }

    // ── Submit ────────────────────────────────────────────────────────────────

    /**
     * Envia a accountability para análise, alterando seu status para SUBMITTED.
     * A transição é registrada no histórico com os dados do usuário solicitante.
     *
     * @param accountabilityId identificador UUID da accountability
     * @param userEmail        e-mail do usuário que está submetendo a accountability
     * @throws NotFoundException se a accountability ou o usuário não forem encontrados
     */
    @Transactional
    public void sendToReview(UUID accountabilityId, String userEmail) {

        AccountabilityEntity accountability = repository.findById(accountabilityId)
                .orElseThrow(() -> new NotFoundException("Accountability not found."));

        UserEntity user = userRepository.findByEmail(userEmail)
                .orElseThrow(() -> new NotFoundException("User not found"));

        AccountabilityStatus previousStatus = accountability.getStatus();
        accountability.setStatus(AccountabilityStatus.SUBMITTED);
        repository.save(accountability);

        // Histórico: envio para análise
        historicService.record(
                accountability,
                previousStatus,
                AccountabilityStatus.SUBMITTED,
                user.getId(),
                user.getUsername(),
                AccountabilityHistoricService.ROLE_USUARIO,
                null
        );
    }

    // ── Helpers ───────────────────────────────────────────────────────────────

    private String getExtension(String fileName) {
        if (fileName == null || !fileName.contains(".")) return "";
        return fileName.substring(fileName.lastIndexOf("."));
    }

    private String generateUniqueCode() {
        String year = String.valueOf(Year.now().getValue());
        String code;
        do {
            int random = ThreadLocalRandom.current().nextInt(1000, 9999);
            code = "ACC-%s-%d".formatted(year, random);
        } while (repository.existsByCode(code));
        return code;
    }
}

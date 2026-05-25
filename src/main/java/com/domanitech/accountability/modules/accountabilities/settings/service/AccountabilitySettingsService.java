package com.domanitech.accountability.modules.accountabilities.settings.service;

import com.domanitech.accountability.modules.accountabilities.core.entity.AccountabilityEntity;
import com.domanitech.accountability.modules.accountabilities.core.repository.AccountabilityRepository;
import com.domanitech.accountability.modules.accountabilities.settings.entity.AccountabilitySettingsEntity;
import com.domanitech.accountability.modules.accountabilities.settings.repository.AccountabilitySettingsRepository;
import com.domanitech.accountability.modules.accountabilities.settings.request.UpdateDocumentSettingsRequest;
import com.domanitech.accountability.modules.accountabilities.settings.request.UpdateNotificationSettingsRequest;
import com.domanitech.accountability.modules.accountabilities.settings.request.UpdateValidationSettingsRequest;
import com.domanitech.accountability.modules.accountabilities.settings.response.DocumentSettingsResponse;
import com.domanitech.accountability.modules.accountabilities.settings.response.NotificationSettingsResponse;
import com.domanitech.accountability.modules.accountabilities.settings.response.ValidationSettingsResponse;
import com.domanitech.accountability.shared.exception.http.NotFoundException;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

/**
 * Serviço responsável pelo gerenciamento das configurações de uma accountability,
 * organizadas em três grupos: configurações de documentos, de validação e de notificação.
 * As configurações são criadas com valores padrão na primeira vez que são consultadas.
 */
@Service
@RequiredArgsConstructor
public class AccountabilitySettingsService {

    private final AccountabilitySettingsRepository settingsRepository;
    private final AccountabilityRepository accountabilityRepository;

    // ─── Internal helper ──────────────────────────────────────────────────────

    private AccountabilitySettingsEntity getOrCreate(UUID accountabilityId) {
        return settingsRepository.findByAccountabilityId(accountabilityId)
                .orElseGet(() -> {
                    AccountabilityEntity accountability = accountabilityRepository.findById(accountabilityId)
                            .orElseThrow(() -> new NotFoundException("Accountability %s not found".formatted(accountabilityId)));

                    AccountabilitySettingsEntity defaults = AccountabilitySettingsEntity.builder()
                            .accountability(accountability)
                            .build();

                    return settingsRepository.save(defaults);
                });
    }

    // ─── Document Settings ────────────────────────────────────────────────────

    /**
     * Retorna as configurações de documentos de uma accountability.
     * Cria as configurações com valores padrão caso ainda não existam.
     *
     * @param accountabilityId identificador UUID da accountability
     * @return configurações de documentos (obrigatoriedade, organização automática etc.)
     * @throws NotFoundException se a accountability não for encontrada
     */
    @Transactional(readOnly = true)
    public DocumentSettingsResponse getDocumentSettings(UUID accountabilityId) {
        AccountabilitySettingsEntity settings = getOrCreate(accountabilityId);
        return toDocumentResponse(settings);
    }

    /**
     * Atualiza as configurações de documentos de uma accountability.
     *
     * @param accountabilityId identificador UUID da accountability
     * @param req              novos valores para as configurações de documentos
     * @return configurações de documentos atualizadas
     * @throws NotFoundException se a accountability não for encontrada
     */
    @Transactional
    public DocumentSettingsResponse updateDocumentSettings(UUID accountabilityId, UpdateDocumentSettingsRequest req) {
        AccountabilitySettingsEntity settings = getOrCreate(accountabilityId);

        settings.setRequireDocument(req.requireDocument());
        settings.setAllowSendWithoutReceipt(req.allowSendWithoutReceipt());
        settings.setAutoOrganize(req.autoOrganize());
        settings.setOrganizeBy(req.organizeBy());

        return toDocumentResponse(settingsRepository.save(settings));
    }

    // ─── Validation Settings ──────────────────────────────────────────────────

    /**
     * Retorna as configurações de validação de uma accountability.
     * Cria as configurações com valores padrão caso ainda não existam.
     *
     * @param accountabilityId identificador UUID da accountability
     * @return configurações de validação (modo, bloqueios, restrições de campos etc.)
     * @throws NotFoundException se a accountability não for encontrada
     */
    @Transactional(readOnly = true)
    public ValidationSettingsResponse getValidationSettings(UUID accountabilityId) {
        AccountabilitySettingsEntity settings = getOrCreate(accountabilityId);
        return toValidationResponse(settings);
    }

    /**
     * Atualiza as configurações de validação de uma accountability.
     *
     * @param accountabilityId identificador UUID da accountability
     * @param req              novos valores para as configurações de validação
     * @return configurações de validação atualizadas
     * @throws NotFoundException se a accountability não for encontrada
     */
    @Transactional
    public ValidationSettingsResponse updateValidationSettings(UUID accountabilityId, UpdateValidationSettingsRequest req) {
        AccountabilitySettingsEntity settings = getOrCreate(accountabilityId);

        settings.setValidationMode(req.validationMode());
        settings.setBlockWithoutDocuments(req.blockWithoutDocuments());
        settings.setRequireDocumentPerExpense(req.requireDocumentPerExpense());
        settings.setBlockDuplicateDocuments(req.blockDuplicateDocuments());
        settings.setDisallowZeroValue(req.disallowZeroValue());
        settings.setValidateDates(req.validateDates());
        settings.setRequireAllFields(req.requireAllFields());

        return toValidationResponse(settingsRepository.save(settings));
    }

    // ─── Notification Settings ────────────────────────────────────────────────

    /**
     * Retorna as configurações de notificação de uma accountability.
     * Cria as configurações com valores padrão caso ainda não existam.
     *
     * @param accountabilityId identificador UUID da accountability
     * @return configurações de notificação (eventos e canais habilitados)
     * @throws NotFoundException se a accountability não for encontrada
     */
    @Transactional(readOnly = true)
    public NotificationSettingsResponse getNotificationSettings(UUID accountabilityId) {
        AccountabilitySettingsEntity settings = getOrCreate(accountabilityId);
        return toNotificationResponse(settings);
    }

    /**
     * Atualiza as configurações de notificação de uma accountability.
     *
     * @param accountabilityId identificador UUID da accountability
     * @param req              novos valores para as configurações de notificação
     * @return configurações de notificação atualizadas
     * @throws NotFoundException se a accountability não for encontrada
     */
    @Transactional
    public NotificationSettingsResponse updateNotificationSettings(UUID accountabilityId, UpdateNotificationSettingsRequest req) {
        AccountabilitySettingsEntity settings = getOrCreate(accountabilityId);

        settings.setNotifyOnSubmit(req.notifyOnSubmit());
        settings.setNotifyOnApproval(req.notifyOnApproval());
        settings.setNotifyOnRejection(req.notifyOnRejection());
        settings.setNotifyOnComment(req.notifyOnComment());
        settings.setEmailChannel(req.emailChannel());
        settings.setSystemChannel(req.systemChannel());

        return toNotificationResponse(settingsRepository.save(settings));
    }

    // ─── Mappers ──────────────────────────────────────────────────────────────

    private DocumentSettingsResponse toDocumentResponse(AccountabilitySettingsEntity s) {
        return DocumentSettingsResponse.builder()
                .requireDocument(s.isRequireDocument())
                .allowSendWithoutReceipt(s.isAllowSendWithoutReceipt())
                .autoOrganize(s.isAutoOrganize())
                .organizeBy(s.getOrganizeBy())
                .build();
    }

    private ValidationSettingsResponse toValidationResponse(AccountabilitySettingsEntity s) {
        return ValidationSettingsResponse.builder()
                .validationMode(s.getValidationMode())
                .blockWithoutDocuments(s.isBlockWithoutDocuments())
                .requireDocumentPerExpense(s.isRequireDocumentPerExpense())
                .blockDuplicateDocuments(s.isBlockDuplicateDocuments())
                .disallowZeroValue(s.isDisallowZeroValue())
                .validateDates(s.isValidateDates())
                .requireAllFields(s.isRequireAllFields())
                .build();
    }

    private NotificationSettingsResponse toNotificationResponse(AccountabilitySettingsEntity s) {
        return NotificationSettingsResponse.builder()
                .notifyOnSubmit(s.isNotifyOnSubmit())
                .notifyOnApproval(s.isNotifyOnApproval())
                .notifyOnRejection(s.isNotifyOnRejection())
                .notifyOnComment(s.isNotifyOnComment())
                .emailChannel(s.isEmailChannel())
                .systemChannel(s.isSystemChannel())
                .build();
    }
}

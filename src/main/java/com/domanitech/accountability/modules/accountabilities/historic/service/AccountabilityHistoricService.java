package com.domanitech.accountability.modules.accountabilities.historic.service;

import com.domanitech.accountability.modules.accountabilities.core.entity.AccountabilityEntity;
import com.domanitech.accountability.modules.accountabilities.core.enums.AccountabilityStatus;
import com.domanitech.accountability.modules.accountabilities.historic.entity.AccountabilityHistoricEntity;
import com.domanitech.accountability.modules.accountabilities.historic.repository.AccountabilityHistoricRepository;
import com.domanitech.accountability.modules.accountabilities.historic.response.AccountabilityHistoricResponse;
import com.domanitech.accountability.shared.exception.http.NotFoundException;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.UUID;

/**
 * Serviço responsável por registrar e consultar o histórico de transições de status
 * de prestações de contas, rastreando o ator, o papel e observações opcionais em cada evento.
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class AccountabilityHistoricService {

    private final AccountabilityHistoricRepository repository;

    // ── Roles ─────────────────────────────────────────────────────────────────
    public static final String ROLE_SISTEMA   = "Sistema";
    public static final String ROLE_USUARIO   = "Usuário";
    public static final String ROLE_REVISOR   = "Revisor";
    public static final String ROLE_APROVADOR = "Aprovador";

    // ── Record ────────────────────────────────────────────────────────────────

    /**
     * Registra uma transição de status.
     *
     * @param accountability prestação de contas alvo
     * @param fromStatus     status anterior (null = criação)
     * @param toStatus       novo status
     * @param actorId        UUID do usuário responsável (null para "Sistema")
     * @param actorName      nome legível do ator
     * @param actorRole      papel: use as constantes ROLE_* desta classe
     * @param note           comentário opcional
     */
    public void record(
            AccountabilityEntity accountability,
            AccountabilityStatus fromStatus,
            AccountabilityStatus toStatus,
            UUID actorId,
            String actorName,
            String actorRole,
            String note
    ) {
        AccountabilityHistoricEntity entry = AccountabilityHistoricEntity.builder()
                .accountability(accountability)
                .fromStatus(fromStatus)
                .toStatus(toStatus)
                .actorId(actorId)
                .actorName(actorName != null ? actorName : ROLE_SISTEMA)
                .actorRole(actorRole != null ? actorRole : ROLE_SISTEMA)
                .note(note)
                .build();

        repository.save(entry);

        log.info("Histórico registrado: accountability={} | {} → {} | ator={} ({})",
                accountability.getId(), fromStatus, toStatus, actorName, actorRole);
    }

    // ── Query ─────────────────────────────────────────────────────────────────

    /**
     * Retorna o histórico de transições de uma accountability em ordem cronológica crescente.
     *
     * @param accountabilityId identificador UUID da accountability
     * @return lista de entradas do histórico ordenadas pela data de criação
     */
    public List<AccountabilityHistoricResponse> findByAccountabilityId(UUID accountabilityId) {
        return repository
                .findByAccountabilityIdOrderByCreatedAtAsc(accountabilityId)
                .stream()
                .map(AccountabilityHistoricService::toResponse)
                .toList();
    }

    // ── Mapper ────────────────────────────────────────────────────────────────

    private static AccountabilityHistoricResponse toResponse(AccountabilityHistoricEntity e) {
        return AccountabilityHistoricResponse.builder()
                .id(e.getId())
                .fromStatus(e.getFromStatus())
                .toStatus(e.getToStatus())
                .actorId(e.getActorId())
                .actorName(e.getActorName())
                .actorRole(e.getActorRole())
                .note(e.getNote())
                .createdAt(e.getCreatedAt())
                .build();
    }
}

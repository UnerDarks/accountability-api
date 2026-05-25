package com.domanitech.accountability.modules.accountabilities.details.repository;

import com.domanitech.accountability.modules.accountabilities.details.entity.AccountabilityReportDetailsEntity;
import org.springframework.data.jpa.repository.JpaRepository;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

public interface AccountabilityReportDetailsRepository extends JpaRepository<AccountabilityReportDetailsEntity, UUID> {

    List<AccountabilityReportDetailsEntity> findByAccountabilityId(UUID accountabilityId);

    // Queries derivadas sem parâmetros null — PostgreSQL infere o tipo sem ambiguidade.
    // A lógica de qual query usar fica no consumer, baseada em quais campos o OCR extraiu.

    boolean existsByAccountabilityIdAndDocumentNumber(
            UUID accountabilityId, String documentNumber);

    boolean existsByAccountabilityIdAndDocumentNumberAndEmissionDate(
            UUID accountabilityId, String documentNumber, LocalDate emissionDate);

    boolean existsByAccountabilityIdAndDocumentNumberAndNetEmissionValue(
            UUID accountabilityId, String documentNumber, BigDecimal netEmissionValue);

    boolean existsByAccountabilityIdAndDocumentNumberAndEmissionDateAndNetEmissionValue(
            UUID accountabilityId, String documentNumber, LocalDate emissionDate, BigDecimal netEmissionValue);

    long countByAccountabilityId(UUID accountabilityId);
}

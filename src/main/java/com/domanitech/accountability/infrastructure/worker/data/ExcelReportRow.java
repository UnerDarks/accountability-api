package com.domanitech.accountability.infrastructure.worker.data;

import java.math.BigDecimal;
import java.time.LocalDate;

/**
 * Representa uma linha extraída do relatório Excel de prestação de contas.
 *
 * Colunas amarelas (fonte: prestação de contas fev.xlsx):
 *   A  (0)  → status
 *   C  (2)  → supplierName        (Descrição Favorecido)
 *   E  (4)  → documentNumber      (Documento)
 *   G  (6)  → emissionDate        (Dt. Emissão)
 *   J  (9)  → realizationDate     (Dt. Realização)
 *   T  (19) → netEmissionValue    (Valor Emissão Líquido)
 *   U  (20) → realizedValue       (Valor Realizado)
 *
 * Coluna auxiliar (não amarela, usada para mapear categoria):
 *   Q  (16) → accountDescription  (Descr. Conta Financeira)
 */
public record ExcelReportRow(
        String status,
        String supplierName,
        String documentNumber,
        LocalDate emissionDate,
        LocalDate realizationDate,
        BigDecimal netEmissionValue,
        BigDecimal realizedValue,
        String accountDescription
) {}

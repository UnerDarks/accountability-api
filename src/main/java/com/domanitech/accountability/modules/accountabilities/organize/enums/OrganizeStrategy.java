package com.domanitech.accountability.modules.accountabilities.organize.enums;

/**
 * Estratégia de organização automática dos documentos de uma prestação.
 *
 * <ul>
 *   <li>{@code BY_TYPE}     — cria pastas raiz "Notas Fiscais", "Comprovantes", "Extratos Bancários"
 *       e move cada documento para a pasta correspondente ao seu tipo.</li>
 *   <li>{@code BY_DATE}     — agrupa documentos por mês de upload
 *       (ex: "Jan 2024", "Fev 2024") e cria pastas raiz para cada período.</li>
 *   <li>{@code BY_SUPPLIER} — agrupa documentos pelo nome do fornecedor extraído via OCR.
 *       Documentos sem dado de OCR vão para a pasta "Sem Fornecedor Identificado".</li>
 * </ul>
 */
public enum OrganizeStrategy {
    BY_TYPE,
    BY_DATE,
    BY_SUPPLIER
}

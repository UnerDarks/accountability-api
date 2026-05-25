package com.domanitech.accountability.modules.accountabilities.documents.file.entity;

import com.domanitech.accountability.shared.base.AbstractBaseEntity;
import jakarta.persistence.*;
import lombok.*;

import java.math.BigDecimal;
import java.time.LocalDate;

/**
 * Resultado da extração OCR de um AccountabilityDocument.
 * Campos nullable para acomodar tanto notas fiscais quanto recibos.
 */
@Entity
@Table(name = "accountability_document_ocr_details")
@Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
public class AccountabilityDocumentOcrDetailsEntity extends AbstractBaseEntity {

    @OneToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "document_id", nullable = false, unique = true)
    private AccountabilityDocumentEntity document;

    @Column(length = 200)
    private String supplierName;

    // CNPJ formatado tem 18 chars (XX.XXX.XXX/XXXX-XX); 30 garante margem para variações do OCR
    @Column(length = 30)
    private String supplierCnpj;

    /** Número da nota fiscal ou recibo */
    @Column(length = 100)
    private String documentNumber;

    /** Data de emissão */
    private LocalDate documentDate;

    @Column(scale = 2, precision = 15)
    private BigDecimal totalAmount;

    /** Valor líquido — presente apenas em notas fiscais */
    @Column(scale = 2, precision = 15)
    private BigDecimal netAmount;
}

package com.domanitech.accountability.modules.expense.itemdetails.entity;

import com.domanitech.accountability.modules.expense.attachments.entity.AttachmentEntity;
import com.domanitech.accountability.shared.base.AbstractBaseEntity;
import jakarta.persistence.*;
import lombok.*;

import java.math.BigDecimal;
import java.time.LocalDate;

@Entity
@Table(name = "attachments_invoice_details")
@Getter @Setter
@NoArgsConstructor @AllArgsConstructor
@Builder
public class InvoiceDetailsEntity extends AbstractBaseEntity {

    @OneToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "attachment_id", nullable = false, unique = true)
    private AttachmentEntity attachment;

    @Column(name = "supplier_name")
    private String supplierName;

    @Column(name = "supplier_cnpj")
    private String supplierCnpj;

    @Column(name = "invoice_number")
    private String invoiceNumber;

    @Column(name = "invoice_date")
    private LocalDate invoiceDate;

    @Column(name = "total_amount")
    private BigDecimal totalAmount;

    @Column(name = "net_amount")
    private BigDecimal netAmount;
}
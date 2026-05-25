package com.domanitech.accountability.modules.accountabilities.details.entity;

import com.domanitech.accountability.modules.accountabilities.core.entity.AccountabilityEntity;
import com.domanitech.accountability.shared.base.AbstractBaseEntity;
import jakarta.persistence.*;
import lombok.*;

import java.math.BigDecimal;
import java.time.LocalDate;

@Entity
@Table(name = "accountability_report_details")
@Getter @Setter
@NoArgsConstructor @AllArgsConstructor
@Builder
public class AccountabilityReportDetailsEntity extends AbstractBaseEntity {

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "accountability_id", nullable = false)
    private AccountabilityEntity accountability;

    @Column(name = "excel_status", length = 50)
    private String excelStatus;

    @Column(name = "supplier_name", length = 200)
    private String supplierName;

    @Column(name = "document_number", length = 100)
    private String documentNumber;

    @Column(name = "emission_date")
    private LocalDate emissionDate;

    @Column(name = "realization_date")
    private LocalDate realizationDate;

    @Column(name = "net_emission_value", scale = 2, precision = 15)
    private BigDecimal netEmissionValue;

    /** Status de conciliação gerado pelo sistema (ex: "Conciliado"). Independente do excelStatus. */
    @Column(name = "reconciliation_status", length = 50)
    private String reconciliationStatus;
}

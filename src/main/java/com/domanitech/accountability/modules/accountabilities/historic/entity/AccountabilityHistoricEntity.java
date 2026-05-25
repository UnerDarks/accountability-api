package com.domanitech.accountability.modules.accountabilities.historic.entity;

import com.domanitech.accountability.modules.accountabilities.core.entity.AccountabilityEntity;
import com.domanitech.accountability.modules.accountabilities.core.enums.AccountabilityStatus;
import com.domanitech.accountability.shared.base.AbstractBaseEntity;
import jakarta.persistence.*;
import lombok.*;

import java.util.UUID;

@Entity
@Table(name = "accountability_historic")
@Getter
@Setter
@AllArgsConstructor
@NoArgsConstructor
@Builder
public class AccountabilityHistoricEntity extends AbstractBaseEntity {

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "accountability_id", nullable = false)
    private AccountabilityEntity accountability;

    /**
     * Status anterior. Null apenas no primeiro evento (criação da prestação).
     */
    @Enumerated(EnumType.STRING)
    @Column(name = "from_status", length = 50)
    private AccountabilityStatus fromStatus;

    /**
     * Status resultante da transição.
     */
    @Enumerated(EnumType.STRING)
    @Column(name = "to_status", nullable = false, length = 50)
    private AccountabilityStatus toStatus;

    /**
     * ID do usuário responsável pela ação. Null para eventos automáticos do sistema.
     */
    @Column(name = "actor_id")
    private UUID actorId;

    /**
     * Nome legível do ator (username ou "Sistema").
     */
    @Column(name = "actor_name", nullable = false, length = 100)
    private String actorName;

    /**
     * Papel do ator: "Sistema" | "Usuário" | "Revisor" | "Aprovador".
     * Valor exato esperado pelo frontend.
     */
    @Column(name = "actor_role", nullable = false, length = 50)
    private String actorRole;

    /**
     * Comentário ou motivo opcional (ex.: motivo de rejeição, pedido de ajuste).
     */
    @Column(length = 1000)
    private String note;
}

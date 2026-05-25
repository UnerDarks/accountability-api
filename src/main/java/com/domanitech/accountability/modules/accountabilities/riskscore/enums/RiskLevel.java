package com.domanitech.accountability.modules.accountabilities.riskscore.enums;

/**
 * Nível de risco calculado para uma prestação de contas.
 *
 * LOW      – Score ≥ 85: prestação com baixo índice de problemas.
 * MEDIUM   – Score ≥ 65: existem pontos de atenção mas nada crítico.
 * HIGH     – Score ≥ 45: vários sinais negativos, revisão cuidadosa necessária.
 * CRITICAL – Score < 45: alto risco, múltiplos problemas graves identificados.
 */
public enum RiskLevel {
    LOW,
    MEDIUM,
    HIGH,
    CRITICAL;

    public static RiskLevel fromScore(int score) {
        if (score >= 85) return LOW;
        if (score >= 65) return MEDIUM;
        if (score >= 45) return HIGH;
        return CRITICAL;
    }
}

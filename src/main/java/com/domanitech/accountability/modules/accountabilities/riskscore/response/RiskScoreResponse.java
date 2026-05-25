package com.domanitech.accountability.modules.accountabilities.riskscore.response;

import com.domanitech.accountability.modules.accountabilities.riskscore.enums.RiskLevel;

/**
 * Resultado do cálculo de score de risco de uma prestação de contas.
 *
 * @param score     Pontuação de 0 a 100 (100 = risco zero).
 * @param level     Nível de risco categórico derivado do score.
 * @param breakdown Detalhamento por componente para exibição no frontend.
 */
public record RiskScoreResponse(
        int score,
        RiskLevel level,
        RiskScoreBreakdown breakdown
) {
    /**
     * Detalhamento do score dividido por componente de avaliação.
     */
    public record RiskScoreBreakdown(
            ScoreComponent ocrCoverage,
            ScoreComponent flagSeverity,
            ScoreComponent financialDivergence,
            ScoreComponent documentCoverage,
            ScoreComponent nfReceiptMatch
    ) {}

    /**
     * Pontuação de um único componente com contexto textual para exibição.
     *
     * @param label    Nome legível do componente.
     * @param score    Pontos obtidos neste componente.
     * @param maxScore Pontuação máxima possível para este componente.
     * @param detail   Mensagem descritiva explicando a pontuação.
     */
    public record ScoreComponent(
            String label,
            int score,
            int maxScore,
            String detail
    ) {
        public int percentage() {
            return maxScore == 0 ? 0 : (int) Math.round((double) score / maxScore * 100);
        }
    }
}

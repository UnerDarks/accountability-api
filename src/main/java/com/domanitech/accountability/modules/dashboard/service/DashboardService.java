package com.domanitech.accountability.modules.dashboard.service;

import com.domanitech.accountability.modules.accountabilities.core.entity.AccountabilityEntity;
import com.domanitech.accountability.modules.accountabilities.core.enums.AccountabilityStatus;
import com.domanitech.accountability.modules.accountabilities.core.repository.AccountabilityRepository;
import com.domanitech.accountability.modules.dashboard.response.DashboardResponse;
import com.domanitech.accountability.modules.dashboard.response.MonthlyTotal;
import com.domanitech.accountability.modules.dashboard.response.RecentAccountabilityItem;
import com.domanitech.accountability.modules.identity.user.entity.UserEntity;
import com.domanitech.accountability.modules.identity.user.repository.UserRepository;
import com.domanitech.accountability.shared.exception.http.NotFoundException;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.YearMonth;
import java.time.format.TextStyle;
import java.util.*;
import java.util.stream.Collectors;
import java.util.stream.IntStream;

/**
 * Serviço responsável por consolidar as métricas e estatísticas do painel do usuário.
 * Agrega contagens por status, totais financeiros, evolução mensal dos últimos 12 meses
 * e as prestações de contas modificadas mais recentemente.
 */
@Service
@RequiredArgsConstructor
public class DashboardService {

    private final AccountabilityRepository accountabilityRepository;
    private final UserRepository            userRepository;

    /**
     * Retorna o resumo consolidado do painel para o usuário identificado pelo e-mail informado.
     * Inclui contagens por status, totais financeiros (total, aprovado e pendente),
     * evolução mensal dos últimos 12 meses e as 6 prestações modificadas mais recentemente.
     *
     * @param email e-mail do usuário autenticado
     * @return {@link DashboardResponse} com todas as métricas do painel
     * @throws com.domanitech.accountability.shared.exception.http.NotFoundException
     *         se nenhum usuário for encontrado com o e-mail informado
     */
    @Transactional(readOnly = true)
    public DashboardResponse getDashboard(String email) {

        UserEntity user = userRepository.findByEmail(email)
                .orElseThrow(() -> new NotFoundException("Usuário não encontrado"));

        List<AccountabilityEntity> all =
                accountabilityRepository.findByUser_IdAndDeletedAtIsNull(user.getId());

        // ── Status counts ─────────────────────────────────────────────────────
        Map<AccountabilityStatus, Long> byStatus = all.stream()
                .collect(Collectors.groupingBy(AccountabilityEntity::getStatus,
                        Collectors.counting()));

        // ── Amounts ───────────────────────────────────────────────────────────
        BigDecimal totalAmount = all.stream()
                .map(a -> a.getTotalAmount() != null ? a.getTotalAmount() : BigDecimal.ZERO)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        BigDecimal approvedAmount = all.stream()
                .filter(a -> a.getStatus() == AccountabilityStatus.APPROVED)
                .map(a -> a.getTotalAmount() != null ? a.getTotalAmount() : BigDecimal.ZERO)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        // ── Monthly totals — last 12 months ───────────────────────────────────
        YearMonth now = YearMonth.now();

        Map<YearMonth, BigDecimal> totalByMonth = all.stream()
                .filter(a -> a.getStartDate() != null)
                .collect(Collectors.groupingBy(
                        a -> YearMonth.from(a.getStartDate()),
                        Collectors.reducing(BigDecimal.ZERO,
                                a -> a.getTotalAmount() != null ? a.getTotalAmount() : BigDecimal.ZERO,
                                BigDecimal::add)));

        Map<YearMonth, BigDecimal> approvedByMonth = all.stream()
                .filter(a -> a.getStatus() == AccountabilityStatus.APPROVED && a.getStartDate() != null)
                .collect(Collectors.groupingBy(
                        a -> YearMonth.from(a.getStartDate()),
                        Collectors.reducing(BigDecimal.ZERO,
                                a -> a.getTotalAmount() != null ? a.getTotalAmount() : BigDecimal.ZERO,
                                BigDecimal::add)));

        Map<YearMonth, Long> countByMonth = all.stream()
                .filter(a -> a.getStartDate() != null)
                .collect(Collectors.groupingBy(
                        a -> YearMonth.from(a.getStartDate()),
                        Collectors.counting()));

        List<MonthlyTotal> monthlyTotals = IntStream.range(0, 12)
                .mapToObj(i -> now.minusMonths(11 - i))
                .map(ym -> MonthlyTotal.builder()
                        .month(ym.getMonth().getDisplayName(TextStyle.SHORT,
                                new Locale("pt", "BR")))
                        .total(totalByMonth.getOrDefault(ym, BigDecimal.ZERO))
                        .approved(approvedByMonth.getOrDefault(ym, BigDecimal.ZERO))
                        .count(countByMonth.getOrDefault(ym, 0L).intValue())
                        .build())
                .toList();

        // ── Recent entries ────────────────────────────────────────────────────
        List<RecentAccountabilityItem> recent = all.stream()
                .sorted(Comparator.comparing(AccountabilityEntity::getUpdatedAt,
                        Comparator.nullsLast(Comparator.reverseOrder())))
                .limit(6)
                .map(a -> RecentAccountabilityItem.builder()
                        .id(a.getId())
                        .code(a.getCode())
                        .title(a.getTitle())
                        .status(a.getStatus().name())
                        .type(a.getType() != null ? a.getType().name() : null)
                        .totalAmount(a.getTotalAmount())
                        .updatedAt(a.getUpdatedAt())
                        .build())
                .toList();

        // ── Build response ────────────────────────────────────────────────────
        return DashboardResponse.builder()
                .username(user.getUsername())
                .totalAccountabilities(all.size())
                .draftCount(count(byStatus, AccountabilityStatus.DRAFT))
                .submittedCount(count(byStatus, AccountabilityStatus.SUBMITTED)
                              + count(byStatus, AccountabilityStatus.RESUBMITTED))
                .underReviewCount(count(byStatus, AccountabilityStatus.UNDER_REVIEW)
                                + count(byStatus, AccountabilityStatus.READY_FOR_APPROVAL))
                .approvedCount(count(byStatus, AccountabilityStatus.APPROVED))
                .rejectedCount(count(byStatus, AccountabilityStatus.REJECTED))
                .adjustmentCount(count(byStatus, AccountabilityStatus.ADJUSTMENT_REQUESTED))
                .totalAmount(totalAmount)
                .approvedAmount(approvedAmount)
                .pendingAmount(totalAmount.subtract(approvedAmount))
                .monthlyTotals(monthlyTotals)
                .recentAccountabilities(recent)
                .build();
    }

    private int count(Map<AccountabilityStatus, Long> map, AccountabilityStatus status) {
        return map.getOrDefault(status, 0L).intValue();
    }
}

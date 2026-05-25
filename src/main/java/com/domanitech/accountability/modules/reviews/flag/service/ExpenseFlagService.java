package com.domanitech.accountability.modules.reviews.flag.service;

import com.domanitech.accountability.modules.expense.item.entity.ExpenseEntity;
import com.domanitech.accountability.modules.expense.item.repository.ExpenseRepository;
import com.domanitech.accountability.modules.identity.user.entity.UserEntity;
import com.domanitech.accountability.modules.identity.user.repository.UserRepository;
import com.domanitech.accountability.modules.reviews.flag.entity.ExpenseFlagEntity;
import com.domanitech.accountability.modules.reviews.flag.enums.FlagSeverity;
import com.domanitech.accountability.modules.reviews.flag.enums.FlagType;
import com.domanitech.accountability.modules.reviews.flag.mapper.ExpenseFlagMapper;
import com.domanitech.accountability.modules.reviews.flag.repository.FlagRepository;
import com.domanitech.accountability.modules.reviews.flag.response.ExpenseFlagResponse;
import com.domanitech.accountability.shared.exception.http.NotFoundException;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;

/**
 * Serviço responsável pela criação e consulta de sinalizações (flags) em despesas.
 * Permite que revisores marquem uma despesa com um tipo e severidade específicos,
 * indicando pontos de atenção que precisam ser tratados.
 */
@Service
@RequiredArgsConstructor
public class ExpenseFlagService {

    private final FlagRepository repository;
    private final ExpenseRepository expenseRepository;
    private final UserRepository userRepository;

    /**
     * Cria uma nova sinalização (flag) para uma despesa, associando tipo, severidade e descrição.
     *
     * @param expenseId      ID da despesa a ser sinalizada
     * @param type           tipo da sinalização (ex: DUPLICATED, MISSING_RECEIPT, etc.)
     * @param severity       severidade da irregularidade identificada (ex: LOW, MEDIUM, HIGH)
     * @param description    descrição detalhada do problema encontrado
     * @param createdByEmail e-mail do usuário que está criando a sinalização
     * @return dados da sinalização criada
     * @throws NotFoundException se a despesa ou o usuário não forem encontrados
     */
    @Transactional
    public ExpenseFlagResponse createFlag(UUID expenseId, FlagType type, FlagSeverity severity, String description, String createdByEmail) {

        ExpenseEntity expense = expenseRepository.findById(expenseId)
                .orElseThrow(() -> new NotFoundException("Expense not found"));

        UserEntity createdBy = userRepository.findByEmail(createdByEmail)
                .orElseThrow(() -> new NotFoundException("User not found"));

        ExpenseFlagEntity entity = ExpenseFlagEntity.builder()
                .expense(expense)
                .type(type)
                .severity(severity)
                .description(description)
                .createdBy(createdBy.getId())
                .build();

        return ExpenseFlagMapper.toResponse(repository.save(entity));
    }

    /**
     * Retorna todas as sinalizações associadas a uma despesa específica.
     *
     * @param expenseId ID da despesa
     * @return lista de sinalizações da despesa informada
     */
    @Transactional(readOnly = true)
    public List<ExpenseFlagResponse> getFlagsByExpense(UUID expenseId) {
        return repository.findByExpenseId(expenseId)
                .stream()
                .map(ExpenseFlagMapper::toResponse)
                .toList();
    }
}

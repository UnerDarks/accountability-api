package com.domanitech.accountability.modules.expense.item.service;

import com.domanitech.accountability.modules.accountabilities.core.entity.AccountabilityEntity;
import com.domanitech.accountability.modules.accountabilities.core.repository.AccountabilityRepository;
import com.domanitech.accountability.modules.category.entity.CategoryEntity;
import com.domanitech.accountability.modules.category.repository.CategoryRepository;
import com.domanitech.accountability.modules.expense.item.entity.ExpenseEntity;
import com.domanitech.accountability.modules.expense.item.mapper.ExpenseMapper;
import com.domanitech.accountability.modules.expense.item.repository.ExpenseRepository;
import com.domanitech.accountability.modules.expense.item.request.CreateExpenseRequest;
import com.domanitech.accountability.modules.expense.item.request.UpdateExpenseRequest;
import com.domanitech.accountability.modules.expense.item.response.ExpenseResponse;
import com.domanitech.accountability.shared.exception.http.NotFoundException;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

/**
 * Serviço responsável pelo gerenciamento de itens de despesa dentro de uma prestação de contas.
 * Realiza operações de criação, consulta, atualização e exclusão lógica de despesas,
 * garantindo a integridade dos vínculos com accountability e categoria.
 */
@Service
@RequiredArgsConstructor
public class ExpenseService {

    private final AccountabilityRepository accountabilityRepository;
    private final CategoryRepository categoryRepository;
    private final ExpenseRepository repository;

    /**
     * Cria um novo item de despesa vinculado a uma accountability e uma categoria.
     *
     * @param request dados necessários para criação da despesa
     * @return representação da despesa criada
     * @throws NotFoundException caso a accountability ou a categoria informada não sejam encontradas
     */
    @Transactional
    public ExpenseResponse create(CreateExpenseRequest request) {
        AccountabilityEntity accountability = accountabilityRepository
                .findById(request.accountabilityId())
                .orElseThrow(() -> new NotFoundException("Accountability not found"));

        CategoryEntity category = categoryRepository
                .findById(request.categoryId())
                .orElseThrow(() -> new NotFoundException("Category not found"));

        return ExpenseMapper.toResponse(repository.save(
                ExpenseMapper.toEntity(accountability, category, request)
        ));
    }

    /**
     * Retorna a lista de todas as despesas cadastradas.
     *
     * @return lista de despesas
     */
    @Transactional(readOnly = true)
    public List<ExpenseResponse> findAll() {
        return repository.findAll().stream().map(ExpenseMapper::toResponse).toList();
    }

    /**
     * Retorna todas as despesas vinculadas a uma accountability específica.
     *
     * @param accountabilityId identificador da accountability
     * @return lista de despesas da accountability informada
     * @throws NotFoundException caso a accountability não seja encontrada
     */
    @Transactional(readOnly = true)
    public List<ExpenseResponse> findAllByAccountabilityId(UUID accountabilityId) {
        accountabilityRepository.findById(accountabilityId)
                .orElseThrow(() -> new NotFoundException("Accountability not found"));
        return repository.findByAccountabilityId(accountabilityId)
                .stream().map(ExpenseMapper::toResponse).toList();
    }

    /**
     * Busca uma despesa pelo seu identificador único.
     *
     * @param id identificador da despesa
     * @return representação da despesa encontrada
     * @throws NotFoundException caso a despesa não seja encontrada
     */
    @Transactional(readOnly = true)
    public ExpenseResponse findById(UUID id) {
        return ExpenseMapper.toResponse(
                repository.findById(id)
                        .orElseThrow(() -> new NotFoundException("Expense %s not found".formatted(id)))
        );
    }

    /**
     * Atualiza os dados de uma despesa existente.
     *
     * @param id  identificador da despesa a ser atualizada
     * @param req dados de atualização da despesa
     * @return representação da despesa atualizada
     * @throws NotFoundException caso a despesa ou a nova categoria não sejam encontradas
     */
    @Transactional
    public ExpenseResponse update(UUID id, UpdateExpenseRequest req) {
        ExpenseEntity entity = repository.findById(id)
                .orElseThrow(() -> new NotFoundException("Expense %s not found".formatted(id)));

        CategoryEntity category = categoryRepository.findById(req.categoryId())
                .orElseThrow(() -> new NotFoundException("Category not found"));

        ExpenseMapper.updateEntity(category, entity, req);
        return ExpenseMapper.toResponse(repository.save(entity));
    }

    /**
     * Realiza a exclusão lógica de uma despesa, marcando-a como inativa.
     *
     * @param id identificador da despesa a ser excluída
     * @throws NotFoundException caso a despesa não seja encontrada
     */
    @Transactional
    public void delete(UUID id) {
        ExpenseEntity entity = repository.findById(id)
                .orElseThrow(() -> new NotFoundException("Expense %s not found".formatted(id)));
        entity.setActive(false);
        entity.setDeletedAt(Instant.now());
        repository.save(entity);
    }
}

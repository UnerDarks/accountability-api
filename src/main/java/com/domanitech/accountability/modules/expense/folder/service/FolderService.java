package com.domanitech.accountability.modules.expense.folder.service;

import com.domanitech.accountability.modules.expense.folder.entity.FolderEntity;
import com.domanitech.accountability.modules.expense.folder.mapper.FolderMapper;
import com.domanitech.accountability.modules.expense.folder.repository.FolderRepository;
import com.domanitech.accountability.modules.expense.folder.request.CreateFolderRequest;
import com.domanitech.accountability.modules.expense.folder.request.UpdateFolderRequest;
import com.domanitech.accountability.modules.expense.folder.response.FolderResponse;
import com.domanitech.accountability.modules.expense.item.entity.ExpenseEntity;
import com.domanitech.accountability.modules.expense.item.repository.ExpenseRepository;
import com.domanitech.accountability.shared.exception.http.ConflictException;
import com.domanitech.accountability.shared.exception.http.NotFoundException;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

/**
 * Serviço responsável pelo gerenciamento de pastas de organização de despesas.
 * Suporta estrutura hierárquica com pasta pai opcional, garantindo unicidade de nome dentro de cada despesa.
 */
@Service
@RequiredArgsConstructor
public class FolderService {

    private final FolderRepository repository;
    private final ExpenseRepository expenseRepository;

    /**
     * Cria uma nova pasta vinculada a uma despesa. Opcionalmente, aceita uma pasta pai
     * para criação de hierarquia. O nome da pasta deve ser único dentro da mesma despesa.
     *
     * @param req dados necessários para criação da pasta, incluindo o ID da despesa e,
     *            opcionalmente, o ID da pasta pai
     * @return representação da pasta criada
     * @throws NotFoundException caso a despesa ou a pasta pai informada não sejam encontradas
     * @throws ConflictException caso já exista uma pasta com o mesmo nome na despesa
     */
    @Transactional
    public FolderResponse create(CreateFolderRequest req) {
        ExpenseEntity expense = expenseRepository.findById(req.expenseId())
                .orElseThrow(() -> new NotFoundException("Expense not found"));

        if (repository.existsByNameAndExpenseId(req.name(), req.expenseId())) {
            throw new ConflictException(
                    "Folder '%s' already exists in this expense".formatted(req.name())
            );
        }

        FolderEntity parent = null;
        if (req.parentId() != null) {
            parent = repository.findById(req.parentId())
                    .orElseThrow(() -> new NotFoundException("Parent folder not found"));
        }

        FolderEntity entity = FolderMapper.toEntity(req, expense, parent);
        FolderEntity saved = repository.save(entity);

        return FolderMapper.toResponse(saved);
    }

    /**
     * Retorna todas as pastas cadastradas no sistema.
     *
     * @return lista de todas as pastas
     */
    @Transactional(readOnly = true)
    public List<FolderResponse> findAll() {
        return repository.findAll()
                .stream()
                .map(FolderMapper::toResponse)
                .toList();
    }

    /**
     * Retorna todas as pastas vinculadas a uma despesa específica.
     *
     * @param expenseId identificador da despesa
     * @return lista de pastas da despesa informada
     */
    @Transactional(readOnly = true)
    public List<FolderResponse> findByExpenseId(UUID expenseId) {
        return repository.findByExpenseId(expenseId)
                .stream()
                .map(FolderMapper::toResponse)
                .toList();
    }

    /**
     * Busca uma pasta pelo seu identificador único.
     *
     * @param id identificador da pasta
     * @return representação da pasta encontrada
     * @throws NotFoundException caso a pasta não seja encontrada
     */
    @Transactional(readOnly = true)
    public FolderResponse findById(UUID id) {
        FolderEntity entity = repository.findById(id)
                .orElseThrow(() -> new NotFoundException("Folder %s not found".formatted(id)));

        return FolderMapper.toResponse(entity);
    }

    /**
     * Atualiza os dados de uma pasta existente, incluindo o vínculo com uma nova pasta pai.
     *
     * @param id  identificador da pasta a ser atualizada
     * @param req dados de atualização da pasta
     * @return representação da pasta atualizada
     * @throws NotFoundException caso a pasta ou a nova pasta pai não sejam encontradas
     * @throws ConflictException caso o novo nome já esteja em uso dentro da mesma despesa
     */
    @Transactional
    public FolderResponse update(UUID id, UpdateFolderRequest req) {
        FolderEntity entity = repository.findById(id)
                .orElseThrow(() -> new NotFoundException("Folder %s not found".formatted(id)));

        if (!entity.getName().equals(req.name())
                && repository.existsByNameAndExpenseId(req.name(), entity.getExpense().getId())) {
            throw new ConflictException(
                    "Folder '%s' already exists in this expense".formatted(req.name())
            );
        }

        FolderEntity parent = null;
        if (req.parentId() != null) {
            parent = repository.findById(req.parentId())
                    .orElseThrow(() -> new NotFoundException("Parent folder not found"));
        }

        FolderMapper.updateEntity(entity, req, parent);
        FolderEntity saved = repository.save(entity);

        return FolderMapper.toResponse(saved);
    }

    /**
     * Realiza a exclusão lógica de uma pasta, registrando a data e hora da remoção.
     *
     * @param id identificador da pasta a ser excluída
     * @throws NotFoundException caso a pasta não seja encontrada
     */
    @Transactional
    public void delete(UUID id) {
        FolderEntity entity = repository.findById(id)
                .orElseThrow(() -> new NotFoundException("Folder %s not found".formatted(id)));

        entity.setDeletedAt(Instant.now());
        repository.save(entity);
    }
}

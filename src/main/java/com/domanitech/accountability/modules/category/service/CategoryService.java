package com.domanitech.accountability.modules.category.service;

import com.domanitech.accountability.modules.category.entity.CategoryEntity;
import com.domanitech.accountability.modules.category.mapper.CategoryMapper;
import com.domanitech.accountability.modules.category.repository.CategoryRepository;
import com.domanitech.accountability.modules.category.request.CreateCategoryRequest;
import com.domanitech.accountability.modules.category.request.UpdateCategoryRequest;
import com.domanitech.accountability.modules.category.response.CategoryResponse;
import com.domanitech.accountability.shared.exception.http.ConflictException;
import com.domanitech.accountability.shared.exception.http.NotFoundException;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

/**
 * Serviço responsável pelo gerenciamento de categorias de despesas.
 * Oferece operações de criação, consulta, atualização e exclusão lógica de categorias.
 */
@Service
@RequiredArgsConstructor
public class CategoryService {

    private final CategoryRepository repository;

    /**
     * Cria uma nova categoria com o nome informado.
     *
     * @param req dados necessários para criação da categoria
     * @return representação da categoria criada
     * @throws ConflictException caso já exista uma categoria com o mesmo nome
     */
    @Transactional
    public CategoryResponse create(CreateCategoryRequest req) {
        if (repository.existsByName(req.name())) {
            throw new ConflictException("Category '%s' already exists".formatted(req.name()));
        }
        return CategoryMapper.toResponse(repository.save(CategoryMapper.toEntity(req)));
    }

    /**
     * Retorna a lista de todas as categorias cadastradas.
     *
     * @return lista de categorias
     */
    @Transactional(readOnly = true)
    public List<CategoryResponse> findAll() {
        return repository.findAll()
                .stream()
                .map(CategoryMapper::toResponse)
                .toList();
    }

    /**
     * Busca uma categoria pelo seu identificador único.
     *
     * @param id identificador da categoria
     * @return representação da categoria encontrada
     * @throws NotFoundException caso a categoria não seja encontrada
     */
    @Transactional(readOnly = true)
    public CategoryResponse findById(UUID id) {
        return CategoryMapper.toResponse(getOrThrow(id));
    }

    /**
     * Atualiza os dados de uma categoria existente.
     *
     * @param id  identificador da categoria a ser atualizada
     * @param req dados de atualização da categoria
     * @return representação da categoria atualizada
     * @throws NotFoundException caso a categoria não seja encontrada
     * @throws ConflictException caso o novo nome já esteja em uso por outra categoria
     */
    @Transactional
    public CategoryResponse update(UUID id, UpdateCategoryRequest req) {
        CategoryEntity entity = getOrThrow(id);
        if (!entity.getName().equals(req.name()) && repository.existsByName(req.name())) {
            throw new ConflictException("Category '%s' already exists".formatted(req.name()));
        }
        CategoryMapper.updateEntity(req, entity);
        return CategoryMapper.toResponse(repository.save(entity));
    }

    /**
     * Realiza a exclusão lógica de uma categoria, marcando-a como inativa.
     *
     * @param id identificador da categoria a ser excluída
     * @throws NotFoundException caso a categoria não seja encontrada
     */
    @Transactional
    public void delete(UUID id) {
        CategoryEntity entity = getOrThrow(id);
        entity.setActive(false);
        entity.setDeletedAt(Instant.now());
        repository.save(entity);
    }

    // ── Internal helper ───────────────────────────────────────────────────────

    private CategoryEntity getOrThrow(UUID id) {
        return repository.findById(id)
                .orElseThrow(() -> new NotFoundException("Category %s not found".formatted(id)));
    }
}

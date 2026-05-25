package com.domanitech.accountability.modules.help.service;

import com.domanitech.accountability.modules.help.entity.HelpArticleEntity;
import com.domanitech.accountability.modules.help.mapper.HelpArticleMapper;
import com.domanitech.accountability.modules.help.repository.HelpArticleRepository;
import com.domanitech.accountability.modules.help.request.CreateHelpArticleRequest;
import com.domanitech.accountability.modules.help.request.UpdateHelpArticleRequest;
import com.domanitech.accountability.modules.help.response.HelpArticleResponse;
import com.domanitech.accountability.shared.exception.http.NotFoundException;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;

/**
 * Serviço responsável pelo gerenciamento dos artigos da central de ajuda.
 * Oferece operações de consulta (todos ou apenas publicados), criação, atualização e exclusão de artigos.
 */
@Service
@RequiredArgsConstructor
public class HelpArticleService {

    private final HelpArticleRepository repository;

    /**
     * Retorna todos os artigos da central de ajuda, incluindo rascunhos,
     * ordenados por ordem de exibição e data de criação.
     *
     * @return lista de {@link HelpArticleResponse} com todos os artigos
     */
    @Transactional(readOnly = true)
    public List<HelpArticleResponse> listAll() {
        return repository.findAllByOrderByDisplayOrderAscCreatedAtAsc()
                .stream()
                .map(HelpArticleMapper::toResponse)
                .toList();
    }

    /**
     * Retorna apenas os artigos publicados da central de ajuda,
     * ordenados por ordem de exibição e data de criação.
     *
     * @return lista de {@link HelpArticleResponse} com os artigos publicados
     */
    @Transactional(readOnly = true)
    public List<HelpArticleResponse> listPublished() {
        return repository.findByPublishedTrueOrderByDisplayOrderAscCreatedAtAsc()
                .stream()
                .map(HelpArticleMapper::toResponse)
                .toList();
    }

    /**
     * Busca um artigo pelo seu identificador único.
     *
     * @param id UUID do artigo
     * @return {@link HelpArticleResponse} com os dados do artigo
     * @throws com.domanitech.accountability.shared.exception.http.NotFoundException
     *         se o artigo não for encontrado
     */
    @Transactional(readOnly = true)
    public HelpArticleResponse findById(UUID id) {
        return HelpArticleMapper.toResponse(getOrThrow(id));
    }

    /**
     * Cria um novo artigo na central de ajuda.
     *
     * @param request dados do artigo a ser criado
     * @return {@link HelpArticleResponse} com os dados do artigo criado
     */
    @Transactional
    public HelpArticleResponse create(CreateHelpArticleRequest request) {
        HelpArticleEntity entity = HelpArticleMapper.toEntity(request);
        return HelpArticleMapper.toResponse(repository.save(entity));
    }

    /**
     * Atualiza os dados de um artigo existente.
     *
     * @param id      UUID do artigo a ser atualizado
     * @param request dados atualizados do artigo
     * @return {@link HelpArticleResponse} com os dados atualizados
     * @throws com.domanitech.accountability.shared.exception.http.NotFoundException
     *         se o artigo não for encontrado
     */
    @Transactional
    public HelpArticleResponse update(UUID id, UpdateHelpArticleRequest request) {
        HelpArticleEntity entity = getOrThrow(id);
        entity.setTitle(request.title());
        entity.setContent(request.content());
        entity.setCategory(request.category());
        entity.setPublished(request.published());
        entity.setDisplayOrder(request.displayOrder());
        return HelpArticleMapper.toResponse(repository.save(entity));
    }

    /**
     * Remove permanentemente um artigo da central de ajuda.
     *
     * @param id UUID do artigo a ser excluído
     * @throws com.domanitech.accountability.shared.exception.http.NotFoundException
     *         se o artigo não for encontrado
     */
    @Transactional
    public void delete(UUID id) {
        HelpArticleEntity entity = getOrThrow(id);
        repository.delete(entity);
    }

    private HelpArticleEntity getOrThrow(UUID id) {
        return repository.findById(id)
                .orElseThrow(() -> new NotFoundException("Artigo não encontrado: " + id));
    }
}

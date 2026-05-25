package com.domanitech.accountability.modules.accountabilities.documents.folder.service;

import com.domanitech.accountability.modules.accountabilities.documents.folder.entity.AccountabilityFolderEntity;
import com.domanitech.accountability.modules.accountabilities.documents.folder.mapper.AccountabilityFolderMapper;
import com.domanitech.accountability.modules.accountabilities.documents.folder.repository.AccountabilityFolderRepository;
import com.domanitech.accountability.modules.accountabilities.documents.folder.request.CreateFolderRequest;
import com.domanitech.accountability.modules.accountabilities.documents.folder.response.FolderResponse;
import com.domanitech.accountability.modules.accountabilities.core.entity.AccountabilityEntity;
import com.domanitech.accountability.modules.accountabilities.core.repository.AccountabilityRepository;
import com.domanitech.accountability.shared.exception.http.NotFoundException;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;

/**
 * Serviço responsável pelo gerenciamento de pastas de documentos em uma accountability.
 * Suporta criação de pastas raiz e subpastas, listagem por nível e exclusão.
 */
@Service
@RequiredArgsConstructor
public class AccountabilityFolderService {

    private final AccountabilityFolderRepository repository;
    private final AccountabilityRepository accountabilityRepository;

    /**
     * Cria uma nova pasta para uma accountability. Se {@code parentId} for informado,
     * a pasta será criada como subpasta da pasta pai correspondente.
     *
     * @param accountabilityId identificador UUID da accountability
     * @param req              dados da pasta a ser criada (nome e, opcionalmente, pasta pai)
     * @return representação da pasta criada
     * @throws NotFoundException se a accountability ou a pasta pai não forem encontradas
     */
    @Transactional
    public FolderResponse create(UUID accountabilityId, CreateFolderRequest req) {
        AccountabilityEntity accountability = accountabilityRepository.findById(accountabilityId)
            .orElseThrow(() -> new NotFoundException("Accountability not found"));

        AccountabilityFolderEntity parent = null;
        if (req.parentId() != null) {
            parent = repository.findById(req.parentId())
                .orElseThrow(() -> new NotFoundException("Parent folder not found"));
        }

        AccountabilityFolderEntity folder = AccountabilityFolderEntity.builder()
            .accountability(accountability)
            .name(req.name())
            .parent(parent)
            .build();

        return AccountabilityFolderMapper.toResponse(repository.save(folder));
    }

    /**
     * Retorna as pastas raiz (sem pasta pai) de uma accountability.
     *
     * @param accountabilityId identificador UUID da accountability
     * @return lista de pastas raiz da accountability
     * @throws NotFoundException se a accountability não for encontrada
     */
    @Transactional(readOnly = true)
    public List<FolderResponse> findRootFolders(UUID accountabilityId) {
        if (!accountabilityRepository.existsById(accountabilityId)) {
            throw new NotFoundException("Accountability not found");
        }
        return repository.findByAccountabilityIdAndParentIsNull(accountabilityId)
            .stream()
            .map(AccountabilityFolderMapper::toResponse)
            .toList();
    }

    /**
     * Retorna as subpastas diretas de uma pasta pai.
     *
     * @param parentId identificador UUID da pasta pai
     * @return lista de subpastas contidas na pasta pai
     * @throws NotFoundException se a pasta pai não for encontrada
     */
    @Transactional(readOnly = true)
    public List<FolderResponse> findSubFolders(UUID parentId) {
        repository.findById(parentId)
            .orElseThrow(() -> new NotFoundException("Folder not found"));
        return repository.findByParentId(parentId)
            .stream()
            .map(AccountabilityFolderMapper::toResponse)
            .toList();
    }

    /**
     * Remove uma pasta pelo seu identificador.
     *
     * @param folderId identificador UUID da pasta a ser removida
     * @throws NotFoundException se a pasta não for encontrada
     */
    @Transactional
    public void delete(UUID folderId) {
        AccountabilityFolderEntity folder = repository.findById(folderId)
            .orElseThrow(() -> new NotFoundException("Folder not found"));
        repository.delete(folder);
    }
}

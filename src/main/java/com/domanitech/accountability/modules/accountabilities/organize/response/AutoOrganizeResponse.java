package com.domanitech.accountability.modules.accountabilities.organize.response;

import com.domanitech.accountability.modules.accountabilities.documents.folder.response.FolderResponse;
import com.domanitech.accountability.modules.accountabilities.organize.enums.OrganizeStrategy;

import java.util.List;

/**
 * Resultado da operação de organização automática.
 *
 * @param strategy        estratégia aplicada
 * @param foldersCreated  quantidade de novas pastas criadas
 * @param documentsMoved  quantidade de documentos realocados para uma nova pasta
 * @param folders         pastas criadas/utilizadas como destino
 */
public record AutoOrganizeResponse(
        OrganizeStrategy strategy,
        int foldersCreated,
        int documentsMoved,
        List<FolderResponse> folders
) {}

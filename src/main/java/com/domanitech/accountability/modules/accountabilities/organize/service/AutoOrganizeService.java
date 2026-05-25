package com.domanitech.accountability.modules.accountabilities.organize.service;

import com.domanitech.accountability.modules.accountabilities.core.entity.AccountabilityEntity;
import com.domanitech.accountability.modules.accountabilities.core.repository.AccountabilityRepository;
import com.domanitech.accountability.modules.accountabilities.documents.file.entity.AccountabilityDocumentEntity;
import com.domanitech.accountability.modules.accountabilities.documents.file.entity.AccountabilityDocumentOcrDetailsEntity;
import com.domanitech.accountability.modules.accountabilities.documents.file.enums.AccountabilityDocumentType;
import com.domanitech.accountability.modules.accountabilities.documents.file.repository.AccountabilityDocumentRepository;
import com.domanitech.accountability.modules.accountabilities.documents.folder.entity.AccountabilityFolderEntity;
import com.domanitech.accountability.modules.accountabilities.documents.folder.mapper.AccountabilityFolderMapper;
import com.domanitech.accountability.modules.accountabilities.documents.folder.repository.AccountabilityFolderRepository;
import com.domanitech.accountability.modules.accountabilities.documents.folder.response.FolderResponse;
import com.domanitech.accountability.modules.accountabilities.organize.enums.OrganizeStrategy;
import com.domanitech.accountability.modules.accountabilities.organize.response.AutoOrganizeResponse;
import com.domanitech.accountability.shared.exception.http.NotFoundException;
import lombok.RequiredArgsConstructor;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.cache.annotation.Caching;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.ZoneOffset;
import java.time.format.TextStyle;
import java.util.*;
import java.util.stream.Collectors;

/**
 * Serviço de organização automática de documentos de uma accountability em pastas.
 * Suporta três estratégias: por tipo de documento ({@code BY_TYPE}), por período de
 * criação ({@code BY_DATE}) e por fornecedor extraído via OCR ({@code BY_SUPPLIER}).
 * Cria pastas automaticamente quando necessário e redistribui os documentos entre elas.
 */
@Service
@RequiredArgsConstructor
public class AutoOrganizeService {

    private static final String[] MONTH_PT = {
            "Jan", "Fev", "Mar", "Abr", "Mai", "Jun",
            "Jul", "Ago", "Set", "Out", "Nov", "Dez"
    };

    private final AccountabilityFolderRepository folderRepository;
    private final AccountabilityDocumentRepository documentRepository;
    private final AccountabilityRepository accountabilityRepository;

    // ── Public entry-point ────────────────────────────────────────────────────

    /**
     * Executa a organização automática dos documentos de uma accountability conforme a estratégia informada.
     * Invalida os caches de conciliação e score de risco após a reorganização.
     *
     * @param accountabilityId identificador UUID da accountability a ser organizada
     * @param strategy         estratégia de organização: {@code BY_TYPE}, {@code BY_DATE} ou {@code BY_SUPPLIER}
     * @return resultado da organização contendo a estratégia utilizada, o número de pastas criadas,
     *         documentos movidos e a lista de pastas envolvidas
     * @throws NotFoundException se a accountability não for encontrada
     */
    @Transactional
    @Caching(evict = {
            @CacheEvict(value = "reconciliation", key = "#accountabilityId"),
            @CacheEvict(value = "riskScore", key = "#accountabilityId"),
    })
    public AutoOrganizeResponse organize(UUID accountabilityId, OrganizeStrategy strategy) {
        AccountabilityEntity accountability = accountabilityRepository.findById(accountabilityId)
                .orElseThrow(() -> new NotFoundException("Accountability not found"));

        return switch (strategy) {
            case BY_TYPE -> organizeByType(accountability);
            case BY_DATE -> organizeByDate(accountability);
            case BY_SUPPLIER -> organizeBySupplier(accountability);
        };
    }

    // ── Estratégia: por tipo de documento ─────────────────────────────────────

    private AutoOrganizeResponse organizeByType(AccountabilityEntity accountability) {
        UUID id = accountability.getId();

        List<AccountabilityFolderEntity> rootFolders =
                folderRepository.findByAccountabilityIdAndParentIsNull(id);

        List<AccountabilityDocumentEntity> allDocs = loadAllDocs(id);

        int foldersCreated = 0;
        Map<AccountabilityDocumentType, AccountabilityFolderEntity> typeMap =
                new EnumMap<>(AccountabilityDocumentType.class);

        for (AccountabilityDocumentType type : AccountabilityDocumentType.values()) {
            String name = nameForType(type);
            Optional<AccountabilityFolderEntity> existing = rootFolders.stream()
                    .filter(f -> f.getName().equalsIgnoreCase(name))
                    .findFirst();

            if (existing.isPresent()) {
                typeMap.put(type, existing.get());
            } else {
                AccountabilityFolderEntity created = folderRepository.save(
                        AccountabilityFolderEntity.builder()
                                .accountability(accountability)
                                .name(name)
                                .build());
                typeMap.put(type, created);
                foldersCreated++;
            }
        }

        int moved = 0;
        for (AccountabilityDocumentEntity doc : allDocs) {
            AccountabilityFolderEntity target = typeMap.get(doc.getDocumentType());
            if (target != null && !target.getId().equals(doc.getFolder().getId())) {
                doc.setFolder(target);  // JPA dirty-check persists on commit
                moved++;
            }
        }

        List<FolderResponse> folders = typeMap.values().stream()
                .map(AccountabilityFolderMapper::toResponse)
                .toList();

        return new AutoOrganizeResponse(OrganizeStrategy.BY_TYPE, foldersCreated, moved, folders);
    }

    // ── Estratégia: por período (mês de criação do documento) ─────────────────

    private AutoOrganizeResponse organizeByDate(AccountabilityEntity accountability) {
        UUID id = accountability.getId();

        List<AccountabilityFolderEntity> rootFolders =
                folderRepository.findByAccountabilityIdAndParentIsNull(id);

        List<AccountabilityDocumentEntity> allDocs = loadAllDocs(id);

        // Agrupa documentos pelo rótulo de mês/ano (usa createdAt — sempre disponível)
        Map<String, List<AccountabilityDocumentEntity>> byMonth = allDocs.stream()
                .collect(Collectors.groupingBy(doc -> {
                    var date = doc.getCreatedAt().atZone(ZoneOffset.UTC).toLocalDate();
                    return MONTH_PT[date.getMonthValue() - 1] + " " + date.getYear();
                }));

        int foldersCreated = 0;
        int moved = 0;
        List<FolderResponse> usedFolders = new ArrayList<>();

        for (Map.Entry<String, List<AccountabilityDocumentEntity>> entry : byMonth.entrySet()) {
            String label = entry.getKey();
            List<AccountabilityDocumentEntity> docs = entry.getValue();

            AccountabilityFolderEntity folder = rootFolders.stream()
                    .filter(f -> f.getName().equalsIgnoreCase(label))
                    .findFirst()
                    .orElse(null);

            if (folder == null) {
                folder = folderRepository.save(
                        AccountabilityFolderEntity.builder()
                                .accountability(accountability)
                                .name(label)
                                .build());
                foldersCreated++;
            }

            for (AccountabilityDocumentEntity doc : docs) {
                if (!folder.getId().equals(doc.getFolder().getId())) {
                    doc.setFolder(folder);
                    moved++;
                }
            }

            usedFolders.add(AccountabilityFolderMapper.toResponse(folder));
        }

        return new AutoOrganizeResponse(OrganizeStrategy.BY_DATE, foldersCreated, moved, usedFolders);
    }

    // ── Estratégia: por fornecedor / emissor ─────────────────
    private AutoOrganizeResponse organizeBySupplier(AccountabilityEntity accountability) {
        UUID id = accountability.getId();

        List<AccountabilityFolderEntity> rootFolders =
                folderRepository.findByAccountabilityIdAndParentIsNull(id);

        List<AccountabilityDocumentEntity> allDocs = loadAllDocs(id);

        Map<String, List<AccountabilityDocumentEntity>> grouped = allDocs.stream()
                .collect(Collectors.groupingBy(doc -> {
                    AccountabilityDocumentOcrDetailsEntity ocr = doc.getOcrDetails();

                    if (ocr == null || ocr.getSupplierName() == null || ocr.getSupplierName().isBlank()) {
                        return "Fornecedor não identificado";
                    }

                    return normalizeName(ocr.getSupplierName());
                }));

        int foldersCreated = 0;
        int moved = 0;

        List<FolderResponse> usedFolders = new ArrayList<>();

        for (Map.Entry<String, List<AccountabilityDocumentEntity>> entry : grouped.entrySet()) {
            String supplierName = entry.getKey();
            List<AccountabilityDocumentEntity> docs = entry.getValue();

            AccountabilityFolderEntity folder = rootFolders.stream()
                    .filter(f -> f.getName().equalsIgnoreCase(supplierName))
                    .findFirst()
                    .orElse(null);

            if (folder == null) {
                folder = folderRepository.save(
                        AccountabilityFolderEntity.builder()
                                .accountability(accountability)
                                .name(supplierName)
                                .build()
                );
                foldersCreated++;
            }

            for (AccountabilityDocumentEntity doc : docs) {
                if (doc.getFolder() == null || !folder.getId().equals(doc.getFolder().getId())) {
                    doc.setFolder(folder);
                    moved++;
                }
            }

            usedFolders.add(AccountabilityFolderMapper.toResponse(folder));
        }

        return new AutoOrganizeResponse(
                OrganizeStrategy.BY_SUPPLIER,
                foldersCreated,
                moved,
                usedFolders
        );
    }


    // ── Helpers ───────────────────────────────────────────────────────────────

    private List<AccountabilityDocumentEntity> loadAllDocs(UUID accountabilityId) {
        List<UUID> folderIds = folderRepository.findByAccountabilityId(accountabilityId)
                .stream().map(AccountabilityFolderEntity::getId).toList();
        if (folderIds.isEmpty()) return List.of();
        return documentRepository.findByFolderIdIn(folderIds);
    }

    private String normalizeName(String name) {
        String normalized = name.trim().toLowerCase();

        normalized = Arrays.stream(normalized.split(" "))
                .map(word -> word.isBlank()
                        ? word
                        : Character.toUpperCase(word.charAt(0)) + word.substring(1))
                .collect(Collectors.joining(" "));

        return normalized;
    }

    private static String nameForType(AccountabilityDocumentType type) {
        return switch (type) {
            case NOTA_FISCAL         -> "Notas Fiscais";
            case RECEIPT             -> "Comprovantes";
            case BANK_STATEMENT      -> "Extratos Bancários";
            case SUPPORTING_DOCUMENT -> "Documentos de Suporte";
        };
    }
}

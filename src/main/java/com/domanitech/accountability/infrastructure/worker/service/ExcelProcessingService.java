package com.domanitech.accountability.infrastructure.worker.service;

import com.domanitech.accountability.infrastructure.worker.data.ExcelReportRow;
import lombok.extern.slf4j.Slf4j;
import org.apache.poi.ss.usermodel.*;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.springframework.stereotype.Service;

import java.io.ByteArrayInputStream;
import java.math.BigDecimal;
import java.text.Normalizer;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Lê o relatório Excel de prestação de contas e extrai as linhas de despesa.
 *
 * Layout do arquivo:
 *   Linhas 1–6 → metadados (ignoradas)
 *   Linha 7    → header real das colunas  ← colunas localizadas PELO NOME
 *   Linha 8+   → dados
 *
 * Colunas obrigatórias (pelo nome exato do header):
 *   "Status"
 *   "Descrição Favorecido"
 *   "Documento"
 *   "Dt. Emissão"
 *   "Dt. Realização"
 *   "Valor Emissão Líquido"
 *   "Valor Realizado"
 *
 * Coluna auxiliar (para mapear categoria):
 *   "Descr. Conta Financeira"
 */
@Slf4j
@Service
public class ExcelProcessingService {

    // Nomes reais das colunas no header do arquivo
    private static final String H_STATUS          = "Status";
    private static final String H_SUPPLIER_NAME   = "Descrição Favorecido";
    private static final String H_DOCUMENT        = "Documento";
    private static final String H_EMISSION_DATE   = "Dt. Emissão";
    private static final String H_REALIZATION_DATE= "Dt. Realização";
    private static final String H_NET_EMISSION    = "Valor Emissão Líquido";
    private static final String H_REALIZED_VALUE  = "Valor Realizado";
    private static final String H_ACCOUNT_DESC    = "Descr. Conta Financeira";

    public List<ExcelReportRow> processExcel(byte[] fileBytes) {

        List<ExcelReportRow> rows = new ArrayList<>();

        try (Workbook workbook = new XSSFWorkbook(new ByteArrayInputStream(fileBytes))) {

            Sheet sheet = workbook.getSheetAt(0);

            // ── 1. Lê o header e monta o mapa nome → índice ──────────────
            Row headerRow = null;
            int headerIndex = -1;

            for (int i = 0; i <= sheet.getLastRowNum(); i++) {
                Row row = sheet.getRow(i);
                if (row == null) continue;

                for (Cell cell : row) {
                    String value = getCellRawString(cell);

                    if (value != null && normalize(value).contains("status")) {
                        headerRow = row;
                        headerIndex = i;
                        break;
                    }
                }

                if (headerRow != null) break;
            }

            if (headerRow == null) {
                throw new RuntimeException("Header não encontrado automaticamente");
            }

            log.info("Header encontrado na linha: {}", headerIndex + 1);

            Map<String, Integer> colIndex = buildColumnMap(headerRow);
            log.info("Colunas encontradas no header: {}", colIndex.keySet());

            // Valida se todas as colunas obrigatórias existem
            validateRequiredColumns(colIndex,
                    H_STATUS, H_SUPPLIER_NAME, H_DOCUMENT,
                    H_EMISSION_DATE, H_REALIZATION_DATE,
                    H_NET_EMISSION, H_REALIZED_VALUE);

            // ── 2. Lê os dados a partir da linha seguinte ao header ───────
            for (int i = headerIndex + 1; i <= sheet.getLastRowNum(); i++) {

                Row row = sheet.getRow(i);
                if (row == null) continue;

                String supplierName = getCellString(row, colIndex.get(H_SUPPLIER_NAME));

                if (supplierName == null || supplierName.isBlank()) {
                    log.debug("Linha {} ignorada (favorecido vazio)", i + 1);
                    continue;
                }

                ExcelReportRow extracted = new ExcelReportRow(
                        getCellString(row, colIndex.get(H_STATUS)),
                        supplierName,
                        getCellString(row, colIndex.get(H_DOCUMENT)),
                        getCellDate(row, colIndex.get(H_EMISSION_DATE)),
                        getCellDate(row, colIndex.get(H_REALIZATION_DATE)),
                        getCellDecimal(row, colIndex.get(H_NET_EMISSION)),
                        getCellDecimal(row, colIndex.get(H_REALIZED_VALUE)),
                        getCellString(row, colIndex.getOrDefault(H_ACCOUNT_DESC, -1))
                );

                rows.add(extracted);
                log.debug("Linha {} extraída: favorecido={}, valor={}, conta={}",
                        i + 1, supplierName, extracted.realizedValue(), extracted.accountDescription());
            }

        } catch (Exception e) {
            log.error("Falha ao processar arquivo Excel: {}", e.getMessage(), e);
            throw new RuntimeException("Failed to process Excel file", e);
        }

        log.info("Processamento Excel concluído. {} linhas extraídas.", rows.size());
        return rows;
    }

    // ── Lê o header e monta mapa: nome normalizado → índice ──────────────

    private Map<String, Integer> buildColumnMap(Row headerRow) {
        Map<String, Integer> map = new HashMap<>();

        for (Cell cell : headerRow) {
            if (cell == null) continue;
            String raw = getCellRawString(cell);
            if (raw != null && !raw.isBlank()) {
                // Chave = texto original limpo (sem espaços extras)
                map.put(raw.trim(), cell.getColumnIndex());
                // Chave normalizada (sem acentos) como fallback
                map.putIfAbsent(normalize(raw), cell.getColumnIndex());
            }
        }

        return map;
    }

    private void validateRequiredColumns(Map<String, Integer> colIndex, String... required) {
        List<String> missing = new ArrayList<>();

        for (String col : required) {
            if (!colIndex.containsKey(col) && !colIndex.containsKey(normalize(col))) {
                missing.add(col);
            }
        }

        if (!missing.isEmpty()) {
            throw new RuntimeException(
                    "Colunas obrigatórias não encontradas no header: " + missing
            );
        }
    }

    /** Remove acentos e normaliza para comparação tolerante */
    private String normalize(String text) {
        if (text == null) return null;
        return Normalizer.normalize(text.trim(), Normalizer.Form.NFD)
                .replaceAll("\\p{InCombiningDiacriticalMarks}", "")
                .toLowerCase();
    }

    // ── Helpers de leitura de célula ──────────────────────────────────────

    private String getCellString(Row row, int col) {
        if (col < 0) return null;
        Cell cell = row.getCell(col);
        return getCellRawString(cell);
    }

    private String getCellRawString(Cell cell) {
        if (cell == null) return null;
        return switch (cell.getCellType()) {
            case STRING  -> cell.getStringCellValue().trim();
            case NUMERIC -> String.valueOf((long) cell.getNumericCellValue());
            case BOOLEAN -> String.valueOf(cell.getBooleanCellValue());
            default      -> null;
        };
    }

    private BigDecimal getCellDecimal(Row row, int col) {
        if (col < 0) return BigDecimal.ZERO;
        Cell cell = row.getCell(col);
        if (cell == null) return BigDecimal.ZERO;

        return switch (cell.getCellType()) {
            case NUMERIC -> BigDecimal.valueOf(cell.getNumericCellValue());
            case STRING  -> {
                try {
                    String raw = cell.getStringCellValue().trim()
                            .replace("R$", "")
                            .replace(" ", "")
                            .replace(",", ".");
                    yield new BigDecimal(raw);
                } catch (NumberFormatException e) {
                    log.warn("Não foi possível converter valor '{}', usando 0", cell.getStringCellValue());
                    yield BigDecimal.ZERO;
                }
            }
            default -> BigDecimal.ZERO;
        };
    }

    private LocalDate getCellDate(Row row, int col) {
        if (col < 0) return null;
        Cell cell = row.getCell(col);
        if (cell == null) return null;

        try {
            if (cell.getCellType() == CellType.NUMERIC && DateUtil.isCellDateFormatted(cell)) {
                return cell.getLocalDateTimeCellValue().toLocalDate();
            }

            if (cell.getCellType() == CellType.STRING) {
                String raw = cell.getStringCellValue().trim();
                // Aceita dd.MM.yyyy ou dd/MM/yyyy
                String[] parts = raw.contains(".") ? raw.split("\\.") : raw.split("/");
                if (parts.length == 3) {
                    return LocalDate.of(
                            Integer.parseInt(parts[2]),
                            Integer.parseInt(parts[1]),
                            Integer.parseInt(parts[0])
                    );
                }
            }
        } catch (Exception e) {
            log.warn("Não foi possível converter data na coluna {}: {}", col, e.getMessage());
        }

        return null;
    }
}

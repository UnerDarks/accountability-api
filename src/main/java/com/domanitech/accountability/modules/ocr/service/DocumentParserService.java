package com.domanitech.accountability.modules.ocr.service;

import com.domanitech.accountability.modules.ocr.data.InvoiceExtractionResult;
import com.domanitech.accountability.modules.ocr.data.ReceiptExtractionResult;
import com.google.cloud.documentai.v1beta3.Document;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Serviço responsável por interpretar o resultado do Google Document AI e extrair
 * dados estruturados de notas fiscais (NFS-e) e comprovantes de pagamento brasileiros.
 * Aplica uma cadeia de estratégias de fallback (campos estruturados → regex no texto bruto)
 * para lidar com as limitações do modelo genérico do Document AI em documentos fiscais brasileiros.
 */
@Slf4j
@Service
public class DocumentParserService {

    /**
     * Extrai os dados estruturados de uma nota fiscal (NFS-e) a partir do resultado do Document AI.
     * Aplica fallbacks via regex no texto bruto para campos como número da nota e valor total
     * quando o modelo não os retorna de forma estruturada.
     *
     * @param document documento processado pelo Google Document AI
     * @return {@link InvoiceExtractionResult} com os dados extraídos da nota fiscal
     */
    public InvoiceExtractionResult parserInvoice(Document document) {

        Map<String, String> fields = extractFields(document);

        // ── Invoice ID ────────────────────────────────────────────────────────
        // Document AI às vezes não extrai o número da nota como campo estruturado
        // → fallback para extração via regex no texto bruto
        String invoiceId = firstNonNull(fields, "invoice_id", "document_id", "invoice_number");
        if (invoiceId == null) {
            invoiceId = extractInvoiceIdFromText(document);
        }

        // ── Data ──────────────────────────────────────────────────────────────
        String rawDate = firstNonNull(fields, "invoice_date", "document_date");

        // ── Total amount ──────────────────────────────────────────────────────
        // Para NFS-e brasileira o Document AI retorna o valor bruto no campo "vat"
        // (tratado como imposto pelo modelo genérico), não em "total_amount".
        BigDecimal total = parseMoney(firstNonNull(fields, "total_amount", "gross_amount", "subtotal"));
        if (total == null) {
            total = extractTotalFromText(document);
        }
        if (total == null) {
            // Último recurso: usa o maior valor do campo "vat" —
            // em NFS-e o modelo genérico do Document AI coloca o valor do serviço aqui
            total = extractLargestVatAsTotal(document);
        }

        // ── Net amount ────────────────────────────────────────────────────────
        BigDecimal net = parseMoney(firstNonNull(fields, "net_amount", "amount_due", "total_net_amount"));
        if (net == null) {
            net = extractNetFromText(document);
        }
        if (net == null && total != null) {
            // Fallback: net = total − menor vat (ISS retido na fonte)
            // Para NFS-e: vat maior = valor bruto do serviço; vat menor = ISS
            net = calculateNetFromVat(total, document);
        }

        log.info("Invoice extraído → id='{}' | data='{}' | total={} | net={}",
                invoiceId, rawDate, total, net);

        return new InvoiceExtractionResult(
                fields.get("supplier_name"),
                firstNonNull(fields, "supplier_tax_id", "supplier_cnpj"),
                invoiceId,
                parseDate(rawDate),
                total,
                net
        );
    }

    /**
     * Extrai os dados estruturados de um comprovante de pagamento bancário a partir do resultado do Document AI.
     * Prioriza o beneficiário real do pagamento em detrimento do banco emissor,
     * aplicando fallbacks via regex quando o modelo não retorna os campos esperados.
     *
     * @param document documento processado pelo Google Document AI
     * @return {@link ReceiptExtractionResult} com os dados extraídos do comprovante
     */
    public ReceiptExtractionResult parserReceipt(Document document) {

        Map<String, String> fields = extractFields(document);

        // Em comprovantes bancários (Sicredi, BB, etc.) o Document AI coloca o BANCO
        // como supplier_name — o que realmente importa é quem recebeu o pagamento.
        // Prioridade: receiver_name > extração de texto > supplier_name (último recurso)
        String payeeName = firstNonNull(fields, "receiver_name");
        if (payeeName == null) {
            payeeName = extractReceiverNameFromText(document);
        }
        if (payeeName == null) {
            payeeName = fields.get("supplier_name"); // pode ser o banco — melhor do que nada
        }

        // CNPJ/CPF de quem recebeu o pagamento.
        // Document AI raramente retorna isso para comprovantes bancários → fallback em texto.
        String payeeCnpj = firstNonNull(fields, "receiver_tax_id", "supplier_tax_id", "supplier_cnpj");
        if (payeeCnpj == null) {
            payeeCnpj = extractReceiverTaxIdFromText(document);
        }

        // Número do documento: receipt_id, reservation_id (Sicredi), document_id, invoice_id
        String docNumber = firstNonNull(fields, "receipt_id", "reservation_id", "document_id", "invoice_id");

        // Data: receipt_date prioritário; purchase_time vem como "HH:mm:ss" e não é parseável como data
        String rawDate = firstNonNull(fields, "receipt_date", "document_date");

        BigDecimal total = parseMoney(fields.get("total_amount"));
        if (total == null) {
            total = extractTotalFromText(document);
        }

        log.info("Receipt extraído → pagador='{}' | cnpj='{}' | doc='{}' | data='{}' | total={}",
                payeeName, payeeCnpj, docNumber, rawDate, total);

        return new ReceiptExtractionResult(
                payeeName,
                payeeCnpj,
                docNumber,
                parseDate(rawDate),
                total
        );
    }

    // ── field extraction ──────────────────────────────────────────────────────

    /**
     * Extrai todos os campos do documento retornado pelo Document AI.
     *
     * IMPORTANTE: loga todos os campos em nível INFO para facilitar o diagnóstico
     * de mapeamentos incorretos (nomes de campo diferentes do esperado).
     * Remova ou baixe para DEBUG após confirmar os nomes corretos em produção.
     */
    private Map<String, String> extractFields(Document document) {

        Map<String, String> fields = new LinkedHashMap<>();

        log.info("=== Document AI — {} entidade(s) extraída(s) ===", document.getEntitiesCount());

        for (Document.Entity entity : document.getEntitiesList()) {

            String type  = entity.getType();
            String value = resolveEntityValue(entity);

            // Loga SEMPRE — essencial para diagnosticar nomes de campo inesperados
            log.info("  [FIELD] type='{}' | value='{}' | confidence={}",
                    type, value, entity.getConfidence());

            // Só insere o campo uma vez (primeiro valor vence em caso de duplicata)
            if (value != null && !value.isBlank()) {
                fields.putIfAbsent(type, value);
            }
        }

        if (fields.isEmpty()) {
            log.warn("Document AI não retornou nenhum campo reconhecível — verifique o processador configurado");
        }

        return fields;
    }

    private String resolveEntityValue(Document.Entity entity) {

        if (entity.hasNormalizedValue()) {
            var normalized = entity.getNormalizedValue();

            if (normalized.hasMoneyValue()) {
                var money = normalized.getMoneyValue();
                // units = parte inteira; nanos = fração (0–999_999_999 → divide por 1e9)
                return BigDecimal.valueOf(money.getUnits())
                        .add(BigDecimal.valueOf(money.getNanos(), 9))
                        .setScale(2, RoundingMode.HALF_UP)
                        .toPlainString();
            }

            if (normalized.hasDateValue()) {
                var d = normalized.getDateValue();
                // yyyy-MM-dd para ser parseado corretamente por parseDate()
                return "%04d-%02d-%02d".formatted(d.getYear(), d.getMonth(), d.getDay());
            }

            // Outros tipos normalizados (texto, booleano etc.) — usa o text normalizado se disponível
            String normalizedText = normalized.getText();
            if (normalizedText != null && !normalizedText.isBlank()) {
                return normalizedText;
            }
        }

        // Fallback: texto bruto como aparece no documento
        String mention = entity.getMentionText();
        return (mention != null && !mention.isBlank()) ? mention : null;
    }

    // ── helpers ────────────────────────────────────────────────────────────────

    /**
     * Retorna o primeiro valor não-nulo e não-em-branco encontrado entre as chaves informadas.
     * Útil quando o mesmo campo pode vir com nomes diferentes dependendo do processador.
     */
    private String firstNonNull(Map<String, String> fields, String... keys) {
        for (String key : keys) {
            String value = fields.get(key);
            if (value != null && !value.isBlank()) return value;
        }
        return null;
    }

    /**
     * Tenta extrair o número da nota fiscal do texto bruto do documento.
     * Cobre padrões comuns de NFS-e brasileira em ordem do mais específico ao mais genérico.
     */
    private String extractInvoiceIdFromText(Document document) {
        String text = document.getText();
        if (text == null || text.isBlank()) return null;

        List<String> patterns = List.of(
                // Padrões específicos de NFS-e/NF
                "NFS-?e\\s*[Nn][oº°]?\\.?\\s*:?\\s*(\\d+)",
                "Nota\\s+Fiscal\\s+(?:de\\s+Servi[çc]os?\\s+)?[Ee]letr[ôo]nica\\s+[Nn][oº°]?\\.?\\s*:?\\s*(\\d+)",
                "N[uú]mero\\s+da\\s+(?:NFS-?e|Nota)\\s*:?\\s*(\\d+)",
                "N[uú]mero\\s+RPS\\s*:?\\s*(\\d+)",
                "RPS\\s+[Nn][oº°]?\\.?\\s*:?\\s*(\\d+)",
                // Padrão "Número: 123" genérico (pode vir no cabeçalho da NFS-e)
                "N[uú]mero\\s*:?\\s*(\\d{1,10})",
                // "Nº 00001" ou "No. 00001" — qualquer número de 1 a 10 dígitos após "Nº"
                "[Nn][oº°]\\.?\\s*(\\d{1,10})(?!\\s*[./]\\d{3})",   // evita capturar CNPJ (XX.XXX/0001-XX)
                // Formato de competência "2025/00001" — captura a parte numérica da nota
                "\\d{4}/(\\d{1,8})"
        );

        for (String patternStr : patterns) {
            Matcher m = Pattern.compile(patternStr, Pattern.CASE_INSENSITIVE | Pattern.UNICODE_CASE)
                    .matcher(text);
            if (m.find()) {
                String found = m.group(1).trim();
                log.debug("Fallback texto — INVOICE ID via pattern '{}': '{}'", patternStr, found);
                return found;
            }
        }

        log.warn("Fallback texto — INVOICE ID não encontrado. Trecho do documento:\n{}",
                text.length() > 500 ? text.substring(0, 500) + "..." : text);
        return null;
    }

    /**
     * Em NFS-e o Document AI coloca o valor bruto do serviço no campo "vat"
     * (por não ter um modelo específico para NF brasileira).
     * Retorna o maior valor encontrado no campo "vat" como proxy do total.
     */
    private BigDecimal extractLargestVatAsTotal(Document document) {
        // O campo "vat" no mapa já tem apenas o primeiro valor (putIfAbsent).
        // Precisamos iterar as entidades para pegar o maior.
        BigDecimal largest = null;
        for (Document.Entity entity : document.getEntitiesList()) {
            if (!"vat".equalsIgnoreCase(entity.getType())) continue;
            BigDecimal candidate = parseMoney(resolveEntityValue(entity));
            if (candidate == null) continue;
            if (largest == null || candidate.compareTo(largest) > 0) {
                largest = candidate;
            }
        }
        if (largest != null) {
            log.debug("Fallback vat — TOTAL inferido do maior campo 'vat': {}", largest);
        }
        return largest;
    }

    /**
     * Para NFS-e: o campo "vat" pode aparecer duas vezes —
     *   1. valor bruto do serviço (maior)
     *   2. ISS retido (menor)
     * Net = total − ISS (menor vat), desde que o menor vat seja menor que o total
     * e represente um imposto plausível (< 20% do total).
     */
    private BigDecimal calculateNetFromVat(BigDecimal total, Document document) {
        BigDecimal smallest = null;

        for (Document.Entity entity : document.getEntitiesList()) {
            if (!"vat".equalsIgnoreCase(entity.getType())) continue;
            BigDecimal candidate = parseMoney(resolveEntityValue(entity));
            if (candidate == null || candidate.compareTo(BigDecimal.ZERO) <= 0) continue;
            if (smallest == null || candidate.compareTo(smallest) < 0) {
                smallest = candidate;
            }
        }

        if (smallest == null) return null;

        // Só deduz se o imposto for plausível (entre 0% e 20% do total)
        BigDecimal twentyPercent = total.multiply(BigDecimal.valueOf(0.20));
        if (smallest.compareTo(twentyPercent) > 0) {
            log.debug("calculateNetFromVat — menor vat {} > 20% do total {}, não deduzindo", smallest, total);
            return null;
        }

        BigDecimal net = total.subtract(smallest).setScale(2, RoundingMode.HALF_UP);
        log.debug("calculateNetFromVat — net = {} - {} = {}", total, smallest, net);
        return net;
    }

    private BigDecimal extractTotalFromText(Document document) {

        String text = document.getText();

        List<String> keywords = List.of(
                "VALOR TOTAL",
                "VALOR TOTAL DA NFS-E",
                "VALOR DO SERVIÇO",
                "VALOR DO SERVICO"
        );

        for (String keyword : keywords) {

            Pattern pattern = Pattern.compile(
                    keyword + "[^0-9]{0,50}R?\\$?\\s*([0-9\\.,]+)",
                    Pattern.CASE_INSENSITIVE
            );

            Matcher matcher = pattern.matcher(text);

            if (matcher.find()) {
                String value = matcher.group(1);

                log.debug("Fallback texto — TOTAL encontrado via '{}': {}", keyword, value);

                return parseMoney(value);
            }
        }

        return null;
    }

    private BigDecimal extractNetFromText(Document document) {

        String text = document.getText();

        List<String> keywords = List.of(
                "VALOR LÍQUIDO DA NFS-E",
                "VALOR LÍQUIDO DO SERVIÇO",
                "VALOR LÍQUIDO",
                "VALOR LIQUIDO DA NFS-E",
                "VALOR LIQUIDO DO SERVICO",
                "VALOR LIQUIDO",
                "VALOR TOTAL A PAGAR",
                "VALOR A PAGAR",
                "VALOR FINAL",
                "TOTAL A PAGAR",
                "LÍQUIDO A PAGAR"
        );

        for (String keyword : keywords) {

            Pattern pattern = Pattern.compile(
                    keyword + "[^0-9]{0,40}R?\\$?\\s*([0-9\\.,]+)",
                    Pattern.CASE_INSENSITIVE
            );

            Matcher matcher = pattern.matcher(text);

            if (matcher.find()) {
                String value = matcher.group(1);

                log.debug("Fallback texto — VALOR LÍQUIDO encontrado via '{}': {}", keyword, value);

                BigDecimal parsed = parseMoney(value);

                if (parsed != null && parsed.compareTo(BigDecimal.ZERO) > 0) {
                    return parsed;
                }
            }
        }

        return null;
    }

    /**
     * Extrai o nome do beneficiário/favorecido do texto bruto do comprovante.
     * Cobre os rótulos mais comuns em comprovantes bancários brasileiros:
     * "Favorecido", "Beneficiário", "Recebedor", "Destinatário", "Para".
     */
    private String extractReceiverNameFromText(Document document) {
        String text = document.getText();
        if (text == null || text.isBlank()) return null;

        // Cada padrão captura o conteúdo após o rótulo até o fim da linha (ou até CPF/CNPJ/Banco)
        List<String> patterns = List.of(
                "(?:Favorecido|Nome do Favorecido)\\s*:?\\s*(.{3,100}?)\\s*(?:$|\\r?\\n|CPF|CNPJ|Banco|Ag[eê]ncia)",
                "(?:Benefici[aá]rio)\\s*:?\\s*(.{3,100}?)\\s*(?:$|\\r?\\n|CPF|CNPJ|Banco|Ag[eê]ncia)",
                "(?:Recebedor)\\s*:?\\s*(.{3,100}?)\\s*(?:$|\\r?\\n|CPF|CNPJ|Banco|Ag[eê]ncia)",
                "(?:Destinat[aá]rio|Para)\\s*:?\\s*(.{3,100}?)\\s*(?:$|\\r?\\n|CPF|CNPJ|Banco|Ag[eê]ncia)"
        );

        for (String patternStr : patterns) {
            Matcher m = Pattern.compile(patternStr,
                    Pattern.CASE_INSENSITIVE | Pattern.UNICODE_CASE | Pattern.MULTILINE)
                    .matcher(text);
            if (m.find()) {
                String found = m.group(1).trim();
                if (!found.isBlank()) {
                    log.debug("Fallback texto — RECEIVER NAME via pattern '{}': '{}'", patternStr, found);
                    return found;
                }
            }
        }
        return null;
    }

    /**
     * Extrai o CPF ou CNPJ do beneficiário do texto bruto do comprovante.
     * Busca o tax ID próximo aos rótulos de favorecido/beneficiário.
     * Prioriza CNPJ (mais específico) antes de CPF.
     */
    private String extractReceiverTaxIdFromText(Document document) {
        String text = document.getText();
        if (text == null || text.isBlank()) return null;

        List<String> patterns = List.of(
                // CNPJ explicitamente rotulado (próximo a "Favorecido" ou "Beneficiário")
                "(?:Favorecido|Benefici[aá]rio|Recebedor|Destinat[aá]rio)[\\s\\S]{0,200}?"
                        + "(?:CNPJ|CPF/CNPJ)\\s*:?\\s*(\\d{2}\\.\\d{3}\\.\\d{3}/\\d{4}-\\d{2})",
                // CPF explicitamente rotulado próximo ao beneficiário
                "(?:Favorecido|Benefici[aá]rio|Recebedor|Destinat[aá]rio)[\\s\\S]{0,200}?"
                        + "(?:CPF|CPF/CNPJ)\\s*:?\\s*(\\d{3}\\.\\d{3}\\.\\d{3}-\\d{2})",
                // Qualquer CNPJ no formato XX.XXX.XXX/XXXX-XX
                "(\\d{2}\\.\\d{3}\\.\\d{3}/\\d{4}-\\d{2})",
                // Qualquer CPF no formato XXX.XXX.XXX-XX
                "(\\d{3}\\.\\d{3}\\.\\d{3}-\\d{2})"
        );

        for (String patternStr : patterns) {
            Matcher m = Pattern.compile(patternStr,
                    Pattern.CASE_INSENSITIVE | Pattern.UNICODE_CASE)
                    .matcher(text);
            if (m.find()) {
                String found = m.group(1).trim();
                log.debug("Fallback texto — RECEIVER TAX ID via pattern: '{}'", found);
                return found;
            }
        }
        return null;
    }

    // ── parsers ────────────────────────────────────────────────────────────────

    /**
     * Converte uma string monetária nos formatos brasileiro ({@code 1.234,56}) ou americano
     * ({@code 1,234.56}) em um {@link BigDecimal} com duas casas decimais.
     * Retorna {@code null} se a string for nula, vazia ou não puder ser convertida.
     *
     * @param value string com o valor monetário a ser convertido
     * @return valor como {@link BigDecimal} com escala 2, ou {@code null} se inválido
     */
    public BigDecimal parseMoney(String value) {

        if (value == null || value.isBlank()) return null;

        value = value.replaceAll("[^0-9,\\.]", "");

        int lastComma = value.lastIndexOf(",");
        int lastDot = value.lastIndexOf(".");

        if (lastComma > lastDot) {
            // formato brasileiro: 1.234,56
            value = value.replace(".", "");
            value = value.replace(",", ".");
        } else if (lastDot > lastComma) {
            // formato americano: 1,234.56
            value = value.replace(",", "");
        }

        try {
            return new BigDecimal(value).setScale(2, RoundingMode.HALF_UP);
        } catch (NumberFormatException e) {
            return null;
        }
    }

    private LocalDate parseDate(String raw) {
        if (raw == null || raw.isBlank()) return null;

        // após o fix #2 o formato prioritário é yyyy-MM-dd (ISO)
        for (String pattern : List.of("yyyy-MM-dd", "dd/MM/yyyy", "dd-MM-yyyy", "MM/dd/yyyy")) {
            try {
                return LocalDate.parse(raw, DateTimeFormatter.ofPattern(pattern));
            } catch (DateTimeParseException ignored) {
            }
        }

        return null;
    }
}

package com.domanitech.accountability.infrastructure.messaging.consumer;

import com.domanitech.accountability.infrastructure.messaging.config.RabbitMQConfig;
import com.domanitech.accountability.infrastructure.messaging.event.AccountabilityReportUploadedEvent;
import com.domanitech.accountability.infrastructure.storage.service.StorageService;
import com.domanitech.accountability.infrastructure.worker.data.ExcelReportRow;
import com.domanitech.accountability.infrastructure.worker.service.ExcelProcessingService;
import com.domanitech.accountability.modules.accountabilities.details.entity.AccountabilityReportDetailsEntity;
import com.domanitech.accountability.modules.accountabilities.details.repository.AccountabilityReportDetailsRepository;
import com.domanitech.accountability.modules.accountabilities.core.entity.AccountabilityEntity;
import com.domanitech.accountability.modules.accountabilities.core.repository.AccountabilityRepository;
import com.domanitech.accountability.modules.category.entity.CategoryEntity;
import com.domanitech.accountability.modules.category.repository.CategoryRepository;
import com.domanitech.accountability.shared.exception.http.NotFoundException;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.amqp.AmqpRejectAndDontRequeueException;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.List;

/**
 * Consumidor RabbitMQ responsável por processar relatórios Excel de prestações de contas.
 * Escuta a fila de relatórios, faz download do arquivo do GCS, extrai as linhas via
 * {@link ExcelProcessingService} e persiste os detalhes no banco de dados.
 * Rejeita sem re-enfileirar em caso de falha para evitar loops.
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class AccountabilityReportConsumer {

    private final StorageService storageService;
    private final ExcelProcessingService excelProcessingService;
    private final AccountabilityRepository accountabilityRepository;
    private final AccountabilityReportDetailsRepository reportDetailsRepository;
    private final CategoryRepository categoryRepository;

    @Transactional
    @RabbitListener(queues = RabbitMQConfig.ACCOUNTABILITY_REPORT_QUEUE)
    public void process(AccountabilityReportUploadedEvent event) {
        try {
            log.info("Processando relatório da prestação {}", event.accountabilityId());

            AccountabilityEntity accountability = accountabilityRepository
                    .findById(event.accountabilityId())
                    .orElseThrow(() -> new NotFoundException("Accountability not found"));

            byte[] fileBytes = storageService.download(event.filePath());
            List<ExcelReportRow> rows = excelProcessingService.processExcel(fileBytes);

            int created = 0;
            BigDecimal totalAmount = BigDecimal.ZERO;

            for (ExcelReportRow row : rows) {

                // Mapeia ou cria automaticamente a categoria pelo nome da conta financeira
                categoryRepository
                        .findByNameIgnoreCase(row.accountDescription())
                        .orElseGet(() -> {
                            log.info("Categoria '{}' não encontrada — criando automaticamente",
                                    row.accountDescription());
                            return categoryRepository.save(
                                    CategoryEntity.builder()
                                            .name(row.accountDescription())
                                            .description("Criada automaticamente via importação de relatório")
                                            .isActive(true)
                                            .build()
                            );
                        });

                BigDecimal amount = row.realizedValue() != null
                        ? row.realizedValue()
                        : row.netEmissionValue() != null
                        ? row.netEmissionValue()
                        : BigDecimal.ZERO;

                reportDetailsRepository.save(AccountabilityReportDetailsEntity.builder()
                        .accountability(accountability)
                        .excelStatus(row.status())
                        .supplierName(row.supplierName())
                        .documentNumber(row.documentNumber())
                        .emissionDate(row.emissionDate())
                        .realizationDate(row.realizationDate())
                        .netEmissionValue(row.netEmissionValue())
                        .build());

                totalAmount = totalAmount.add(amount);
                created++;
            }

            accountability.setTotalAmount(totalAmount);
            accountabilityRepository.save(accountability);

            log.info("Relatório processado: {} linhas importadas. Total: R$ {}", created, totalAmount);

        } catch (Exception ex) {
            log.error("Falha ao processar relatório {}: {}", event.filePath(), ex.getMessage(), ex);
            throw new AmqpRejectAndDontRequeueException(ex);
        }
    }
}

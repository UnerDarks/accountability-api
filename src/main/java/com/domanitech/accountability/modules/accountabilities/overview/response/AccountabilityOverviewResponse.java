package com.domanitech.accountability.modules.accountabilities.overview.response;

public record AccountabilityOverviewResponse(
        long totalDocuments,
        long docsUploaded,
        long docsProcessing,
        long docsOcrCompleted,
        long docsValidated,
        long docsFailed,
        long totalSizeBytes,
        long totalNotasFiscais,
        long notasFiscaisValidadas,
        long totalComprovantes,
        long totalFolders,
        long totalReportLines
) {}

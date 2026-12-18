package com.smartdocs.invoice.dto;

import com.smartdocs.invoice.model.InvoiceEntity;
import java.math.BigDecimal;
import java.util.List;

public record DashboardSummaryResponse(
        List<InvoiceEntity> invoices,
        long totalCount,
        long needsReviewCount,
        long verifiedCount,
        long possibleDuplicateCount,
        long recordedAsPaidCount,
        BigDecimal totalAmount,
        boolean hasDemoRecords
) {}

package com.smartdocs.invoice.dto;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

public record ExtractedInvoiceData(
        String vendorName,
        String invoiceNumber,
        String invoiceDate,
        String dueDate,
        String currency,
        List<ExtractedLineItem> lineItems,
        BigDecimal grossAmount,
        BigDecimal discount,
        BigDecimal subtotal,
        BigDecimal tax,
        BigDecimal total,
        String paymentReference,
        Map<String, String> evidenceSnippets
) {
    public record ExtractedLineItem(
            String description,
            BigDecimal quantity,
            BigDecimal unitPrice,
            BigDecimal lineTotal
    ) {}
}

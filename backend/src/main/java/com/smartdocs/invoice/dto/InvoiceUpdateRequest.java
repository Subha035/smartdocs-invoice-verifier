package com.smartdocs.invoice.dto;

import com.smartdocs.invoice.model.InvoiceStatus;
import java.math.BigDecimal;
import java.util.List;

public record InvoiceUpdateRequest(
        String vendorName,
        String invoiceNumber,
        String invoiceDate,
        String dueDate,
        String currency,
        List<LineItemRequest> lineItems,
        BigDecimal grossAmount,
        BigDecimal discount,
        BigDecimal subtotal,
        BigDecimal tax,
        BigDecimal total,
        String paymentReference,
        InvoiceStatus requestedStatus
) {
    public record LineItemRequest(
            String description,
            BigDecimal quantity,
            BigDecimal unitPrice,
            BigDecimal lineTotal
    ) {}
}

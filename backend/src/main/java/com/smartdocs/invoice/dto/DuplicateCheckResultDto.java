package com.smartdocs.invoice.dto;

import java.util.List;

public record DuplicateCheckResultDto(
        boolean exactDuplicate,
        boolean nearDuplicateWarning,
        List<DuplicateMatchDto> matches
) {
    public record DuplicateMatchDto(
            Long matchedInvoiceId,
            String matchType,
            String vendorName,
            String invoiceNumber,
            String invoiceDate,
            String status,
            String explanation
    ) {}
}

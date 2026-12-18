package com.smartdocs.invoice.dto;

import java.math.BigDecimal;
import java.util.List;

public record ValidationResultDto(
        boolean valid,
        String currency,
        BigDecimal toleranceUsed,
        List<DiscrepancyDto> discrepancies
) {
    public record DiscrepancyDto(
            String code,
            String field,
            BigDecimal expected,
            BigDecimal observed,
            String explanation
    ) {}
}

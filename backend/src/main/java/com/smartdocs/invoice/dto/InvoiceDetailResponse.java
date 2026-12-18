package com.smartdocs.invoice.dto;

import com.smartdocs.invoice.model.AuditLogEntity;
import com.smartdocs.invoice.model.InvoiceEntity;
import java.util.List;

public record InvoiceDetailResponse(
        InvoiceEntity invoice,
        ValidationResultDto validation,
        DuplicateCheckResultDto duplicates,
        List<AuditLogEntity> auditHistory
) {}

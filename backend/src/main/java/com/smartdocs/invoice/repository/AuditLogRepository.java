package com.smartdocs.invoice.repository;

import com.smartdocs.invoice.model.AuditLogEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface AuditLogRepository extends JpaRepository<AuditLogEntity, Long> {
    List<AuditLogEntity> findByInvoiceIdOrderByTimestampDesc(Long invoiceId);
}

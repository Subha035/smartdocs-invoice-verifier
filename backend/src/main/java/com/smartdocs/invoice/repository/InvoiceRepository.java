package com.smartdocs.invoice.repository;

import com.smartdocs.invoice.model.InvoiceEntity;
import com.smartdocs.invoice.model.InvoiceStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import java.math.BigDecimal;
import java.util.List;

public interface InvoiceRepository extends JpaRepository<InvoiceEntity, Long> {
    List<InvoiceEntity> findAllByOrderByCreatedAtDesc();
    List<InvoiceEntity> findByStatusOrderByCreatedAtDesc(InvoiceStatus status);
    List<InvoiceEntity> findByNormalizedVendorNameAndNormalizedInvoiceNumber(String normalizedVendorName, String normalizedInvoiceNumber);
    List<InvoiceEntity> findByTotalAndInvoiceDate(BigDecimal total, String invoiceDate);
}

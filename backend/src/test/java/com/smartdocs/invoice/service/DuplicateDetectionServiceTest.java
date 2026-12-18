package com.smartdocs.invoice.service;

import com.smartdocs.invoice.dto.DuplicateCheckResultDto;
import com.smartdocs.invoice.model.InvoiceEntity;
import com.smartdocs.invoice.model.InvoiceStatus;
import com.smartdocs.invoice.repository.InvoiceRepository;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;

import java.math.BigDecimal;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.when;

class DuplicateDetectionServiceTest {

    @Test
    void detectsExactDuplicateWithNormalizedVendorAndInvoiceNumber() {
        InvoiceRepository repo = Mockito.mock(InvoiceRepository.class);
        DuplicateDetectionService service = new DuplicateDetectionService(repo);

        InvoiceEntity existing = new InvoiceEntity();
        existing.setId(10L);
        existing.setVendorName("Acme Supplies Pty Ltd");
        existing.setInvoiceNumber("INV-2026-001");
        existing.setStatus(InvoiceStatus.VERIFIED);

        when(repo.findByNormalizedVendorNameAndNormalizedInvoiceNumber("acmesupplies", "INV2026001"))
                .thenReturn(List.of(existing));
        when(repo.findByTotalAndInvoiceDate(Mockito.any(), Mockito.any())).thenReturn(List.of());

        InvoiceEntity candidate = new InvoiceEntity();
        candidate.setVendorName("Acme Supplies Ltd.");
        candidate.setInvoiceNumber("inv 2026/001");

        DuplicateCheckResultDto result = service.checkDuplicates(candidate);
        assertTrue(result.exactDuplicate());
        assertFalse(result.nearDuplicateWarning());
        assertEquals("EXACT_DUPLICATE", result.matches().get(0).matchType());
    }

    @Test
    void flagsNearDuplicateForSameTotalAndDateButDifferentInvoiceNumber() {
        InvoiceRepository repo = Mockito.mock(InvoiceRepository.class);
        DuplicateDetectionService service = new DuplicateDetectionService(repo);

        InvoiceEntity existing = new InvoiceEntity();
        existing.setId(11L);
        existing.setVendorName("Beta Corp");
        existing.setInvoiceNumber("B-100");
        existing.setInvoiceDate("2026-11-01");
        existing.setTotal(new BigDecimal("250.00"));
        existing.setStatus(InvoiceStatus.NEEDS_REVIEW);

        when(repo.findByNormalizedVendorNameAndNormalizedInvoiceNumber(Mockito.anyString(), Mockito.anyString()))
                .thenReturn(List.of());
        when(repo.findByTotalAndInvoiceDate(new BigDecimal("250.00"), "2026-11-01"))
                .thenReturn(List.of(existing));

        InvoiceEntity candidate = new InvoiceEntity();
        candidate.setVendorName("Beta Corp");
        candidate.setInvoiceNumber("B-101");
        candidate.setInvoiceDate("2026-11-01");
        candidate.setTotal(new BigDecimal("250.00"));

        DuplicateCheckResultDto result = service.checkDuplicates(candidate);
        assertFalse(result.exactDuplicate());
        assertTrue(result.nearDuplicateWarning());
        assertEquals("NEAR_DUPLICATE_WARNING", result.matches().get(0).matchType());
    }
}

package com.smartdocs.invoice.config;

import com.smartdocs.invoice.dto.InvoiceUpdateRequest;
import com.smartdocs.invoice.model.InvoiceEntity;
import com.smartdocs.invoice.model.InvoiceStatus;
import com.smartdocs.invoice.repository.InvoiceRepository;
import com.smartdocs.invoice.service.InvoiceService;
import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.util.List;

// Demo seeding disabled; database starts empty.
public class SeedDataInitializer implements CommandLineRunner {

    private final InvoiceRepository invoiceRepository;
    private final InvoiceService invoiceService;

    public SeedDataInitializer(InvoiceRepository invoiceRepository, InvoiceService invoiceService) {
        this.invoiceRepository = invoiceRepository;
        this.invoiceService = invoiceService;
    }

    @Override
    public void run(String... args) {
        if (invoiceRepository.count() > 0) {
            return;
        }

        // Seed 1: Clean synthetic demo invoice (verified)
        var clean = invoiceService.createManual(new InvoiceUpdateRequest(
                "Metro Civic Supplies Pty Ltd",
                "INV-2026-1001",
                "2026-11-10",
                "2026-12-10",
                "USD",
                List.of(
                        new InvoiceUpdateRequest.LineItemRequest("Streetlight LED Bulbs (Box of 10)", new BigDecimal("5"), new BigDecimal("120.00"), new BigDecimal("600.00")),
                        new InvoiceUpdateRequest.LineItemRequest("Safety Cones - Reflective", new BigDecimal("20"), new BigDecimal("15.00"), new BigDecimal("300.00"))
                ),
                null,
                null,
                new BigDecimal("900.00"),
                new BigDecimal("90.00"),
                new BigDecimal("990.00"),
                "BSB 000-111 / ACC 99887766",
                InvoiceStatus.VERIFIED
        ));
        InvoiceEntity e1 = clean.invoice();
        e1.setDemoRecord(true);
        e1.setStatus(InvoiceStatus.VERIFIED);
        e1.setExtractionMessage("Seeded synthetic demo record.");
        invoiceRepository.save(e1);

        // Seed 2: Synthetic demo invoice with arithmetic discrepancy
        var discrepant = invoiceService.createManual(new InvoiceUpdateRequest(
                "GreenPark Landscaping Services",
                "GP-4421",
                "2026-11-15",
                "2026-12-15",
                "USD",
                List.of(
                        new InvoiceUpdateRequest.LineItemRequest("Park Mowing & Trim - Zone A", new BigDecimal("12"), new BigDecimal("85.00"), new BigDecimal("1020.00"))
                ),
                null,
                null,
                new BigDecimal("1020.00"),
                new BigDecimal("102.00"),
                new BigDecimal("1150.00"), // Intentional discrepancy: 1020 + 102 = 1122
                "REF-GP-4421",
                InvoiceStatus.NEEDS_REVIEW
        ));
        InvoiceEntity e2 = discrepant.invoice();
        e2.setDemoRecord(true);
        e2.setExtractionMessage("Seeded synthetic demo record with intentional arithmetic discrepancy.");
        invoiceRepository.save(e2);
    }
}

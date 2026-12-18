package com.smartdocs.invoice.service;

import com.smartdocs.invoice.dto.DuplicateCheckResultDto;
import com.smartdocs.invoice.dto.DuplicateCheckResultDto.DuplicateMatchDto;
import com.smartdocs.invoice.model.InvoiceEntity;
import com.smartdocs.invoice.repository.InvoiceRepository;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.regex.Pattern;

@Service
public class DuplicateDetectionService {

    private static final Pattern LEGAL_SUFFIXES = Pattern.compile(
            "\\b(pty|ltd|limited|inc|incorporated|llc|llp|corp|corporation|co|company|gmbh|plc)\\b",
            Pattern.CASE_INSENSITIVE
    );

    private final InvoiceRepository invoiceRepository;

    public DuplicateDetectionService(InvoiceRepository invoiceRepository) {
        this.invoiceRepository = invoiceRepository;
    }

    public String normalizeVendor(String vendorName) {
        if (vendorName == null || vendorName.isBlank()) {
            return "";
        }
        String cleaned = LEGAL_SUFFIXES.matcher(vendorName.toLowerCase()).replaceAll(" ");
        cleaned = cleaned.replaceAll("[^a-z0-9]", "");
        return cleaned.trim();
    }

    public String normalizeInvoiceNumber(String invoiceNumber) {
        if (invoiceNumber == null || invoiceNumber.isBlank()) {
            return "";
        }
        return invoiceNumber.toUpperCase().replaceAll("[\\s\\-_/#]", "").trim();
    }

    public DuplicateCheckResultDto checkDuplicates(InvoiceEntity candidate) {
        List<DuplicateMatchDto> matches = new ArrayList<>();
        Set<Long> seenIds = new HashSet<>();
        boolean exactDuplicate = false;
        boolean nearDuplicateWarning = false;

        String normVendor = normalizeVendor(candidate.getVendorName());
        String normInvNum = normalizeInvoiceNumber(candidate.getInvoiceNumber());

        if (!normVendor.isEmpty() && !normInvNum.isEmpty()) {
            List<InvoiceEntity> exactMatches = invoiceRepository
                    .findByNormalizedVendorNameAndNormalizedInvoiceNumber(normVendor, normInvNum);
            for (InvoiceEntity existing : exactMatches) {
                if (candidate.getId() != null && candidate.getId().equals(existing.getId())) {
                    continue;
                }
                exactDuplicate = true;
                seenIds.add(existing.getId());
                matches.add(new DuplicateMatchDto(
                        existing.getId(),
                        "EXACT_DUPLICATE",
                        existing.getVendorName(),
                        existing.getInvoiceNumber(),
                        existing.getInvoiceDate(),
                        existing.getStatus().name(),
                        String.format("Exact match on normalized vendor '%s' and invoice number '%s' (Record #%d, status: %s).",
                                existing.getVendorName(), existing.getInvoiceNumber(), existing.getId(), existing.getStatus())
                ));
            }
        }

        if (candidate.getTotal() != null && candidate.getInvoiceDate() != null && !candidate.getInvoiceDate().isBlank()) {
            List<InvoiceEntity> nearMatches = invoiceRepository
                    .findByTotalAndInvoiceDate(candidate.getTotal(), candidate.getInvoiceDate());
            for (InvoiceEntity existing : nearMatches) {
                if ((candidate.getId() != null && candidate.getId().equals(existing.getId()))
                        || seenIds.contains(existing.getId())) {
                    continue;
                }
                nearDuplicateWarning = true;
                matches.add(new DuplicateMatchDto(
                        existing.getId(),
                        "NEAR_DUPLICATE_WARNING",
                        existing.getVendorName(),
                        existing.getInvoiceNumber(),
                        existing.getInvoiceDate(),
                        existing.getStatus().name(),
                        String.format("Possible near-duplicate: same total (%s) and invoice date (%s) as Record #%d (%s, Invoice #%s). Different invoice number — verify manually.",
                                candidate.getTotal().toPlainString(),
                                candidate.getInvoiceDate(),
                                existing.getId(),
                                existing.getVendorName(),
                                existing.getInvoiceNumber() != null ? existing.getInvoiceNumber() : "N/A")
                ));
            }
        }

        return new DuplicateCheckResultDto(exactDuplicate, nearDuplicateWarning, matches);
    }
}

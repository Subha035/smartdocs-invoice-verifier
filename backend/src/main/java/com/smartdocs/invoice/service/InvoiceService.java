package com.smartdocs.invoice.service;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.smartdocs.invoice.dto.*;
import com.smartdocs.invoice.model.*;
import com.smartdocs.invoice.repository.AuditLogRepository;
import com.smartdocs.invoice.repository.InvoiceRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.math.BigDecimal;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.*;

@Service
public class InvoiceService {

    private final InvoiceRepository invoiceRepository;
    private final AuditLogRepository auditLogRepository;
    private final FileValidationService fileValidationService;
    private final DocumentProcessingService documentProcessingService;
    private final GeminiExtractionService geminiExtractionService;
    private final ArithmeticValidationService arithmeticValidationService;
    private final DuplicateDetectionService duplicateDetectionService;
    private final ObjectMapper objectMapper;
    private final Path uploadDir;

    public InvoiceService(
            InvoiceRepository invoiceRepository,
            AuditLogRepository auditLogRepository,
            FileValidationService fileValidationService,
            DocumentProcessingService documentProcessingService,
            GeminiExtractionService geminiExtractionService,
            ArithmeticValidationService arithmeticValidationService,
            DuplicateDetectionService duplicateDetectionService,
            ObjectMapper objectMapper,
            @Value("${smartdocs.upload.dir:./uploads}") String uploadDir) throws IOException {
        this.invoiceRepository = invoiceRepository;
        this.auditLogRepository = auditLogRepository;
        this.fileValidationService = fileValidationService;
        this.documentProcessingService = documentProcessingService;
        this.geminiExtractionService = geminiExtractionService;
        this.arithmeticValidationService = arithmeticValidationService;
        this.duplicateDetectionService = duplicateDetectionService;
        this.objectMapper = objectMapper;
        this.uploadDir = Paths.get(uploadDir).toAbsolutePath().normalize();
        Files.createDirectories(this.uploadDir);
    }

    @Transactional
    public InvoiceDetailResponse uploadAndProcess(MultipartFile file) throws IOException {
        String mimeType = fileValidationService.validateAndDetectMimeType(file);
        byte[] bytes = file.getBytes();

        String safeOriginal = file.getOriginalFilename() != null
                ? file.getOriginalFilename().replaceAll("[^a-zA-Z0-9._-]", "_")
                : "invoice";
        String storedName = UUID.randomUUID() + "_" + safeOriginal;
        Path targetPath = uploadDir.resolve(storedName);
        Files.write(targetPath, bytes);

        DocumentProcessingService.ProcessedDocument processed = documentProcessingService.process(bytes, mimeType);
        GeminiExtractionService.ExtractionOutcome outcome = geminiExtractionService.extract(processed);

        InvoiceEntity entity = new InvoiceEntity();
        entity.setSourceFileName(file.getOriginalFilename());
        entity.setSourceMimeType(mimeType);
        entity.setStoredFilePath(targetPath.toString());
        entity.setExtractionStatus(outcome.status());
        entity.setExtractionMessage(outcome.message());
        entity.setRawExtractionJson(outcome.rawJson());

        if (outcome.data() != null) {
            applyExtractedData(entity, outcome.data());
        }

        ValidationResultDto validation = arithmeticValidationService.validate(entity);
        DuplicateCheckResultDto duplicates = duplicateDetectionService.checkDuplicates(entity);
        Map<String, String> fieldStatuses = computeFieldStatuses(entity, validation);

        entity.setValidationSummaryJson(toJson(validation));
        entity.setDuplicateWarningJson(toJson(duplicates));
        entity.setFieldStatusJson(toJson(fieldStatuses));

        if (duplicates.exactDuplicate()) {
            entity.setStatus(InvoiceStatus.POSSIBLE_DUPLICATE);
        } else if (validation.valid() && !duplicates.nearDuplicateWarning()
                && isPresent(entity.getVendorName()) && isPresent(entity.getInvoiceNumber()) && entity.getTotal() != null) {
            entity.setStatus(InvoiceStatus.VERIFIED);
        } else {
            entity.setStatus(InvoiceStatus.NEEDS_REVIEW);
        }

        InvoiceEntity saved = invoiceRepository.save(entity);
        auditLogRepository.save(new AuditLogEntity(saved.getId(), "UPLOADED",
                "Uploaded '" + saved.getSourceFileName() + "' (" + outcome.status() + ")."));

        return new InvoiceDetailResponse(saved, validation, duplicates,
                auditLogRepository.findByInvoiceIdOrderByTimestampDesc(saved.getId()));
    }

    @Transactional
    public InvoiceDetailResponse createManual(InvoiceUpdateRequest req) {
        InvoiceEntity entity = new InvoiceEntity();
        entity.setExtractionStatus(ExtractionStatus.AI_UNAVAILABLE_MANUAL);
        entity.setExtractionMessage("Manually entered by clerk.");
        applyUpdateRequest(entity, req);

        ValidationResultDto validation = arithmeticValidationService.validate(entity);
        DuplicateCheckResultDto duplicates = duplicateDetectionService.checkDuplicates(entity);
        Map<String, String> fieldStatuses = computeFieldStatuses(entity, validation);

        entity.setValidationSummaryJson(toJson(validation));
        entity.setDuplicateWarningJson(toJson(duplicates));
        entity.setFieldStatusJson(toJson(fieldStatuses));
        entity.setStatus(duplicates.exactDuplicate() ? InvoiceStatus.POSSIBLE_DUPLICATE : InvoiceStatus.NEEDS_REVIEW);

        InvoiceEntity saved = invoiceRepository.save(entity);
        auditLogRepository.save(new AuditLogEntity(saved.getId(), "MANUAL_CREATED", "Created manually by clerk."));

        return new InvoiceDetailResponse(saved, validation, duplicates,
                auditLogRepository.findByInvoiceIdOrderByTimestampDesc(saved.getId()));
    }

    @Transactional
    public InvoiceDetailResponse updateInvoice(Long id, InvoiceUpdateRequest req) {
        InvoiceEntity entity = invoiceRepository.findById(id)
                .orElseThrow(() -> new NoSuchElementException("Invoice not found: " + id));

        applyUpdateRequest(entity, req);

        ValidationResultDto validation = arithmeticValidationService.validate(entity);
        DuplicateCheckResultDto duplicates = duplicateDetectionService.checkDuplicates(entity);
        Map<String, String> fieldStatuses = computeFieldStatuses(entity, validation);

        entity.setValidationSummaryJson(toJson(validation));
        entity.setDuplicateWarningJson(toJson(duplicates));
        entity.setFieldStatusJson(toJson(fieldStatuses));

        if (entity.getStatus() != InvoiceStatus.RECORDED_AS_PAID) {
            if (duplicates.exactDuplicate()) {
                entity.setStatus(InvoiceStatus.POSSIBLE_DUPLICATE);
            } else if (req.requestedStatus() != null && req.requestedStatus() != InvoiceStatus.RECORDED_AS_PAID) {
                entity.setStatus(req.requestedStatus());
            } else if (validation.valid() && !duplicates.nearDuplicateWarning()
                    && isPresent(entity.getVendorName()) && isPresent(entity.getInvoiceNumber()) && entity.getTotal() != null) {
                entity.setStatus(InvoiceStatus.VERIFIED);
            } else {
                entity.setStatus(InvoiceStatus.NEEDS_REVIEW);
            }
        }

        InvoiceEntity saved = invoiceRepository.save(entity);
        auditLogRepository.save(new AuditLogEntity(saved.getId(), "REVIEWED_AND_SAVED",
                "Clerk saved reviewed fields. Status: " + saved.getStatus() + ", Arithmetic valid: " + validation.valid()));

        return new InvoiceDetailResponse(saved, validation, duplicates,
                auditLogRepository.findByInvoiceIdOrderByTimestampDesc(saved.getId()));
    }

    @Transactional
    public InvoiceDetailResponse markAsPaidDemo(Long id) {
        InvoiceEntity entity = invoiceRepository.findById(id)
                .orElseThrow(() -> new NoSuchElementException("Invoice not found: " + id));
        entity.setStatus(InvoiceStatus.RECORDED_AS_PAID);
        InvoiceEntity saved = invoiceRepository.save(entity);
        auditLogRepository.save(new AuditLogEntity(saved.getId(), "RECORDED_AS_PAID_DEMO",
                "Marked as RECORDED_AS_PAID (local demo record only; no actual payment initiated)."));

        return getDetail(saved.getId());
    }

    public DashboardSummaryResponse getDashboard(String search, InvoiceStatus statusFilter) {
        List<InvoiceEntity> all = invoiceRepository.findAllByOrderByCreatedAtDesc();
        List<InvoiceEntity> filtered = all.stream()
                .filter(inv -> statusFilter == null || inv.getStatus() == statusFilter)
                .filter(inv -> {
                    if (search == null || search.isBlank()) return true;
                    String q = search.toLowerCase();
                    return (inv.getVendorName() != null && inv.getVendorName().toLowerCase().contains(q))
                            || (inv.getInvoiceNumber() != null && inv.getInvoiceNumber().toLowerCase().contains(q))
                            || (inv.getSourceFileName() != null && inv.getSourceFileName().toLowerCase().contains(q));
                })
                .toList();

        long needsReview = all.stream().filter(i -> i.getStatus() == InvoiceStatus.NEEDS_REVIEW).count();
        long verified = all.stream().filter(i -> i.getStatus() == InvoiceStatus.VERIFIED).count();
        long possibleDup = all.stream().filter(i -> i.getStatus() == InvoiceStatus.POSSIBLE_DUPLICATE).count();
        long paid = all.stream().filter(i -> i.getStatus() == InvoiceStatus.RECORDED_AS_PAID).count();
        BigDecimal totalAmount = all.stream()
                .map(InvoiceEntity::getTotal)
                .filter(Objects::nonNull)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        boolean hasDemo = all.stream().anyMatch(InvoiceEntity::isDemoRecord);

        return new DashboardSummaryResponse(filtered, all.size(), needsReview, verified, possibleDup, paid, totalAmount, hasDemo);
    }

    public InvoiceDetailResponse getDetail(Long id) {
        InvoiceEntity entity = invoiceRepository.findById(id)
                .orElseThrow(() -> new NoSuchElementException("Invoice not found: " + id));
        ValidationResultDto validation = arithmeticValidationService.validate(entity);
        DuplicateCheckResultDto duplicates = duplicateDetectionService.checkDuplicates(entity);
        List<AuditLogEntity> history = auditLogRepository.findByInvoiceIdOrderByTimestampDesc(id);
        return new InvoiceDetailResponse(entity, validation, duplicates, history);
    }

    public Path getStoredFilePath(Long id) {
        InvoiceEntity entity = invoiceRepository.findById(id)
                .orElseThrow(() -> new NoSuchElementException("Invoice not found: " + id));
        if (entity.getStoredFilePath() == null) {
            throw new NoSuchElementException("No source file attached to this invoice.");
        }
        return Paths.get(entity.getStoredFilePath());
    }

    private void applyExtractedData(InvoiceEntity entity, ExtractedInvoiceData data) {
        entity.setVendorName(data.vendorName());
        entity.setNormalizedVendorName(duplicateDetectionService.normalizeVendor(data.vendorName()));
        entity.setInvoiceNumber(data.invoiceNumber());
        entity.setNormalizedInvoiceNumber(duplicateDetectionService.normalizeInvoiceNumber(data.invoiceNumber()));
        entity.setInvoiceDate(data.invoiceDate());
        entity.setDueDate(data.dueDate());
        entity.setCurrency(data.currency());
        entity.setGrossAmount(data.grossAmount());
        entity.setDiscount(data.discount());
        BigDecimal subtotal = data.subtotal();
        if (subtotal == null && data.total() != null && data.tax() != null) {
            subtotal = data.total().subtract(data.tax());
        }
        entity.setSubtotal(subtotal);
        entity.setTax(data.tax());
        entity.setTotal(data.total());
        entity.setPaymentReference(data.paymentReference());
        entity.setEvidenceSnippetsJson(toJson(data.evidenceSnippets()));

        List<LineItemEntity> items = new ArrayList<>();
        if (data.lineItems() != null) {
            for (int i = 0; i < data.lineItems().size(); i++) {
                ExtractedInvoiceData.ExtractedLineItem li = data.lineItems().get(i);
                LineItemEntity item = new LineItemEntity();
                item.setDescription(li.description());
                item.setQuantity(li.quantity());
                item.setUnitPrice(li.unitPrice());
                item.setLineTotal(li.lineTotal());
                item.setLineOrder(i);
                items.add(item);
            }
        }
        entity.setLineItems(items);
    }

    private void applyUpdateRequest(InvoiceEntity entity, InvoiceUpdateRequest req) {
        entity.setVendorName(req.vendorName());
        entity.setNormalizedVendorName(duplicateDetectionService.normalizeVendor(req.vendorName()));
        entity.setInvoiceNumber(req.invoiceNumber());
        entity.setNormalizedInvoiceNumber(duplicateDetectionService.normalizeInvoiceNumber(req.invoiceNumber()));
        entity.setInvoiceDate(req.invoiceDate());
        entity.setDueDate(req.dueDate());
        entity.setCurrency(req.currency());
        entity.setGrossAmount(req.grossAmount());
        entity.setDiscount(req.discount());
        entity.setSubtotal(req.subtotal());
        entity.setTax(req.tax());
        entity.setTotal(req.total());
        entity.setPaymentReference(req.paymentReference());

        List<LineItemEntity> items = new ArrayList<>();
        if (req.lineItems() != null) {
            for (int i = 0; i < req.lineItems().size(); i++) {
                InvoiceUpdateRequest.LineItemRequest li = req.lineItems().get(i);
                LineItemEntity item = new LineItemEntity();
                item.setDescription(li.description());
                item.setQuantity(li.quantity());
                item.setUnitPrice(li.unitPrice());
                item.setLineTotal(li.lineTotal());
                item.setLineOrder(i);
                items.add(item);
            }
        }
        entity.setLineItems(items);
    }

    Map<String, String> computeFieldStatuses(InvoiceEntity entity, ValidationResultDto validation) {
        Map<String, String> map = new LinkedHashMap<>();
        map.put("vendorName", isPresent(entity.getVendorName()) ? "Present" : "Missing");
        map.put("invoiceNumber", isPresent(entity.getInvoiceNumber()) ? "Present" : "Missing");
        map.put("invoiceDate", isPresent(entity.getInvoiceDate()) ? "Present" : "Missing");
        map.put("dueDate", isPresent(entity.getDueDate()) ? "Present" : "Missing");
        map.put("currency", isPresent(entity.getCurrency()) ? "Present" : "Missing");
        map.put("subtotal", entity.getSubtotal() != null ? "Present" : "Missing");
        map.put("tax", entity.getTax() != null ? "Present" : "Missing");
        map.put("total", entity.getTotal() != null ? "Present" : "Missing");
        map.put("paymentReference", isPresent(entity.getPaymentReference()) ? "Present" : "Missing");

        for (ValidationResultDto.DiscrepancyDto d : validation.discrepancies()) {
            if ("subtotal".equals(d.field())) map.put("subtotal", "Needs checking");
            if ("total".equals(d.field())) map.put("total", "Needs checking");
        }
        return map;
    }

    private boolean isPresent(String s) {
        return s != null && !s.isBlank();
    }

    private String toJson(Object obj) {
        if (obj == null) return null;
        try {
            return objectMapper.writeValueAsString(obj);
        } catch (JsonProcessingException e) {
            return null;
        }
    }
}

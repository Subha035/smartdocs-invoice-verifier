package com.smartdocs.invoice.controller;

import com.smartdocs.invoice.dto.DashboardSummaryResponse;
import com.smartdocs.invoice.dto.InvoiceDetailResponse;
import com.smartdocs.invoice.dto.InvoiceUpdateRequest;
import com.smartdocs.invoice.model.InvoiceStatus;
import com.smartdocs.invoice.service.InvoiceService;
import org.springframework.core.io.Resource;
import org.springframework.core.io.UrlResource;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.nio.file.Path;

@RestController
@RequestMapping("/api/invoices")
public class InvoiceController {

    private final InvoiceService invoiceService;

    public InvoiceController(InvoiceService invoiceService) {
        this.invoiceService = invoiceService;
    }

    @PostMapping(value = "/upload", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<InvoiceDetailResponse> upload(@RequestParam("file") MultipartFile file) throws IOException {
        return ResponseEntity.ok(invoiceService.uploadAndProcess(file));
    }

    @PostMapping("/manual")
    public ResponseEntity<InvoiceDetailResponse> createManual(@RequestBody InvoiceUpdateRequest request) {
        return ResponseEntity.ok(invoiceService.createManual(request));
    }

    @GetMapping
    public ResponseEntity<DashboardSummaryResponse> list(
            @RequestParam(required = false) String search,
            @RequestParam(required = false) InvoiceStatus status) {
        return ResponseEntity.ok(invoiceService.getDashboard(search, status));
    }

    @GetMapping("/{id}")
    public ResponseEntity<InvoiceDetailResponse> detail(@PathVariable Long id) {
        return ResponseEntity.ok(invoiceService.getDetail(id));
    }

    @PutMapping("/{id}")
    public ResponseEntity<InvoiceDetailResponse> update(@PathVariable Long id, @RequestBody InvoiceUpdateRequest request) {
        return ResponseEntity.ok(invoiceService.updateInvoice(id, request));
    }

    @PostMapping("/{id}/mark-paid")
    public ResponseEntity<InvoiceDetailResponse> markPaidDemo(@PathVariable Long id) {
        return ResponseEntity.ok(invoiceService.markAsPaidDemo(id));
    }

    @GetMapping("/{id}/file")
    public ResponseEntity<Resource> getFile(@PathVariable Long id) throws IOException {
        InvoiceDetailResponse detail = invoiceService.getDetail(id);
        Path path = invoiceService.getStoredFilePath(id);
        Resource resource = new UrlResource(path.toUri());
        if (!resource.exists()) {
            return ResponseEntity.notFound().build();
        }
        String mime = detail.invoice().getSourceMimeType() != null
                ? detail.invoice().getSourceMimeType()
                : MediaType.APPLICATION_OCTET_STREAM_VALUE;
        return ResponseEntity.ok()
                .contentType(MediaType.parseMediaType(mime))
                .header(HttpHeaders.CONTENT_DISPOSITION, "inline; filename=\"" + detail.invoice().getSourceFileName() + "\"")
                .body(resource);
    }
}

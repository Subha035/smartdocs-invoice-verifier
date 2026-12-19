package com.smartdocs.invoice.model;

import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "invoices")
public class InvoiceEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private String vendorName;
    private String normalizedVendorName;
    private String invoiceNumber;
    private String normalizedInvoiceNumber;
    private String invoiceDate;
    private String dueDate;
    private String currency;

    @Column(precision = 19, scale = 4)
    private BigDecimal grossAmount;

    @Column(precision = 19, scale = 4)
    private BigDecimal discount;

    @Column(precision = 19, scale = 4)
    private BigDecimal subtotal;

    @Column(precision = 19, scale = 4)
    private BigDecimal tax;

    @Column(precision = 19, scale = 4)
    private BigDecimal total;

    private String paymentReference;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private InvoiceStatus status = InvoiceStatus.NEEDS_REVIEW;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private ExtractionStatus extractionStatus = ExtractionStatus.AI_EXTRACTED;

    private String sourceFileName;
    private String sourceMimeType;
    private String storedFilePath;
    private boolean demoRecord = false;

    @Lob
    @Column(columnDefinition = "CLOB")
    private String rawExtractionJson;

    @Lob
    @Column(columnDefinition = "CLOB")
    private String validationSummaryJson;

    @Lob
    @Column(columnDefinition = "CLOB")
    private String duplicateWarningJson;

    @Lob
    @Column(columnDefinition = "CLOB")
    private String fieldStatusJson;

    @Lob
    @Column(columnDefinition = "CLOB")
    private String evidenceSnippetsJson;

    private String extractionMessage;

    @OneToMany(mappedBy = "invoice", cascade = CascadeType.ALL, orphanRemoval = true, fetch = FetchType.EAGER)
    @OrderBy("lineOrder ASC")
    private List<LineItemEntity> lineItems = new ArrayList<>();

    private Instant createdAt;
    private Instant updatedAt;

    @PrePersist
    protected void onCreate() {
        Instant now = Instant.now();
        this.createdAt = now;
        this.updatedAt = now;
    }

    @PreUpdate
    protected void onUpdate() {
        this.updatedAt = Instant.now();
    }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public String getVendorName() { return vendorName; }
    public void setVendorName(String vendorName) { this.vendorName = vendorName; }
    public String getNormalizedVendorName() { return normalizedVendorName; }
    public void setNormalizedVendorName(String normalizedVendorName) { this.normalizedVendorName = normalizedVendorName; }
    public String getInvoiceNumber() { return invoiceNumber; }
    public void setInvoiceNumber(String invoiceNumber) { this.invoiceNumber = invoiceNumber; }
    public String getNormalizedInvoiceNumber() { return normalizedInvoiceNumber; }
    public void setNormalizedInvoiceNumber(String normalizedInvoiceNumber) { this.normalizedInvoiceNumber = normalizedInvoiceNumber; }
    public String getInvoiceDate() { return invoiceDate; }
    public void setInvoiceDate(String invoiceDate) { this.invoiceDate = invoiceDate; }
    public String getDueDate() { return dueDate; }
    public void setDueDate(String dueDate) { this.dueDate = dueDate; }
    public String getCurrency() { return currency; }
    public void setCurrency(String currency) { this.currency = currency; }
    public BigDecimal getGrossAmount() { return grossAmount; }
    public void setGrossAmount(BigDecimal grossAmount) { this.grossAmount = grossAmount; }
    public BigDecimal getDiscount() { return discount; }
    public void setDiscount(BigDecimal discount) { this.discount = discount; }
    public BigDecimal getSubtotal() { return subtotal; }
    public void setSubtotal(BigDecimal subtotal) { this.subtotal = subtotal; }
    public BigDecimal getTax() { return tax; }
    public void setTax(BigDecimal tax) { this.tax = tax; }
    public BigDecimal getTotal() { return total; }
    public void setTotal(BigDecimal total) { this.total = total; }
    public String getPaymentReference() { return paymentReference; }
    public void setPaymentReference(String paymentReference) { this.paymentReference = paymentReference; }
    public InvoiceStatus getStatus() { return status; }
    public void setStatus(InvoiceStatus status) { this.status = status; }
    public ExtractionStatus getExtractionStatus() { return extractionStatus; }
    public void setExtractionStatus(ExtractionStatus extractionStatus) { this.extractionStatus = extractionStatus; }
    public String getSourceFileName() { return sourceFileName; }
    public void setSourceFileName(String sourceFileName) { this.sourceFileName = sourceFileName; }
    public String getSourceMimeType() { return sourceMimeType; }
    public void setSourceMimeType(String sourceMimeType) { this.sourceMimeType = sourceMimeType; }
    public String getStoredFilePath() { return storedFilePath; }
    public void setStoredFilePath(String storedFilePath) { this.storedFilePath = storedFilePath; }
    public boolean isDemoRecord() { return demoRecord; }
    public void setDemoRecord(boolean demoRecord) { this.demoRecord = demoRecord; }
    public String getRawExtractionJson() { return rawExtractionJson; }
    public void setRawExtractionJson(String rawExtractionJson) { this.rawExtractionJson = rawExtractionJson; }
    public String getValidationSummaryJson() { return validationSummaryJson; }
    public void setValidationSummaryJson(String validationSummaryJson) { this.validationSummaryJson = validationSummaryJson; }
    public String getDuplicateWarningJson() { return duplicateWarningJson; }
    public void setDuplicateWarningJson(String duplicateWarningJson) { this.duplicateWarningJson = duplicateWarningJson; }
    public String getFieldStatusJson() { return fieldStatusJson; }
    public void setFieldStatusJson(String fieldStatusJson) { this.fieldStatusJson = fieldStatusJson; }
    public String getEvidenceSnippetsJson() { return evidenceSnippetsJson; }
    public void setEvidenceSnippetsJson(String evidenceSnippetsJson) { this.evidenceSnippetsJson = evidenceSnippetsJson; }
    public String getExtractionMessage() { return extractionMessage; }
    public void setExtractionMessage(String extractionMessage) { this.extractionMessage = extractionMessage; }
    public List<LineItemEntity> getLineItems() { return lineItems; }
    public void setLineItems(List<LineItemEntity> lineItems) {
        this.lineItems.clear();
        if (lineItems != null) {
            for (LineItemEntity item : lineItems) {
                item.setInvoice(this);
                this.lineItems.add(item);
            }
        }
    }
    public Instant getCreatedAt() { return createdAt; }
    public Instant getUpdatedAt() { return updatedAt; }
}

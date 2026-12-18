package com.smartdocs.invoice.model;

import jakarta.persistence.*;
import java.time.Instant;

@Entity
@Table(name = "audit_logs")
public class AuditLogEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private Long invoiceId;
    private String action;
    private String details;
    private Instant timestamp;

    public AuditLogEntity() {}

    public AuditLogEntity(Long invoiceId, String action, String details) {
        this.invoiceId = invoiceId;
        this.action = action;
        this.details = details;
        this.timestamp = Instant.now();
    }

    public Long getId() { return id; }
    public Long getInvoiceId() { return invoiceId; }
    public String getAction() { return action; }
    public String getDetails() { return details; }
    public Instant getTimestamp() { return timestamp; }
}

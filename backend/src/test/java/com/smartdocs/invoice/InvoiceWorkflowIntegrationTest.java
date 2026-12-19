package com.smartdocs.invoice;

import com.smartdocs.invoice.dto.InvoiceDetailResponse;
import com.smartdocs.invoice.dto.InvoiceUpdateRequest;
import com.smartdocs.invoice.model.ExtractionStatus;
import com.smartdocs.invoice.model.InvoiceStatus;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.client.TestRestTemplate;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.http.*;
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.util.MultiValueMap;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
class InvoiceWorkflowIntegrationTest {

    @Autowired
    private TestRestTemplate restTemplate;

    @Test
    void healthEndpointReportsUp() {
        ResponseEntity<Map> res = restTemplate.getForEntity("/api/health", Map.class);
        assertEquals(HttpStatus.OK, res.getStatusCode());
        assertEquals("UP", res.getBody().get("status"));
    }

    @Test
    void fixtureB_imageUploadWithoutApiKeyReturnsOcrNeeded() {
        byte[] pngHeader = new byte[]{(byte) 0x89, 0x50, 0x4E, 0x47, 0x0D, 0x0A, 0x1A, 0x0A, 0x00};
        MultiValueMap<String, Object> body = new LinkedMultiValueMap<>();
        body.add("file", new ByteArrayResource(pngHeader) {
            @Override
            public String getFilename() {
                return "fixture-b-scanned.png";
            }
        });

        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.MULTIPART_FORM_DATA);
        ResponseEntity<InvoiceDetailResponse> res = restTemplate.postForEntity(
                "/api/invoices/upload", new HttpEntity<>(body, headers), InvoiceDetailResponse.class);

        assertEquals(HttpStatus.OK, res.getStatusCode());
        assertNotNull(res.getBody());
        assertEquals(ExtractionStatus.OCR_NEEDED, res.getBody().invoice().getExtractionStatus());
        assertTrue(res.getBody().invoice().getExtractionMessage().contains("OCR/AI is required"));
    }

    @Test
    void fixturesA_C_D_E_F_endToEndWorkflow() {
        // Fixture A: Clean invoice
        var reqA = new InvoiceUpdateRequest(
                "Northside Office Tech", "NOT-9001", "2026-11-20", "2026-12-20", "USD",
                List.of(new InvoiceUpdateRequest.LineItemRequest("Printer Toner", new BigDecimal("2"), new BigDecimal("75.00"), new BigDecimal("150.00"))),
                null,
                null,
                new BigDecimal("150.00"), new BigDecimal("15.00"), new BigDecimal("165.00"), "ACH-9001", InvoiceStatus.VERIFIED
        );
        var resA = restTemplate.postForEntity("/api/invoices/manual", reqA, InvoiceDetailResponse.class).getBody();
        assertNotNull(resA);
        assertTrue(resA.validation().valid());

        // Fixture C: Missing invoiceNumber and dueDate
        var reqC = new InvoiceUpdateRequest(
                "Harbor Cleaning Co", null, "2026-11-21", null, "USD",
                List.of(), null, null, new BigDecimal("200.00"), new BigDecimal("20.00"), new BigDecimal("220.00"), null, InvoiceStatus.NEEDS_REVIEW
        );
        var resC = restTemplate.postForEntity("/api/invoices/manual", reqC, InvoiceDetailResponse.class).getBody();
        assertNotNull(resC);
        assertTrue(resC.invoice().getFieldStatusJson().contains("\"invoiceNumber\":\"Missing\""));
        assertTrue(resC.invoice().getFieldStatusJson().contains("\"dueDate\":\"Missing\""));

        // Fixture D: Arithmetic discrepancy
        var reqD = new InvoiceUpdateRequest(
                "Valley Fleet Repair", "VFR-12", "2026-11-22", "2026-12-22", "USD",
                List.of(new InvoiceUpdateRequest.LineItemRequest("Brake Service", new BigDecimal("2"), new BigDecimal("100.00"), new BigDecimal("220.00"))),
                null,
                null,
                new BigDecimal("200.00"), new BigDecimal("20.00"), new BigDecimal("250.00"), null, InvoiceStatus.NEEDS_REVIEW
        );
        var resD = restTemplate.postForEntity("/api/invoices/manual", reqD, InvoiceDetailResponse.class).getBody();
        assertNotNull(resD);
        assertFalse(resD.validation().valid());
        assertEquals(3, resD.validation().discrepancies().size());

        // Fixture E: Exact duplicate of Fixture A (normalized vendor + invoice number)
        var reqE = new InvoiceUpdateRequest(
                "Northside Office Tech Ltd", "not 9001", "2026-11-20", "2026-12-20", "USD",
                List.of(), null, null, new BigDecimal("150.00"), new BigDecimal("15.00"), new BigDecimal("165.00"), null, InvoiceStatus.NEEDS_REVIEW
        );
        var resE = restTemplate.postForEntity("/api/invoices/manual", reqE, InvoiceDetailResponse.class).getBody();
        assertNotNull(resE);
        assertTrue(resE.duplicates().exactDuplicate());
        assertEquals(InvoiceStatus.POSSIBLE_DUPLICATE, resE.invoice().getStatus());

        // Fixture F: Near-duplicate (same total & date as A, different invoice number)
        var reqF = new InvoiceUpdateRequest(
                "Northside Office Tech", "NOT-9002", "2026-11-20", "2026-12-20", "USD",
                List.of(), null, null, new BigDecimal("150.00"), new BigDecimal("15.00"), new BigDecimal("165.00"), null, InvoiceStatus.NEEDS_REVIEW
        );
        var resF = restTemplate.postForEntity("/api/invoices/manual", reqF, InvoiceDetailResponse.class).getBody();
        assertNotNull(resF);
        assertFalse(resF.duplicates().exactDuplicate());
        assertTrue(resF.duplicates().nearDuplicateWarning());

        // Demo-only mark-paid
        var paidRes = restTemplate.postForEntity("/api/invoices/" + resA.invoice().getId() + "/mark-paid", null, InvoiceDetailResponse.class).getBody();
        assertNotNull(paidRes);
        assertEquals(InvoiceStatus.RECORDED_AS_PAID, paidRes.invoice().getStatus());
    }
}

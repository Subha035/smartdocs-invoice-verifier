package com.smartdocs.invoice.service;

import com.smartdocs.invoice.dto.ValidationResultDto;
import com.smartdocs.invoice.model.InvoiceEntity;
import com.smartdocs.invoice.model.LineItemEntity;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class ArithmeticValidationServiceTest {

    private final ArithmeticValidationService service =
            new ArithmeticValidationService(new BigDecimal("0.01"), new BigDecimal("1"));

    @Test
    void validCleanInvoicePasses() {
        InvoiceEntity inv = new InvoiceEntity();
        inv.setCurrency("USD");
        LineItemEntity li = new LineItemEntity();
        li.setDescription("Item A");
        li.setQuantity(new BigDecimal("3"));
        li.setUnitPrice(new BigDecimal("25.50"));
        li.setLineTotal(new BigDecimal("76.50"));
        inv.setLineItems(List.of(li));
        inv.setSubtotal(new BigDecimal("76.50"));
        inv.setTax(new BigDecimal("7.65"));
        inv.setTotal(new BigDecimal("84.15"));

        ValidationResultDto res = service.validate(inv);
        assertTrue(res.valid());
        assertTrue(res.discrepancies().isEmpty());
    }

    @Test
    void detectsLineItemSubtotalAndTotalDiscrepancies() {
        InvoiceEntity inv = new InvoiceEntity();
        inv.setCurrency("USD");
        LineItemEntity li = new LineItemEntity();
        li.setDescription("Widgets");
        li.setQuantity(new BigDecimal("4"));
        li.setUnitPrice(new BigDecimal("10.00"));
        li.setLineTotal(new BigDecimal("45.00")); // wrong: should be 40.00
        inv.setLineItems(List.of(li));
        inv.setSubtotal(new BigDecimal("50.00")); // wrong: sum is 45.00
        inv.setTax(new BigDecimal("5.00"));
        inv.setTotal(new BigDecimal("60.00")); // wrong: 50 + 5 = 55.00

        ValidationResultDto res = service.validate(inv);
        assertFalse(res.valid());
        assertEquals(3, res.discrepancies().size());
        assertEquals("LINE_ITEM_MATH_MISMATCH", res.discrepancies().get(0).code());
        assertEquals("SUBTOTAL_MISMATCH", res.discrepancies().get(1).code());
        assertEquals("TOTAL_MISMATCH", res.discrepancies().get(2).code());
    }

    @Test
    void respectsZeroDecimalCurrencyToleranceForJPY() {
        InvoiceEntity inv = new InvoiceEntity();
        inv.setCurrency("JPY");
        inv.setSubtotal(new BigDecimal("1000"));
        inv.setTax(new BigDecimal("100"));
        inv.setTotal(new BigDecimal("1101")); // within 1 JPY tolerance

        ValidationResultDto res = service.validate(inv);
        assertTrue(res.valid());
        assertEquals(new BigDecimal("1"), res.toleranceUsed());
    }
}

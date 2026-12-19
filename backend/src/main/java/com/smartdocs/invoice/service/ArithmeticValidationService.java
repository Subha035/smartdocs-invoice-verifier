package com.smartdocs.invoice.service;

import com.smartdocs.invoice.dto.ValidationResultDto;
import com.smartdocs.invoice.dto.ValidationResultDto.DiscrepancyDto;
import com.smartdocs.invoice.model.InvoiceEntity;
import com.smartdocs.invoice.model.LineItemEntity;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;

@Service
public class ArithmeticValidationService {

    private static final Set<String> ZERO_DECIMAL_CURRENCIES = Set.of("JPY", "KRW", "VND", "CLP", "ISK");

    private final BigDecimal defaultTolerance;
    private final BigDecimal zeroDecimalTolerance;

    public ArithmeticValidationService(
            @Value("${smartdocs.validation.default-tolerance:0.01}") BigDecimal defaultTolerance,
            @Value("${smartdocs.validation.zero-decimal-tolerance:1}") BigDecimal zeroDecimalTolerance) {
        this.defaultTolerance = defaultTolerance;
        this.zeroDecimalTolerance = zeroDecimalTolerance;
    }

    public ValidationResultDto validate(InvoiceEntity invoice) {
        List<DiscrepancyDto> discrepancies = new ArrayList<>();
        String currency = invoice.getCurrency() != null ? invoice.getCurrency().trim().toUpperCase() : "USD";
        BigDecimal tolerance = ZERO_DECIMAL_CURRENCIES.contains(currency) ? zeroDecimalTolerance : defaultTolerance;

        BigDecimal sumOfLines = BigDecimal.ZERO;
        boolean hasLineItems = invoice.getLineItems() != null && !invoice.getLineItems().isEmpty();

        if (hasLineItems) {
            BigDecimal sumOfPreTaxLines = BigDecimal.ZERO;
            for (LineItemEntity item : invoice.getLineItems()) {
                if (item.getLineTotal() != null) {
                    sumOfLines = sumOfLines.add(item.getLineTotal());
                }
                if (item.getQuantity() != null && item.getUnitPrice() != null) {
                    sumOfPreTaxLines = sumOfPreTaxLines.add(
                            item.getQuantity().multiply(item.getUnitPrice())
                                    .setScale(ZERO_DECIMAL_CURRENCIES.contains(currency) ? 0 : 2, RoundingMode.HALF_UP)
                    );
                }
            }

            boolean taxInclusiveWithSubtotal = invoice.getSubtotal() != null && invoice.getTax() != null && invoice.getTotal() != null
                    && sumOfLines.subtract(invoice.getTotal()).abs().compareTo(tolerance) <= 0
                    && invoice.getSubtotal().add(invoice.getTax()).subtract(invoice.getTotal()).abs().compareTo(tolerance) <= 0;

            boolean taxInclusiveWithoutSubtotal = invoice.getSubtotal() == null && invoice.getTax() != null && invoice.getTotal() != null
                    && sumOfLines.subtract(invoice.getTotal()).abs().compareTo(tolerance) <= 0
                    && sumOfPreTaxLines.add(invoice.getTax()).subtract(invoice.getTotal()).abs().compareTo(tolerance) <= 0;

            boolean taxInclusiveLineItems = taxInclusiveWithSubtotal || taxInclusiveWithoutSubtotal;

            for (int i = 0; i < invoice.getLineItems().size(); i++) {
                LineItemEntity item = invoice.getLineItems().get(i);
                int lineNum = i + 1;

                if (item.getQuantity() != null && item.getUnitPrice() != null && item.getLineTotal() != null) {
                    BigDecimal expectedLineTotal = item.getQuantity().multiply(item.getUnitPrice())
                            .setScale(ZERO_DECIMAL_CURRENCIES.contains(currency) ? 0 : 2, RoundingMode.HALF_UP);
                    BigDecimal diff = expectedLineTotal.subtract(item.getLineTotal()).abs();
                    if (diff.compareTo(tolerance) > 0 && !taxInclusiveLineItems) {
                        discrepancies.add(new DiscrepancyDto(
                                "LINE_ITEM_MATH_MISMATCH",
                                "lineItems[" + i + "].lineTotal",
                                expectedLineTotal,
                                item.getLineTotal(),
                                String.format("Line %d (%s): quantity (%s) × unit price (%s) = %s, but line total is %s.",
                                        lineNum,
                                        item.getDescription() != null ? item.getDescription() : "unnamed",
                                        item.getQuantity().stripTrailingZeros().toPlainString(),
                                        item.getUnitPrice().toPlainString(),
                                        expectedLineTotal.toPlainString(),
                                        item.getLineTotal().toPlainString())
                        ));
                    }
                }
            }

            if (invoice.getSubtotal() != null) {
                BigDecimal subtotalDiff = sumOfLines.subtract(invoice.getSubtotal()).abs();
                if (subtotalDiff.compareTo(tolerance) > 0 && !taxInclusiveLineItems) {
                    discrepancies.add(new DiscrepancyDto(
                            "SUBTOTAL_MISMATCH",
                            "subtotal",
                            sumOfLines,
                            invoice.getSubtotal(),
                            String.format("Sum of line item totals is %s, but invoice subtotal is %s (difference: %s).",
                                    sumOfLines.toPlainString(),
                                    invoice.getSubtotal().toPlainString(),
                                    subtotalDiff.toPlainString())
                    ));
                }
            }
        }

        if (invoice.getSubtotal() != null && invoice.getTotal() != null) {
            BigDecimal tax = invoice.getTax() != null ? invoice.getTax() : BigDecimal.ZERO;
            BigDecimal expectedTotal = invoice.getSubtotal().add(tax);
            BigDecimal totalDiff = expectedTotal.subtract(invoice.getTotal()).abs();
            if (totalDiff.compareTo(tolerance) > 0) {
                discrepancies.add(new DiscrepancyDto(
                        "TOTAL_MISMATCH",
                        "total",
                        expectedTotal,
                        invoice.getTotal(),
                        String.format("Subtotal (%s) + tax (%s) = %s, but invoice total is %s (difference: %s).",
                                invoice.getSubtotal().toPlainString(),
                                tax.toPlainString(),
                                expectedTotal.toPlainString(),
                                invoice.getTotal().toPlainString(),
                                totalDiff.toPlainString())
                ));
            }
        }

        if (invoice.getGrossAmount() != null && invoice.getTotal() != null) {
            BigDecimal discount = invoice.getDiscount() != null ? invoice.getDiscount().abs() : BigDecimal.ZERO;
            BigDecimal netFromGross = invoice.getGrossAmount().subtract(discount);
            BigDecimal grossDiff = netFromGross.subtract(invoice.getTotal()).abs();
            if (grossDiff.compareTo(tolerance) > 0) {
                discrepancies.add(new DiscrepancyDto(
                        "GROSS_AMOUNT_MISMATCH",
                        "grossAmount",
                        invoice.getTotal(),
                        netFromGross,
                        String.format("Gross amount (%s) - discount (%s) = %s, which does not match invoice total (%s, difference: %s).",
                                invoice.getGrossAmount().toPlainString(),
                                discount.toPlainString(),
                                netFromGross.toPlainString(),
                                invoice.getTotal().toPlainString(),
                                grossDiff.toPlainString())
                ));
            }
        }

        return new ValidationResultDto(discrepancies.isEmpty(), currency, tolerance, discrepancies);
    }
}

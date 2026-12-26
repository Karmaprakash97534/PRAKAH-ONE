package com.prakashone.sales;

import org.junit.jupiter.api.Test;

import java.math.BigDecimal;

import static org.junit.jupiter.api.Assertions.*;

class SaleTest {
    @Test
    void invoiceTotalIncludesTaxComponents() {
        Sale sale = new Sale(1L, null, "Walk-in Customer", "PO-TEST0001",
            new BigDecimal("1000.00"), new BigDecimal("18.00"), "INTRA",
            new BigDecimal("90.00"), new BigDecimal("90.00"), BigDecimal.ZERO);

        assertEquals(new BigDecimal("1180.00"), sale.getTotal());
        assertEquals(new BigDecimal("90.00"), sale.getCgstAmount());
        assertEquals(new BigDecimal("90.00"), sale.getSgstAmount());
        assertEquals(BigDecimal.ZERO, sale.getIgstAmount());
    }

    @Test
    void partialAndFullPaymentsUpdateBalanceAndStatus() {
        Sale sale = new Sale(1L, null, "Walk-in Customer", "PO-TEST0002",
            new BigDecimal("500.00"), BigDecimal.ZERO, "NONE",
            BigDecimal.ZERO, BigDecimal.ZERO, BigDecimal.ZERO);

        sale.recordPayment(new BigDecimal("200.00"), "UPI");
        assertEquals(new BigDecimal("200.00"), sale.getAmountPaid());
        assertEquals(new BigDecimal("300.00"), sale.getBalanceDue());
        assertEquals("PARTIALLY_PAID", sale.getPaymentStatus());

        sale.recordPayment(new BigDecimal("300.00"), "CASH");
        assertEquals(new BigDecimal("500.00"), sale.getAmountPaid());
        assertEquals(new BigDecimal("0.00"), sale.getBalanceDue());
        assertEquals("PAID", sale.getPaymentStatus());
        assertEquals("CASH", sale.getLastPaymentMethod());
    }

    @Test
    void saleItemCalculatesLineTotalUsingDecimalArithmetic() {
        SaleItem item = new SaleItem(7L, "SKU-7", "Notebook", 3, new BigDecimal("19.95"));

        assertEquals(new BigDecimal("59.85"), item.getLineTotal());
    }
    @Test
    void rejectsZeroOrNegativePayments() {
        Sale sale = new Sale(1L, null, "Walk-in Customer", "PO-TEST0003",
            new BigDecimal("100.00"), BigDecimal.ZERO, "NONE",
            BigDecimal.ZERO, BigDecimal.ZERO, BigDecimal.ZERO);

        assertThrows(IllegalArgumentException.class,
            () -> sale.recordPayment(BigDecimal.ZERO, "CASH"));
        assertThrows(IllegalArgumentException.class,
            () -> sale.recordPayment(new BigDecimal("-1.00"), "CASH"));
        assertEquals(BigDecimal.ZERO, sale.getAmountPaid());
    }

    @Test
    void rejectsPaymentAboveOutstandingBalance() {
        Sale sale = new Sale(1L, null, "Walk-in Customer", "PO-TEST0004",
            new BigDecimal("100.00"), BigDecimal.ZERO, "NONE",
            BigDecimal.ZERO, BigDecimal.ZERO, BigDecimal.ZERO);
        sale.recordPayment(new BigDecimal("60.00"), "UPI");

        assertThrows(IllegalArgumentException.class,
            () -> sale.recordPayment(new BigDecimal("40.01"), "CASH"));
        assertEquals(new BigDecimal("60.00"), sale.getAmountPaid());
        assertEquals(new BigDecimal("40.00"), sale.getBalanceDue());
    }

}

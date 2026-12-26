package com.prakashone.sales;

import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "sales")
public class Sale {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @Column(name = "owner_user_id", nullable = false)
    private Long ownerUserId;
    @Column(name = "customer_id")
    private Long customerId;
    @Column(name = "customer_name", nullable = false, length = 150)
    private String customerName;
    @Column(name = "invoice_number", nullable = false, length = 40)
    private String invoiceNumber;
    @Column(nullable = false, precision = 12, scale = 2)
    private BigDecimal subtotal;
    @Column(nullable = false, precision = 12, scale = 2)
    private BigDecimal total;
    @Column(name = "tax_rate", nullable = false, precision = 5, scale = 2)
    private BigDecimal taxRate = BigDecimal.ZERO;
    @Column(name = "supply_type", nullable = false, length = 10)
    private String supplyType = "NONE";
    @Column(name = "cgst_amount", nullable = false, precision = 12, scale = 2)
    private BigDecimal cgstAmount = BigDecimal.ZERO;
    @Column(name = "sgst_amount", nullable = false, precision = 12, scale = 2)
    private BigDecimal sgstAmount = BigDecimal.ZERO;
    @Column(name = "igst_amount", nullable = false, precision = 12, scale = 2)
    private BigDecimal igstAmount = BigDecimal.ZERO;
    @Column(name = "amount_paid", nullable = false, precision = 12, scale = 2)
    private BigDecimal amountPaid = BigDecimal.ZERO;
    @Column(name = "payment_status", nullable = false, length = 20)
    private String paymentStatus = "UNPAID";
    @Column(name = "last_payment_method", length = 20)
    private String lastPaymentMethod;
    @Column(nullable = false, length = 20)
    private String status;
    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;
    @OneToMany(mappedBy = "sale", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<SaleItem> items = new ArrayList<>();

    protected Sale() {}
    public Sale(Long ownerUserId, Long customerId, String customerName, String invoiceNumber, BigDecimal subtotal, BigDecimal taxRate, String supplyType, BigDecimal cgstAmount, BigDecimal sgstAmount, BigDecimal igstAmount) {
        this.ownerUserId=ownerUserId; this.customerId=customerId; this.customerName=customerName;
        this.invoiceNumber=invoiceNumber; this.subtotal=subtotal; this.taxRate=taxRate; this.supplyType=supplyType; this.cgstAmount=cgstAmount; this.sgstAmount=sgstAmount; this.igstAmount=igstAmount; this.total=subtotal.add(cgstAmount).add(sgstAmount).add(igstAmount); this.status="COMPLETED";
    }
    public void addItem(SaleItem item) { items.add(item); item.setSale(this); }
    public void recordPayment(BigDecimal amount, String method) {
        if (amount == null || amount.compareTo(BigDecimal.ZERO) <= 0) {
            throw new IllegalArgumentException("Payment amount must be greater than zero.");
        }
        if (amount.compareTo(getBalanceDue()) > 0) {
            throw new IllegalArgumentException("Payment cannot exceed the outstanding balance.");
        }
        this.amountPaid=this.amountPaid.add(amount);
        this.paymentStatus=this.amountPaid.compareTo(this.total)>=0?"PAID":"PARTIALLY_PAID";
        this.lastPaymentMethod=method;
    }
    @PrePersist void onCreate() { createdAt=Instant.now(); }
    public Long getId(){return id;}
    public Long getCustomerId(){return customerId;}
    public String getCustomerName(){return customerName;}
    public String getInvoiceNumber(){return invoiceNumber;}
    public BigDecimal getSubtotal(){return subtotal;}
    public BigDecimal getTotal(){return total;}
    public BigDecimal getAmountPaid(){return amountPaid;}
    public BigDecimal getBalanceDue(){return total.subtract(amountPaid);}
    public String getPaymentStatus(){return paymentStatus;}
    public String getLastPaymentMethod(){return lastPaymentMethod;}
    public BigDecimal getTaxRate(){return taxRate;}
    public String getSupplyType(){return supplyType;}
    public BigDecimal getCgstAmount(){return cgstAmount;}
    public BigDecimal getSgstAmount(){return sgstAmount;}
    public BigDecimal getIgstAmount(){return igstAmount;}
    public String getStatus(){return status;}
    public Instant getCreatedAt(){return createdAt;}
    public List<SaleItem> getItems(){return items;}
}

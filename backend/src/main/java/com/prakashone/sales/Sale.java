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
    @Column(nullable = false, length = 20)
    private String status;
    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;
    @OneToMany(mappedBy = "sale", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<SaleItem> items = new ArrayList<>();

    protected Sale() {}
    public Sale(Long ownerUserId, Long customerId, String customerName, String invoiceNumber, BigDecimal subtotal) {
        this.ownerUserId=ownerUserId; this.customerId=customerId; this.customerName=customerName;
        this.invoiceNumber=invoiceNumber; this.subtotal=subtotal; this.total=subtotal; this.status="COMPLETED";
    }
    public void addItem(SaleItem item) { items.add(item); item.setSale(this); }
    @PrePersist void onCreate() { createdAt=Instant.now(); }
    public Long getId(){return id;}
    public Long getCustomerId(){return customerId;}
    public String getCustomerName(){return customerName;}
    public String getInvoiceNumber(){return invoiceNumber;}
    public BigDecimal getSubtotal(){return subtotal;}
    public BigDecimal getTotal(){return total;}
    public String getStatus(){return status;}
    public Instant getCreatedAt(){return createdAt;}
    public List<SaleItem> getItems(){return items;}
}

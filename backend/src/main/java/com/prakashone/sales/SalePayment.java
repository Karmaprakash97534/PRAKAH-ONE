package com.prakashone.sales;

import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.Instant;

@Entity
@Table(name = "sale_payments")
public class SalePayment {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @Column(name = "owner_user_id", nullable = false)
    private Long ownerUserId;
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "sale_id", nullable = false)
    private Sale sale;
    @Column(nullable = false, precision = 12, scale = 2)
    private BigDecimal amount;
    @Column(nullable = false, length = 20)
    private String method;
    @Column(name = "received_at", nullable = false, updatable = false)
    private Instant receivedAt;

    protected SalePayment() {}
    public SalePayment(Long ownerUserId, Sale sale, BigDecimal amount, String method) {
        this.ownerUserId=ownerUserId; this.sale=sale; this.amount=amount; this.method=method;
    }
    @PrePersist void onCreate() { receivedAt=Instant.now(); }
    public Long getId(){return id;}
    public BigDecimal getAmount(){return amount;}
    public String getMethod(){return method;}
    public Instant getReceivedAt(){return receivedAt;}
}

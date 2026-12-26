package com.prakashone.product;

import jakarta.persistence.*;
import java.time.Instant;

@Entity
@Table(name = "stock_movements")
public class StockMovement {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @Column(name = "owner_user_id", nullable = false)
    private Long ownerUserId;
    @Column(name = "product_id", nullable = false)
    private Long productId;
    @Column(name = "quantity_change", nullable = false)
    private Integer quantityChange;
    @Column(name = "quantity_before", nullable = false)
    private Integer quantityBefore;
    @Column(name = "quantity_after", nullable = false)
    private Integer quantityAfter;
    @Column(length = 240)
    private String note;
    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    protected StockMovement() {}
    public StockMovement(Long ownerUserId, Long productId, Integer quantityChange,
                         Integer quantityBefore, Integer quantityAfter, String note) {
        this.ownerUserId=ownerUserId; this.productId=productId; this.quantityChange=quantityChange;
        this.quantityBefore=quantityBefore; this.quantityAfter=quantityAfter; this.note=note;
    }
    @PrePersist void onCreate(){createdAt=Instant.now();}
    public Long getId(){return id;}
    public Long getProductId(){return productId;}
    public Integer getQuantityChange(){return quantityChange;}
    public Integer getQuantityBefore(){return quantityBefore;}
    public Integer getQuantityAfter(){return quantityAfter;}
    public String getNote(){return note;}
    public Instant getCreatedAt(){return createdAt;}
}

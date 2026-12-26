package com.prakashone.product;

import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.Instant;

@Entity
@Table(name = "products")
public class Product {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @Column(name = "owner_user_id", nullable = false)
    private Long ownerUserId;
    @Column(nullable = false, length = 80)
    private String sku;
    @Column(name = "product_name", nullable = false, length = 180)
    private String productName;
    @Column(length = 100)
    private String category;
    @Column(length = 20)
    private String unit;
    @Column(name = "purchase_price", nullable = false, precision = 12, scale = 2)
    private BigDecimal purchasePrice;
    @Column(name = "selling_price", nullable = false, precision = 12, scale = 2)
    private BigDecimal sellingPrice;
    @Column(name = "stock_quantity", nullable = false)
    private Integer stockQuantity;
    @Column(name = "low_stock_threshold", nullable = false)
    private Integer lowStockThreshold;
    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    protected Product() {}

    public Product(Long ownerUserId, String sku, String productName, String category, String unit,
                   BigDecimal purchasePrice, BigDecimal sellingPrice, Integer stockQuantity, Integer lowStockThreshold) {
        this.ownerUserId = ownerUserId;
        update(sku, productName, category, unit, purchasePrice, sellingPrice, stockQuantity, lowStockThreshold);
    }

    @PrePersist void onCreate() { createdAt = Instant.now(); }

    public void update(String sku, String productName, String category, String unit,
                       BigDecimal purchasePrice, BigDecimal sellingPrice, Integer stockQuantity, Integer lowStockThreshold) {
        this.sku = sku; this.productName = productName; this.category = category; this.unit = unit;
        this.purchasePrice = purchasePrice; this.sellingPrice = sellingPrice;
        this.stockQuantity = stockQuantity; this.lowStockThreshold = lowStockThreshold;
    }
    public Long getId() { return id; }
    public Long getOwnerUserId() { return ownerUserId; }
    public String getSku() { return sku; }
    public String getProductName() { return productName; }
    public String getCategory() { return category; }
    public String getUnit() { return unit; }
    public BigDecimal getPurchasePrice() { return purchasePrice; }
    public BigDecimal getSellingPrice() { return sellingPrice; }
    public Integer getStockQuantity() { return stockQuantity; }
    public Integer getLowStockThreshold() { return lowStockThreshold; }
    public Instant getCreatedAt() { return createdAt; }
}

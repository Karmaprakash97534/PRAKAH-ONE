package com.prakashone.sales;

import jakarta.persistence.*;
import java.math.BigDecimal;

@Entity
@Table(name = "sale_items")
public class SaleItem {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "sale_id", nullable = false)
    private Sale sale;
    @Column(name = "product_id", nullable = false)
    private Long productId;
    @Column(nullable = false, length = 180)
    private String sku;
    @Column(name = "product_name", nullable = false, length = 180)
    private String productName;
    @Column(nullable = false)
    private Integer quantity;
    @Column(name = "unit_price", nullable = false, precision = 12, scale = 2)
    private BigDecimal unitPrice;
    @Column(name = "line_total", nullable = false, precision = 14, scale = 2)
    private BigDecimal lineTotal;

    protected SaleItem() {}
    public SaleItem(Long productId, String sku, String productName, Integer quantity, BigDecimal unitPrice) {
        this.productId=productId; this.sku=sku; this.productName=productName;
        this.quantity=quantity; this.unitPrice=unitPrice;
        this.lineTotal=unitPrice.multiply(BigDecimal.valueOf(quantity));
    }
    void setSale(Sale sale){this.sale=sale;}
    public Long getProductId(){return productId;}
    public String getSku(){return sku;}
    public String getProductName(){return productName;}
    public Integer getQuantity(){return quantity;}
    public BigDecimal getUnitPrice(){return unitPrice;}
    public BigDecimal getLineTotal(){return lineTotal;}
}

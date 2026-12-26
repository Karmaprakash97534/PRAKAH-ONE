package com.prakashone.product;

import com.prakashone.auth.AppUser;
import com.prakashone.auth.AppUserRepository;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

@RestController
@RequestMapping("/api/products")
public class ProductController {
    private final ProductRepository products;
    private final AppUserRepository users;

    public ProductController(ProductRepository products, AppUserRepository users) {
        this.products = products; this.users = users;
    }

    public record ProductRequest(
        @NotBlank @Size(max=80) String sku,
        @NotBlank @Size(max=180) String productName,
        @Size(max=100) String category,
        @Size(max=20) String unit,
        @NotNull @DecimalMin("0.00") @Digits(integer=10, fraction=2) BigDecimal purchasePrice,
        @NotNull @DecimalMin("0.00") @Digits(integer=10, fraction=2) BigDecimal sellingPrice,
        @NotNull @Min(0) Integer stockQuantity,
        @NotNull @Min(0) @Max(100000000) Integer lowStockThreshold
    ) {}

    public record ProductResponse(Long id, String sku, String productName, String category, String unit,
        BigDecimal purchasePrice, BigDecimal sellingPrice, Integer stockQuantity, Integer lowStockThreshold,
        boolean lowStock, Instant createdAt) {
        static ProductResponse from(Product p) {
            return new ProductResponse(p.getId(), p.getSku(), p.getProductName(), p.getCategory(), p.getUnit(),
                p.getPurchasePrice(), p.getSellingPrice(), p.getStockQuantity(), p.getLowStockThreshold(),
                p.getStockQuantity() <= p.getLowStockThreshold(), p.getCreatedAt());
        }
    }

    @GetMapping
    public List<ProductResponse> list(@RequestParam(required=false) String search, Authentication auth) {
        Long ownerId = currentUser(auth).getTenantOwnerId();
        List<Product> rows = search == null || search.isBlank()
            ? products.findAllByOwnerUserIdOrderByCreatedAtDesc(ownerId)
            : products.findAllByOwnerUserIdAndProductNameContainingIgnoreCaseOrderByCreatedAtDesc(ownerId, search.trim());
        return rows.stream().map(ProductResponse::from).toList();
    }

    @PreAuthorize("hasAnyRole('OWNER','ADMIN')")
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public ProductResponse create(@Valid @RequestBody ProductRequest request, Authentication auth) {
        Long ownerId = currentUser(auth).getTenantOwnerId();
        String sku = request.sku().trim();
        if (products.existsByOwnerUserIdAndSkuIgnoreCase(ownerId, sku))
            throw new ResponseStatusException(HttpStatus.CONFLICT, "A product with this SKU already exists.");
        return ProductResponse.from(products.save(new Product(ownerId, sku, request.productName().trim(),
            clean(request.category()), clean(request.unit()), request.purchasePrice(), request.sellingPrice(),
            request.stockQuantity(), request.lowStockThreshold())));
    }

    @PreAuthorize("hasAnyRole('OWNER','ADMIN')")
    @PutMapping("/{id}")
    public ProductResponse update(@PathVariable Long id, @Valid @RequestBody ProductRequest request, Authentication auth) {
        Long ownerId = currentUser(auth).getTenantOwnerId();
        Product product = ownedProduct(id, ownerId);
        String sku = request.sku().trim();
        if (!product.getSku().equalsIgnoreCase(sku) && products.existsByOwnerUserIdAndSkuIgnoreCase(ownerId, sku))
            throw new ResponseStatusException(HttpStatus.CONFLICT, "A product with this SKU already exists.");
        // Keep stock changes on the audited stock-adjustment endpoint so every movement is recorded.
        product.update(sku, request.productName().trim(), clean(request.category()), clean(request.unit()),
            request.purchasePrice(), request.sellingPrice(), product.getStockQuantity(), request.lowStockThreshold());
        return ProductResponse.from(products.save(product));
    }

    @PreAuthorize("hasAnyRole('OWNER','ADMIN')")
    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable Long id, Authentication auth) {
        products.delete(ownedProduct(id, currentUser(auth).getTenantOwnerId()));
    }

    private AppUser currentUser(Authentication auth) {
        return users.findByEmailIgnoreCase(auth.getName())
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Account not found."));
    }
    private Product ownedProduct(Long id, Long ownerId) {
        return products.findByIdAndOwnerUserId(id, ownerId)
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Product not found."));
    }
    private String clean(String value) { return value == null || value.isBlank() ? null : value.trim(); }
}

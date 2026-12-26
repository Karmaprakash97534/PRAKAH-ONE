package com.prakashone.product;

import com.prakashone.auth.AppUser;
import com.prakashone.auth.AppUserRepository;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;
import java.time.Instant;
import java.util.List;

@RestController
@PreAuthorize("hasAnyRole('OWNER','ADMIN')")
@RequestMapping("/api/products")
public class StockAdjustmentController {
    private final ProductRepository products;
    private final StockMovementRepository movements;
    private final AppUserRepository users;

    public StockAdjustmentController(ProductRepository products, StockMovementRepository movements, AppUserRepository users) {
        this.products=products; this.movements=movements; this.users=users;
    }

    public record AdjustmentRequest(@NotNull @Min(-1000000) @Max(1000000) Integer quantityChange,
                                    @Size(max=240) String note) {}
    public record MovementResponse(Long id, Long productId, Integer quantityChange, Integer quantityBefore,
                                    Integer quantityAfter, String note, Instant createdAt) {
        static MovementResponse from(StockMovement m) {
            return new MovementResponse(m.getId(),m.getProductId(),m.getQuantityChange(),m.getQuantityBefore(),
                m.getQuantityAfter(),m.getNote(),m.getCreatedAt());
        }
    }

    @PostMapping("/{id}/stock-adjustments")
    @Transactional
    public MovementResponse adjust(@PathVariable Long id, @Valid @RequestBody AdjustmentRequest request, Authentication auth) {
        Long ownerId=currentUser(auth).getTenantOwnerId();
        Product product=ownedProductForUpdate(id,ownerId);
        int change=request.quantityChange();
        if(change==0) throw new ResponseStatusException(HttpStatus.BAD_REQUEST,"Quantity change cannot be zero.");
        int before=product.getStockQuantity();
        long calculated=(long)before+change;
        if(calculated<0) throw new ResponseStatusException(HttpStatus.BAD_REQUEST,"Stock cannot become negative.");
        if(calculated>Integer.MAX_VALUE) throw new ResponseStatusException(HttpStatus.BAD_REQUEST,"Stock quantity is too large.");
        product.update(product.getSku(),product.getProductName(),product.getCategory(),product.getUnit(),
            product.getPurchasePrice(),product.getSellingPrice(),(int)calculated,product.getLowStockThreshold());
        products.save(product);
        String note=request.note()==null||request.note().isBlank()?null:request.note().trim();
        return MovementResponse.from(movements.save(new StockMovement(ownerId,id,change,before,(int)calculated,note)));
    }

    @GetMapping("/{id}/stock-movements")
    public List<MovementResponse> history(@PathVariable Long id, Authentication auth) {
        Long ownerId=currentUser(auth).getTenantOwnerId();
        ownedProduct(id,ownerId);
        return movements.findAllByOwnerUserIdAndProductIdOrderByCreatedAtDesc(ownerId,id)
            .stream().map(MovementResponse::from).toList();
    }

    private AppUser currentUser(Authentication auth) {
        return users.findByEmailIgnoreCase(auth.getName())
            .orElseThrow(()->new ResponseStatusException(HttpStatus.UNAUTHORIZED,"Account not found."));
    }
    private Product ownedProductForUpdate(Long id,Long ownerId) {
        return products.findByIdAndOwnerUserIdForUpdate(id,ownerId)
            .orElseThrow(()->new ResponseStatusException(HttpStatus.NOT_FOUND,"Product not found."));
    }
    private Product ownedProduct(Long id,Long ownerId) {
        return products.findByIdAndOwnerUserId(id,ownerId)
            .orElseThrow(()->new ResponseStatusException(HttpStatus.NOT_FOUND,"Product not found."));
    }
}

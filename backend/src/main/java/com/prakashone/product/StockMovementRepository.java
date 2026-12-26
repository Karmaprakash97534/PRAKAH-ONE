package com.prakashone.product;

import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface StockMovementRepository extends JpaRepository<StockMovement, Long> {
    List<StockMovement> findAllByOwnerUserIdAndProductIdOrderByCreatedAtDesc(Long ownerUserId, Long productId);
}

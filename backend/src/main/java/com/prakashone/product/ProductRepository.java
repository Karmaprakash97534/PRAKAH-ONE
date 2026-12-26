package com.prakashone.product;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import jakarta.persistence.LockModeType;
import java.util.List;
import java.util.Optional;

public interface ProductRepository extends JpaRepository<Product, Long> {
    List<Product> findAllByOwnerUserIdOrderByCreatedAtDesc(Long ownerUserId);
    List<Product> findAllByOwnerUserIdAndProductNameContainingIgnoreCaseOrderByCreatedAtDesc(Long ownerUserId, String name);
    Optional<Product> findByIdAndOwnerUserId(Long id, Long ownerUserId);
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    Optional<Product> findByIdAndOwnerUserIdForUpdate(Long id, Long ownerUserId);
    boolean existsByOwnerUserIdAndSkuIgnoreCase(Long ownerUserId, String sku);
    long countByOwnerUserId(Long ownerUserId);
}

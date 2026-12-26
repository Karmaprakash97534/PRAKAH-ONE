package com.prakashone.product;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import jakarta.persistence.LockModeType;
import java.util.List;
import java.util.Optional;

public interface ProductRepository extends JpaRepository<Product, Long> {
    List<Product> findAllByOwnerUserIdOrderByCreatedAtDesc(Long ownerUserId);
    List<Product> findAllByOwnerUserIdAndProductNameContainingIgnoreCaseOrderByCreatedAtDesc(Long ownerUserId, String name);
    Optional<Product> findByIdAndOwnerUserId(Long id, Long ownerUserId);
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select p from Product p where p.id = :id and p.ownerUserId = :ownerId")
    Optional<Product> findByIdAndOwnerUserIdForUpdate(@Param("id") Long id, @Param("ownerId") Long ownerId);
    boolean existsByOwnerUserIdAndSkuIgnoreCase(Long ownerUserId, String sku);
    long countByOwnerUserId(Long ownerUserId);
}

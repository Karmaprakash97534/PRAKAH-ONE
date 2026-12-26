package com.prakashone.sales;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.Optional;

public interface SaleRepository extends JpaRepository<Sale, Long> {
    List<Sale> findAllByOwnerUserIdOrderByCreatedAtDesc(Long ownerUserId);
    List<Sale> findAllByOwnerUserIdAndCreatedAtGreaterThanEqualAndCreatedAtLessThanOrderByCreatedAtDesc(Long ownerUserId, Instant start, Instant end);
    List<Sale> findTop5ByOwnerUserIdOrderByCreatedAtDesc(Long ownerUserId);
    long countByOwnerUserId(Long ownerUserId);

    @Query("select coalesce(sum(s.total), 0) from Sale s where s.ownerUserId = :ownerId and s.createdAt >= :start")
    BigDecimal sumTotalSince(@Param("ownerId") Long ownerId, @Param("start") Instant start);

    Optional<Sale> findByIdAndOwnerUserId(Long id, Long ownerUserId);
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select s from Sale s where s.id = :id and s.ownerUserId = :ownerId")
    Optional<Sale> findOwnedForUpdate(@Param("id") Long id, @Param("ownerId") Long ownerId);
}

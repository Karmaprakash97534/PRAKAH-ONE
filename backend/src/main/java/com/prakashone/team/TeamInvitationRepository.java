package com.prakashone.team;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import jakarta.persistence.LockModeType;
import java.util.List;
import java.util.Optional;

public interface TeamInvitationRepository extends JpaRepository<TeamInvitation, Long> {
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select i from TeamInvitation i where i.tokenHash = :tokenHash and i.acceptedAt is null")
    Optional<TeamInvitation> findByTokenHashAndAcceptedAtIsNullForUpdate(@Param("tokenHash") String tokenHash);

    boolean existsByTenantOwnerIdAndEmailIgnoreCaseAndAcceptedAtIsNullAndExpiresAtAfter(
        Long tenantOwnerId, String email, java.time.Instant now);
    List<TeamInvitation> findAllByTenantOwnerIdAndAcceptedAtIsNullOrderByCreatedAtDesc(Long tenantOwnerId);
    Optional<TeamInvitation> findByIdAndTenantOwnerIdAndAcceptedAtIsNull(Long id, Long tenantOwnerId);
}

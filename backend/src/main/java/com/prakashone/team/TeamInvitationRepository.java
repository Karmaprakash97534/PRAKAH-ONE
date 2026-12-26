package com.prakashone.team;

import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.Optional;

public interface TeamInvitationRepository extends JpaRepository<TeamInvitation, Long> {
    Optional<TeamInvitation> findByTokenHashAndAcceptedAtIsNull(String tokenHash);
    List<TeamInvitation> findAllByTenantOwnerIdAndAcceptedAtIsNullOrderByCreatedAtDesc(Long tenantOwnerId);
    Optional<TeamInvitation> findByIdAndTenantOwnerIdAndAcceptedAtIsNull(Long id, Long tenantOwnerId);
}

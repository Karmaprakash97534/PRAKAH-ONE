package com.prakashone.auth;

import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.Optional;

public interface AppUserRepository extends JpaRepository<AppUser, Long> {
    Optional<AppUser> findByEmailIgnoreCase(String email);
    boolean existsByEmailIgnoreCase(String email);
    List<AppUser> findAllByTenantOwnerIdOrderByCreatedAtAsc(Long tenantOwnerId);
    Optional<AppUser> findByIdAndTenantOwnerId(Long id, Long tenantOwnerId);
}

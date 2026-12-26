package com.prakashone.customer;

import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.Optional;

public interface CustomerRepository extends JpaRepository<Customer, Long> {
    List<Customer> findAllByOwnerUserIdOrderByCreatedAtDesc(Long ownerUserId);
    List<Customer> findAllByOwnerUserIdAndCustomerNameContainingIgnoreCaseOrderByCreatedAtDesc(Long ownerUserId, String name);
    Optional<Customer> findByIdAndOwnerUserId(Long id, Long ownerUserId);
    long countByOwnerUserId(Long ownerUserId);
}

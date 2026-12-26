package com.prakashone.sales;

import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface SalePaymentRepository extends JpaRepository<SalePayment, Long> {
    List<SalePayment> findAllBySaleIdAndOwnerUserIdOrderByReceivedAtDesc(Long saleId, Long ownerUserId);
}

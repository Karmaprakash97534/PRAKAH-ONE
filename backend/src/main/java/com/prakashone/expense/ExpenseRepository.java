package com.prakashone.expense;

import org.springframework.data.jpa.repository.JpaRepository;
import java.time.LocalDate;
import java.util.List;

public interface ExpenseRepository extends JpaRepository<Expense, Long> {
    List<Expense> findAllByOwnerUserIdOrderByExpenseDateDescCreatedAtDesc(Long ownerUserId);
    List<Expense> findAllByOwnerUserIdAndExpenseDateGreaterThanEqualAndExpenseDateLessThanOrderByExpenseDateDesc(
        Long ownerUserId, LocalDate start, LocalDate end);
    java.util.Optional<Expense> findByIdAndOwnerUserId(Long id, Long ownerUserId);
}
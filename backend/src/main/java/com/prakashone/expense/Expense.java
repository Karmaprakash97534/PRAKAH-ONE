package com.prakashone.expense;

import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;

@Entity
@Table(name = "expenses")
public class Expense {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @Column(name = "owner_user_id", nullable = false)
    private Long ownerUserId;
    @Column(nullable = false, length = 100)
    private String category;
    @Column(nullable = false, length = 180)
    private String description;
    @Column(nullable = false, precision = 12, scale = 2)
    private BigDecimal amount;
    @Column(name = "expense_date", nullable = false)
    private LocalDate expenseDate;
    @Column(name = "payment_method", length = 20)
    private String paymentMethod;
    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    protected Expense() {}
    public Expense(Long ownerUserId, String category, String description, BigDecimal amount, LocalDate expenseDate, String paymentMethod) {
        this.ownerUserId=ownerUserId; this.category=category; this.description=description;
        this.amount=amount; this.expenseDate=expenseDate; this.paymentMethod=paymentMethod;
    }
    @PrePersist void onCreate(){createdAt=Instant.now();}
    public Long getId(){return id;}
    public Long getOwnerUserId(){return ownerUserId;}
    public String getCategory(){return category;}
    public String getDescription(){return description;}
    public BigDecimal getAmount(){return amount;}
    public LocalDate getExpenseDate(){return expenseDate;}
    public String getPaymentMethod(){return paymentMethod;}
    public Instant getCreatedAt(){return createdAt;}
}
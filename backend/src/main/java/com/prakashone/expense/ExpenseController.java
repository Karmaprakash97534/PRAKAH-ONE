package com.prakashone.expense;

import com.prakashone.auth.AppUser;
import com.prakashone.auth.AppUserRepository;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.Locale;

@RestController
@PreAuthorize("hasAnyRole('OWNER','ADMIN')")
@RequestMapping("/api/expenses")
public class ExpenseController {
    private final ExpenseRepository expenses;
    private final AppUserRepository users;

    public ExpenseController(ExpenseRepository expenses, AppUserRepository users) {
        this.expenses=expenses; this.users=users;
    }

    public record ExpenseRequest(
        @NotBlank @Size(max=100) String category,
        @NotBlank @Size(max=180) String description,
        @NotNull @DecimalMin("0.01") @Digits(integer=10,fraction=2) BigDecimal amount,
        @NotNull LocalDate expenseDate,
        @Pattern(regexp="CASH|UPI|CARD|BANK_TRANSFER") String paymentMethod
    ) {}
    public record ExpenseResponse(Long id, String category, String description, BigDecimal amount,
                                  LocalDate expenseDate, String paymentMethod, Instant createdAt) {
        static ExpenseResponse from(Expense e) {
            return new ExpenseResponse(e.getId(),e.getCategory(),e.getDescription(),e.getAmount(),
                e.getExpenseDate(),e.getPaymentMethod(),e.getCreatedAt());
        }
    }

    @GetMapping
    public List<ExpenseResponse> list(@RequestParam(required=false) Integer year,
                                      @RequestParam(required=false) Integer month, Authentication auth) {
        Long ownerId=currentUser(auth).getTenantOwnerId();
        if(year==null && month==null)
            return expenses.findAllByOwnerUserIdOrderByExpenseDateDescCreatedAtDesc(ownerId).stream().map(ExpenseResponse::from).toList();
        if(year==null || month==null || month<1 || month>12 || year<2000 || year>2200)
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,"Provide a valid year and month together.");
        LocalDate start=LocalDate.of(year,month,1);
        return expenses.findAllByOwnerUserIdAndExpenseDateGreaterThanEqualAndExpenseDateLessThanOrderByExpenseDateDesc(
            ownerId,start,start.plusMonths(1)).stream().map(ExpenseResponse::from).toList();
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public ExpenseResponse create(@Valid @RequestBody ExpenseRequest request, Authentication auth) {
        String method=request.paymentMethod()==null?null:request.paymentMethod().trim().toUpperCase(Locale.ROOT);
        if(method!=null && !List.of("CASH","UPI","CARD","BANK_TRANSFER").contains(method))
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,"Unsupported payment method.");
        Expense saved=expenses.save(new Expense(currentUser(auth).getTenantOwnerId(),request.category().trim(),
            request.description().trim(),request.amount(),request.expenseDate(),method));
        return ExpenseResponse.from(saved);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable Long id, Authentication auth) {
        Expense expense=expenses.findByIdAndOwnerUserId(id,currentUser(auth).getTenantOwnerId())
            .orElseThrow(()->new ResponseStatusException(HttpStatus.NOT_FOUND,"Expense not found."));
        expenses.delete(expense);
    }

    private AppUser currentUser(Authentication auth) {
        return users.findByEmailIgnoreCase(auth.getName())
            .orElseThrow(()->new ResponseStatusException(HttpStatus.UNAUTHORIZED,"Account not found."));
    }
}
package com.prakashone.customer;

import com.prakashone.auth.AppUser;
import com.prakashone.auth.AppUserRepository;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import java.time.Instant;
import java.util.List;

@RestController
@RequestMapping("/api/customers")
public class CustomerController {
    private final CustomerRepository customers;
    private final AppUserRepository users;

    public CustomerController(CustomerRepository customers, AppUserRepository users) {
        this.customers = customers;
        this.users = users;
    }

    public record CustomerRequest(
        @NotBlank @Size(max = 150) String customerName,
        @Email @Size(max = 255) String email,
        @Size(max = 20) String phone,
        @Size(max = 5000) String address
    ) {}

    public record CustomerResponse(Long id, String customerName, String email, String phone, String address, Instant createdAt) {
        static CustomerResponse from(Customer c) {
            return new CustomerResponse(c.getId(), c.getCustomerName(), c.getEmail(), c.getPhone(), c.getAddress(), c.getCreatedAt());
        }
    }

    @GetMapping
    public List<CustomerResponse> list(@RequestParam(required = false) String search, Authentication auth) {
        Long ownerId = currentUser(auth).getTenantOwnerId();
        List<Customer> result = search == null || search.isBlank()
            ? customers.findAllByOwnerUserIdOrderByCreatedAtDesc(ownerId)
            : customers.findAllByOwnerUserIdAndCustomerNameContainingIgnoreCaseOrderByCreatedAtDesc(ownerId, search.trim());
        return result.stream().map(CustomerResponse::from).toList();
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public CustomerResponse create(@Valid @RequestBody CustomerRequest request, Authentication auth) {
        AppUser owner = currentUser(auth);
        Customer saved = customers.save(new Customer(owner.getTenantOwnerId(), request.customerName().trim(),
            clean(request.email()), clean(request.phone()), clean(request.address())));
        return CustomerResponse.from(saved);
    }

    @PutMapping("/{id}")
    public CustomerResponse update(@PathVariable Long id, @Valid @RequestBody CustomerRequest request, Authentication auth) {
        Customer customer = ownedCustomer(id, currentUser(auth).getTenantOwnerId());
        customer.update(request.customerName().trim(), clean(request.email()), clean(request.phone()), clean(request.address()));
        return CustomerResponse.from(customers.save(customer));
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable Long id, Authentication auth) {
        customers.delete(ownedCustomer(id, currentUser(auth).getTenantOwnerId()));
    }

    private AppUser currentUser(Authentication auth) {
        return users.findByEmailIgnoreCase(auth.getName())
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Account not found."));
    }

    private Customer ownedCustomer(Long id, Long ownerId) {
        return customers.findByIdAndOwnerUserId(id, ownerId)
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Customer not found."));
    }

    private String clean(String value) { return value == null || value.isBlank() ? null : value.trim(); }
}

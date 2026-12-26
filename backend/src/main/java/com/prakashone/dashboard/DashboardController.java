package com.prakashone.dashboard;

import com.prakashone.auth.AppUser;
import com.prakashone.auth.AppUserRepository;
import com.prakashone.customer.CustomerRepository;
import com.prakashone.product.Product;
import com.prakashone.product.ProductRepository;
import com.prakashone.sales.Sale;
import com.prakashone.sales.SaleRepository;
import org.springframework.security.core.Authentication;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.http.HttpStatus;
import java.math.BigDecimal;
import java.time.*;
import java.util.List;

@RestController
@RequestMapping("/api/dashboard")
public class DashboardController {
    private final AppUserRepository users;
    private final CustomerRepository customers;
    private final ProductRepository products;
    private final SaleRepository sales;

    public DashboardController(AppUserRepository users, CustomerRepository customers,
                               ProductRepository products, SaleRepository sales) {
        this.users=users; this.customers=customers; this.products=products; this.sales=sales;
    }

    public record RecentSale(Long id, String invoiceNumber, String customerName,
                             BigDecimal total, Instant createdAt, String status) {}
    public record DashboardResponse(long customerCount, long productCount, long invoiceCount,
                                    long lowStockCount, long unitsInStock, BigDecimal monthToDateSales,
                                    List<RecentSale> recentSales) {}

    @GetMapping
    @Transactional(readOnly = true)
    public DashboardResponse getDashboard(Authentication auth) {
        AppUser user=users.findByEmailIgnoreCase(auth.getName())
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Account not found."));
        Long ownerId=user.getId();
        List<Product> productRows=products.findAllByOwnerUserIdOrderByCreatedAtDesc(ownerId);
        List<Sale> saleRows=sales.findAllByOwnerUserIdOrderByCreatedAtDesc(ownerId);
        Instant monthStart=LocalDate.now(ZoneOffset.UTC).withDayOfMonth(1).atStartOfDay(ZoneOffset.UTC).toInstant();
        BigDecimal monthSales=saleRows.stream()
            .filter(s -> s.getCreatedAt()!=null && !s.getCreatedAt().isBefore(monthStart))
            .map(Sale::getTotal).reduce(BigDecimal.ZERO, BigDecimal::add);
        long lowStock=productRows.stream()
            .filter(p -> p.getStockQuantity()<=p.getLowStockThreshold()).count();
        long units=productRows.stream().mapToLong(Product::getStockQuantity).sum();
        List<RecentSale> recent=saleRows.stream().limit(5)
            .map(s -> new RecentSale(s.getId(),s.getInvoiceNumber(),s.getCustomerName(),s.getTotal(),s.getCreatedAt(),s.getStatus()))
            .toList();
        return new DashboardResponse(customers.findAllByOwnerUserIdOrderByCreatedAtDesc(ownerId).size(),
            productRows.size(), saleRows.size(), lowStock, units, monthSales, recent);
    }
}

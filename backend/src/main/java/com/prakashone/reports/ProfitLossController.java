package com.prakashone.reports;

import com.prakashone.auth.AppUser;
import com.prakashone.auth.AppUserRepository;
import com.prakashone.expense.Expense;
import com.prakashone.expense.ExpenseRepository;
import com.prakashone.sales.Sale;
import com.prakashone.sales.SaleRepository;
import com.prakashone.product.Product;
import com.prakashone.product.ProductRepository;
import java.util.Map;
import java.util.LinkedHashMap;
import org.springframework.security.core.Authentication;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.http.HttpStatus;
import java.math.BigDecimal;
import java.time.*;
import java.util.List;

@RestController
@RequestMapping("/api/reports")
public class ProfitLossController {
    private final AppUserRepository users;
    private final SaleRepository sales;
    private final ExpenseRepository expenses;
    private final ProductRepository products;

    public ProfitLossController(AppUserRepository users, SaleRepository sales, ExpenseRepository expenses, ProductRepository products) {
        this.users=users; this.sales=sales; this.expenses=expenses; this.products=products;
    }

    public record ProfitLossResponse(int year, int month, BigDecimal invoicedSales,
        BigDecimal expenses, BigDecimal estimatedProfit, BigDecimal amountReceived,
        BigDecimal outstandingAmount, BigDecimal cgstCollected, BigDecimal sgstCollected, BigDecimal igstCollected, long invoiceCount, long expenseCount) {}

    public record CustomerSalesRow(String customerName, long invoiceCount, BigDecimal sales,
                                   BigDecimal received, BigDecimal outstanding) {}
    public record InventoryValuationResponse(long productCount, long lowStockCount, long outOfStockCount,
        long totalUnits, BigDecimal purchaseValue, BigDecimal retailValue, BigDecimal potentialMargin) {}

    @GetMapping("/customer-sales")
    @Transactional(readOnly=true)
    public List<CustomerSalesRow> getCustomerSales(@RequestParam(required=false) Integer year,
        @RequestParam(required=false) Integer month, Authentication auth) {
        Long ownerId=users.findByEmailIgnoreCase(auth.getName())
            .orElseThrow(()->new ResponseStatusException(HttpStatus.UNAUTHORIZED,"Account not found.")).getId();
        LocalDate today=LocalDate.now(ZoneOffset.UTC);
        int y=year==null?today.getYear():year, m=month==null?today.getMonthValue():month;
        if(y<2000 || y>2200 || m<1 || m>12)
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,"Provide a valid year and month.");
        Instant start=LocalDate.of(y,m,1).atStartOfDay(ZoneOffset.UTC).toInstant();
        Instant end=LocalDate.of(y,m,1).plusMonths(1).atStartOfDay(ZoneOffset.UTC).toInstant();
        Map<String,List<Sale>> grouped=new LinkedHashMap<>();
        sales.findAllByOwnerUserIdOrderByCreatedAtDesc(ownerId).stream()
            .filter(s->s.getCreatedAt()!=null&&!s.getCreatedAt().isBefore(start)&&s.getCreatedAt().isBefore(end))
            .forEach(s->grouped.computeIfAbsent(s.getCustomerName(),k->new java.util.ArrayList<>()).add(s));
        return grouped.entrySet().stream().map(entry->{
            List<Sale> rows=entry.getValue();
            return new CustomerSalesRow(entry.getKey(),rows.size(),
                rows.stream().map(Sale::getTotal).reduce(BigDecimal.ZERO,BigDecimal::add),
                rows.stream().map(Sale::getAmountPaid).reduce(BigDecimal.ZERO,BigDecimal::add),
                rows.stream().map(Sale::getBalanceDue).reduce(BigDecimal.ZERO,BigDecimal::add));
        }).sorted((a,b)->b.sales().compareTo(a.sales())).toList();
    }

    @GetMapping("/inventory-valuation")
    @Transactional(readOnly=true)
    public InventoryValuationResponse getInventoryValuation(Authentication auth) {
        Long ownerId=users.findByEmailIgnoreCase(auth.getName())
            .orElseThrow(()->new ResponseStatusException(HttpStatus.UNAUTHORIZED,"Account not found.")).getId();
        List<Product> rows=products.findAllByOwnerUserIdOrderByCreatedAtDesc(ownerId);
        long units=rows.stream().mapToLong(p->p.getStockQuantity()==null?0:p.getStockQuantity()).sum();
        long low=rows.stream().filter(p->p.getStockQuantity()!=null&&p.getLowStockThreshold()!=null
            &&p.getStockQuantity()>0&&p.getStockQuantity()<=p.getLowStockThreshold()).count();
        long out=rows.stream().filter(p->p.getStockQuantity()!=null&&p.getStockQuantity()==0).count();
        BigDecimal purchase=rows.stream().map(p->p.getPurchasePrice().multiply(BigDecimal.valueOf(p.getStockQuantity()))).reduce(BigDecimal.ZERO,BigDecimal::add);
        BigDecimal retail=rows.stream().map(p->p.getSellingPrice().multiply(BigDecimal.valueOf(p.getStockQuantity()))).reduce(BigDecimal.ZERO,BigDecimal::add);
        return new InventoryValuationResponse(rows.size(),low,out,units,purchase,retail,retail.subtract(purchase));
    }

    @GetMapping("/profit-loss")
    @Transactional(readOnly=true)
    public ProfitLossResponse getProfitLoss(@RequestParam(required=false) Integer year,
                                            @RequestParam(required=false) Integer month,
                                            Authentication auth) {
        AppUser user=users.findByEmailIgnoreCase(auth.getName())
            .orElseThrow(()->new ResponseStatusException(HttpStatus.UNAUTHORIZED,"Account not found."));
        LocalDate today=LocalDate.now(ZoneOffset.UTC);
        int selectedYear=year==null?today.getYear():year;
        int selectedMonth=month==null?today.getMonthValue():month;
        if(selectedYear<2000 || selectedYear>2200 || selectedMonth<1 || selectedMonth>12)
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,"Provide a valid year and month.");
        Instant start=LocalDate.of(selectedYear,selectedMonth,1).atStartOfDay(ZoneOffset.UTC).toInstant();
        Instant end=LocalDate.of(selectedYear,selectedMonth,1).plusMonths(1).atStartOfDay(ZoneOffset.UTC).toInstant();
        Long ownerId=user.getId();
        List<Sale> monthSales=sales.findAllByOwnerUserIdOrderByCreatedAtDesc(ownerId).stream()
            .filter(s->s.getCreatedAt()!=null && !s.getCreatedAt().isBefore(start) && s.getCreatedAt().isBefore(end)).toList();
        List<Expense> monthExpenses=expenses.findAllByOwnerUserIdAndExpenseDateGreaterThanEqualAndExpenseDateLessThanOrderByExpenseDateDesc(
            ownerId,LocalDate.of(selectedYear,selectedMonth,1),LocalDate.of(selectedYear,selectedMonth,1).plusMonths(1));
        BigDecimal revenue=monthSales.stream().map(Sale::getTotal).reduce(BigDecimal.ZERO,BigDecimal::add);
        BigDecimal cost=monthExpenses.stream().map(Expense::getAmount).reduce(BigDecimal.ZERO,BigDecimal::add);
        BigDecimal received=monthSales.stream().map(Sale::getAmountPaid).reduce(BigDecimal.ZERO,BigDecimal::add);
        BigDecimal outstanding=monthSales.stream().map(Sale::getBalanceDue).reduce(BigDecimal.ZERO,BigDecimal::add);
        BigDecimal cgst=monthSales.stream().map(Sale::getCgstAmount).reduce(BigDecimal.ZERO,BigDecimal::add);
        BigDecimal sgst=monthSales.stream().map(Sale::getSgstAmount).reduce(BigDecimal.ZERO,BigDecimal::add);
        BigDecimal igst=monthSales.stream().map(Sale::getIgstAmount).reduce(BigDecimal.ZERO,BigDecimal::add);
        return new ProfitLossResponse(selectedYear,selectedMonth,revenue,cost,revenue.subtract(cost),
            received,outstanding,cgst,sgst,igst,monthSales.size(),monthExpenses.size());
    }
}

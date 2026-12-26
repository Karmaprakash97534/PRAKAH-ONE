package com.prakashone.sales;

import com.prakashone.auth.AppUser;
import com.prakashone.auth.AppUserRepository;
import com.prakashone.customer.Customer;
import com.prakashone.customer.CustomerRepository;
import com.prakashone.product.Product;
import com.prakashone.product.ProductRepository;
import com.prakashone.product.StockMovement;
import com.prakashone.product.StockMovementRepository;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.*;

@RestController
@RequestMapping("/api/sales")
public class SaleController {
    private final SaleRepository sales;
    private final ProductRepository products;
    private final CustomerRepository customers;
    private final StockMovementRepository movements;
    private final AppUserRepository users;
    private final SalePaymentRepository payments;

    public SaleController(SaleRepository sales, ProductRepository products, CustomerRepository customers,
                          StockMovementRepository movements, AppUserRepository users, SalePaymentRepository payments) {
        this.sales=sales; this.products=products; this.customers=customers; this.movements=movements; this.users=users; this.payments=payments;
    }

    public record SaleLineRequest(@NotNull @Positive Long productId, @NotNull @Min(1) @Max(1000000) Integer quantity) {}
    public record PaymentResponse(Long id, BigDecimal amount, String method, Instant receivedAt) {
        static PaymentResponse from(SalePayment payment){return new PaymentResponse(payment.getId(),payment.getAmount(),payment.getMethod(),payment.getReceivedAt());}
    }
    public record PaymentRequest(@NotNull @DecimalMin("0.01") @Digits(integer=10,fraction=2) BigDecimal amount, @NotBlank @Pattern(regexp="CASH|UPI|CARD|BANK_TRANSFER") String method) {}
    public record CreateSaleRequest(@Positive Long customerId, @NotEmpty @Size(max=100) List<@Valid SaleLineRequest> items, String supplyType, BigDecimal taxRate) {}
    public record SaleItemResponse(Long productId, String sku, String productName, Integer quantity,
                                   BigDecimal unitPrice, BigDecimal lineTotal) {}
    public record SaleResponse(Long id, String invoiceNumber, Long customerId, String customerName,
                               BigDecimal subtotal, BigDecimal taxRate, String supplyType, BigDecimal cgstAmount, BigDecimal sgstAmount, BigDecimal igstAmount, BigDecimal total, BigDecimal amountPaid, BigDecimal balanceDue, String paymentStatus, String lastPaymentMethod, String status, Instant createdAt,
                               List<SaleItemResponse> items) {
        static SaleResponse from(Sale sale) {
            return new SaleResponse(sale.getId(), sale.getInvoiceNumber(), sale.getCustomerId(), sale.getCustomerName(),
                sale.getSubtotal(), sale.getTaxRate(), sale.getSupplyType(), sale.getCgstAmount(), sale.getSgstAmount(), sale.getIgstAmount(), sale.getTotal(), sale.getAmountPaid(), sale.getBalanceDue(), sale.getPaymentStatus(), sale.getLastPaymentMethod(), sale.getStatus(), sale.getCreatedAt(),
                sale.getItems().stream().map(i -> new SaleItemResponse(i.getProductId(), i.getSku(), i.getProductName(),
                    i.getQuantity(), i.getUnitPrice(), i.getLineTotal())).toList());
        }
    }

    @GetMapping
    @Transactional(readOnly = true)
    public List<SaleResponse> list(Authentication auth) {
        Long ownerId=currentUser(auth).getTenantOwnerId();
        return sales.findAllByOwnerUserIdOrderByCreatedAtDesc(ownerId).stream().map(SaleResponse::from).toList();
    }

    @GetMapping("/{id}")
    @Transactional(readOnly = true)
    public SaleResponse get(@PathVariable Long id, Authentication auth) {
        return SaleResponse.from(ownedSale(id, currentUser(auth).getTenantOwnerId()));
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @Transactional
    public SaleResponse create(@Valid @RequestBody CreateSaleRequest request, Authentication auth) {
        Long ownerId=currentUser(auth).getTenantOwnerId();
        Customer customer=null;
        if(request.customerId()!=null) customer=customers.findByIdAndOwnerUserId(request.customerId(), ownerId)
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Customer not found."));
        String customerName=customer==null ? "Walk-in Customer" : customer.getCustomerName();

        Map<Long,Integer> quantities=new TreeMap<>();
        for(SaleLineRequest line:request.items()) {
            if(quantities.putIfAbsent(line.productId(), line.quantity())!=null)
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "A product can appear only once in an invoice.");
        }

        List<Product> lockedProducts=new ArrayList<>();
        for(Long productId:quantities.keySet()) {
            Product product=products.findByIdAndOwnerUserIdForUpdate(productId, ownerId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "A selected product was not found."));
            lockedProducts.add(product);
        }

        String supplyType=request.supplyType()==null?"NONE":request.supplyType().trim().toUpperCase(Locale.ROOT);
        BigDecimal taxRate=request.taxRate()==null?BigDecimal.ZERO:request.taxRate();
        Set<BigDecimal> allowedRates=Set.of(new BigDecimal("0"),new BigDecimal("5"),new BigDecimal("12"),new BigDecimal("18"),new BigDecimal("28"));
        if(!Set.of("NONE","INTRA","INTER").contains(supplyType))
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,"Supply type must be NONE, INTRA or INTER.");
        if(allowedRates.stream().noneMatch(rate -> rate.compareTo(taxRate)==0))
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,"GST rate must be 0, 5, 12, 18 or 28 percent.");
        if(supplyType.equals("NONE") && taxRate.compareTo(BigDecimal.ZERO)!=0)
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,"Choose a supply type to apply GST.");
        if(!supplyType.equals("NONE") && taxRate.compareTo(BigDecimal.ZERO)==0)
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,"Choose a GST rate greater than zero.");
        BigDecimal subtotal=BigDecimal.ZERO;
        for(Product product:lockedProducts) {
            int quantity=quantities.get(product.getId());
            if(product.getStockQuantity()<quantity)
                throw new ResponseStatusException(HttpStatus.CONFLICT, "Insufficient stock for " + product.getProductName()
                    + ". Available: " + product.getStockQuantity());
            subtotal=subtotal.add(product.getSellingPrice().multiply(BigDecimal.valueOf(quantity)));
        }

        BigDecimal taxTotal=subtotal.multiply(taxRate).divide(new BigDecimal("100"),2,java.math.RoundingMode.HALF_UP);
        BigDecimal cgst=BigDecimal.ZERO, sgst=BigDecimal.ZERO, igst=BigDecimal.ZERO;
        if(supplyType.equals("INTRA")) {
            cgst=taxTotal.divide(new BigDecimal("2"),2,java.math.RoundingMode.HALF_UP);
            sgst=taxTotal.subtract(cgst);
        } else if(supplyType.equals("INTER")) { igst=taxTotal; }
        String invoiceNumber="PO-" + UUID.randomUUID().toString().substring(0,8).toUpperCase(Locale.ROOT);
        Sale sale=new Sale(ownerId, customer==null?null:customer.getId(), customerName, invoiceNumber, subtotal, taxRate, supplyType, cgst, sgst, igst);
        for(Product product:lockedProducts) {
            int quantity=quantities.get(product.getId());
            int before=product.getStockQuantity();
            int after=before-quantity;
            sale.addItem(new SaleItem(product.getId(), product.getSku(), product.getProductName(), quantity, product.getSellingPrice()));
            product.update(product.getSku(), product.getProductName(), product.getCategory(), product.getUnit(),
                product.getPurchasePrice(), product.getSellingPrice(), after, product.getLowStockThreshold());
            movements.save(new StockMovement(ownerId, product.getId(), -quantity, before, after,
                "Sale invoice " + invoiceNumber));
        }
        return SaleResponse.from(sales.save(sale));
    }

    @GetMapping("/{id}/payments")
    @Transactional(readOnly = true)
    public List<PaymentResponse> paymentHistory(@PathVariable Long id, Authentication auth) {
        Long ownerId=currentUser(auth).getTenantOwnerId();
        ownedSale(id,ownerId);
        return payments.findAllBySaleIdAndOwnerUserIdOrderByReceivedAtDesc(id,ownerId)
            .stream().map(PaymentResponse::from).toList();
    }

    @PostMapping("/{id}/payments")
    @Transactional
    public SaleResponse recordPayment(@PathVariable Long id, @Valid @RequestBody PaymentRequest request, Authentication auth) {
        Long ownerId=currentUser(auth).getTenantOwnerId();
        Sale sale=sales.findOwnedForUpdate(id,ownerId)
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND,"Invoice not found."));
        String method=request.method().trim().toUpperCase(Locale.ROOT);
        if(!Set.of("CASH","UPI","CARD","BANK_TRANSFER").contains(method))
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,"Unsupported payment method.");
        if(request.amount().compareTo(sale.getBalanceDue())>0)
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,"Payment cannot exceed the outstanding balance.");
        sale.recordPayment(request.amount(),method);
        Sale saved = sales.save(sale);
        payments.save(new SalePayment(ownerId, saved, request.amount(), method));
        return SaleResponse.from(saved);
    }

    private AppUser currentUser(Authentication auth) {
        return users.findByEmailIgnoreCase(auth.getName())
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Account not found."));
    }
    private Sale ownedSale(Long id, Long ownerId) {
        return sales.findByIdAndOwnerUserId(id, ownerId)
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Invoice not found."));
    }
}

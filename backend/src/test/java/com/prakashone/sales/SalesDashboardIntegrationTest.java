package com.prakashone.sales;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.MockMvc;

import java.util.UUID;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
class SalesDashboardIntegrationTest {
    @DynamicPropertySource
    static void databaseAndJwtProperties(DynamicPropertyRegistry registry) {
        registry.add("spring.datasource.url", () -> "jdbc:postgresql://localhost:5432/prakash_one");
        registry.add("spring.datasource.username", () -> "postgres");
        registry.add("spring.datasource.password", () -> "postgres");
        registry.add("spring.jpa.hibernate.ddl-auto", () -> "none");
        registry.add("app.jwt.secret", () -> "cHJha2FzaC1vbmUtaW50ZWdyYXRpb24tdGVzdC1zZWNyZXQta2V5LTMydA==");
    }

    @Autowired MockMvc mockMvc;
    @Autowired ObjectMapper objectMapper;

    private String registerAndGetToken() throws Exception {
        String email = "sales." + UUID.randomUUID() + "@example.com";
        String body = """
            {
              "ownerName": "Sales Integration Owner",
              "businessName": "Sales Integration Store",
              "email": "%s",
              "password": "StrongPass123"
            }
            """.formatted(email);
        String response = mockMvc.perform(post("/api/auth/register")
                .contentType(MediaType.APPLICATION_JSON).content(body))
            .andExpect(status().isCreated())
            .andReturn().getResponse().getContentAsString();
        return objectMapper.readTree(response).get("accessToken").asText();
    }

    private long createProduct(String token, String sku, int stock) throws Exception {
        String response = mockMvc.perform(post("/api/products")
                .header("Authorization", "Bearer " + token)
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {
                      "sku": "%s",
                      "productName": "Sales Test Item",
                      "category": "Test",
                      "unit": "piece",
                      "purchasePrice": 400.00,
                      "sellingPrice": 799.00,
                      "stockQuantity": %d,
                      "lowStockThreshold": 2
                    }
                    """.formatted(sku, stock)))
            .andExpect(status().isCreated())
            .andReturn().getResponse().getContentAsString();
        return objectMapper.readTree(response).get("id").asLong();
    }

    @Test
    void invoiceCreationReducesStockAndPaymentUpdatesBalanceAndHistory() throws Exception {
        String token = registerAndGetToken();
        long productId = createProduct(token, "SALE-" + UUID.randomUUID().toString().substring(0, 8), 10);

        String invoice = mockMvc.perform(post("/api/sales")
                .header("Authorization", "Bearer " + token)
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {
                      "items": [{"productId": %d, "quantity": 2}],
                      "supplyType": "NONE",
                      "taxRate": 0
                    }
                    """.formatted(productId)))
            .andExpect(status().isCreated())
            .andExpect(jsonPath("$.customerName").value("Walk-in Customer"))
            .andExpect(jsonPath("$.subtotal").value(1598.00))
            .andExpect(jsonPath("$.total").value(1598.00))
            .andExpect(jsonPath("$.balanceDue").value(1598.00))
            .andExpect(jsonPath("$.paymentStatus").value("UNPAID"))
            .andExpect(jsonPath("$.items[0].quantity").value(2))
            .andReturn().getResponse().getContentAsString();

        JsonNode invoiceJson = objectMapper.readTree(invoice);
        long saleId = invoiceJson.get("id").asLong();

        mockMvc.perform(get("/api/products")
                .header("Authorization", "Bearer " + token))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$[0].stockQuantity").value(8));

        mockMvc.perform(post("/api/sales/" + saleId + "/payments")
                .header("Authorization", "Bearer " + token)
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {"amount": 500.00, "method": "UPI"}
                    """))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.amountPaid").value(500.00))
            .andExpect(jsonPath("$.balanceDue").value(1098.00))
            .andExpect(jsonPath("$.paymentStatus").value("PARTIALLY_PAID"));

        mockMvc.perform(get("/api/sales/" + saleId + "/payments")
                .header("Authorization", "Bearer " + token))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$[0].amount").value(500.00))
            .andExpect(jsonPath("$[0].method").value("UPI"));

        mockMvc.perform(post("/api/sales/" + saleId + "/payments")
                .header("Authorization", "Bearer " + token)
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {"amount": 2000.00, "method": "CASH"}
                    """))
            .andExpect(status().isBadRequest());

        mockMvc.perform(get("/api/sales/" + saleId)
                .header("Authorization", "Bearer " + token))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.id").value(saleId))
            .andExpect(jsonPath("$.amountPaid").value(500.00));
    }

    @Test
    void saleRejectsInsufficientStockAndDuplicateLinesWithoutCreatingInvoice() throws Exception {
        String token = registerAndGetToken();
        long productId = createProduct(token, "LIMIT-" + UUID.randomUUID().toString().substring(0, 8), 1);

        mockMvc.perform(post("/api/sales")
                .header("Authorization", "Bearer " + token)
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {"items":[{"productId":%d,"quantity":2}]}
                    """.formatted(productId)))
            .andExpect(status().isConflict());

        mockMvc.perform(post("/api/sales")
                .header("Authorization", "Bearer " + token)
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {"items":[{"productId":%d,"quantity":1},{"productId":%d,"quantity":1}]}
                    """.formatted(productId, productId)))
            .andExpect(status().isBadRequest());

        mockMvc.perform(get("/api/sales")
                .header("Authorization", "Bearer " + token))
            .andExpect(status().isOk())
            .andExpect(content().json("[]"));
    }

    @Test
    void dashboardReturnsTenantScopedSummary() throws Exception {
        String token = registerAndGetToken();
        long productId = createProduct(token, "DASH-" + UUID.randomUUID().toString().substring(0, 8), 3);

        mockMvc.perform(get("/api/dashboard")
                .header("Authorization", "Bearer " + token))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.customerCount").value(0))
            .andExpect(jsonPath("$.productCount").value(1))
            .andExpect(jsonPath("$.invoiceCount").value(0))
            .andExpect(jsonPath("$.lowStockCount").value(0))
            .andExpect(jsonPath("$.unitsInStock").value(3))
            .andExpect(jsonPath("$.monthToDateSales").isNumber())
            .andExpect(jsonPath("$.recentSales").isArray());
    }

    @Test
    void salesAndDashboardRequireAuthentication() throws Exception {
        mockMvc.perform(get("/api/sales")).andExpect(status().isUnauthorized());
        mockMvc.perform(get("/api/dashboard")).andExpect(status().isUnauthorized());
    }
}

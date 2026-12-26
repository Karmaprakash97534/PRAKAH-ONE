package com.prakashone.business;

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
class CustomerProductIntegrationTest {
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
        String email = "crud." + UUID.randomUUID() + "@example.com";
        String body = """
            {
              "ownerName": "CRUD Integration Owner",
              "businessName": "CRUD Integration Store",
              "email": "%s",
              "password": "StrongPass123"
            }
            """.formatted(email);

        String response = mockMvc.perform(post("/api/auth/register")
                .contentType(MediaType.APPLICATION_JSON)
                .content(body))
            .andExpect(status().isCreated())
            .andExpect(jsonPath("$.accessToken").isNotEmpty())
            .andReturn().getResponse().getContentAsString();

        JsonNode json = objectMapper.readTree(response);
        return json.get("accessToken").asText();
    }

    @Test
    void customerCrudPersistsAndRejectsInvalidInput() throws Exception {
        String token = registerAndGetToken();

        String created = mockMvc.perform(post("/api/customers")
                .header("Authorization", "Bearer " + token)
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {
                      "customerName": "  Asha Traders  ",
                      "email": "asha@example.com",
                      "phone": "9876543210",
                      "address": "Hyderabad"
                    }
                    """))
            .andExpect(status().isCreated())
            .andExpect(jsonPath("$.id").isNumber())
            .andExpect(jsonPath("$.customerName").value("Asha Traders"))
            .andExpect(jsonPath("$.email").value("asha@example.com"))
            .andReturn().getResponse().getContentAsString();

        long customerId = objectMapper.readTree(created).get("id").asLong();

        mockMvc.perform(get("/api/customers")
                .header("Authorization", "Bearer " + token)
                .param("search", "asha"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$[0].id").value(customerId));

        mockMvc.perform(post("/api/customers")
                .header("Authorization", "Bearer " + token)
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {"customerName":" ","email":"not-an-email"}
                    """))
            .andExpect(status().isBadRequest());

        mockMvc.perform(put("/api/customers/" + customerId)
                .header("Authorization", "Bearer " + token)
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {
                      "customerName": "Asha Retail",
                      "email": "newasha@example.com",
                      "phone": "9000000000",
                      "address": "Secunderabad"
                    }
                    """))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.customerName").value("Asha Retail"))
            .andExpect(jsonPath("$.address").value("Secunderabad"));

        mockMvc.perform(delete("/api/customers/" + customerId)
                .header("Authorization", "Bearer " + token))
            .andExpect(status().isNoContent());

        mockMvc.perform(get("/api/customers")
                .header("Authorization", "Bearer " + token))
            .andExpect(status().isOk())
            .andExpect(content().json("[]"));
    }

    @Test
    void productCrudValidatesSkuAndKeepsStockChangesAudited() throws Exception {
        String token = registerAndGetToken();

        String created = mockMvc.perform(post("/api/products")
                .header("Authorization", "Bearer " + token)
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {
                      "sku": "  SKU-CRUD-01 ",
                      "productName": "  Test Keyboard ",
                      "category": "Accessories",
                      "unit": "piece",
                      "purchasePrice": 500.00,
                      "sellingPrice": 799.00,
                      "stockQuantity": 12,
                      "lowStockThreshold": 3
                    }
                    """))
            .andExpect(status().isCreated())
            .andExpect(jsonPath("$.sku").value("SKU-CRUD-01"))
            .andExpect(jsonPath("$.productName").value("Test Keyboard"))
            .andExpect(jsonPath("$.stockQuantity").value(12))
            .andExpect(jsonPath("$.lowStock").value(false))
            .andReturn().getResponse().getContentAsString();

        long productId = objectMapper.readTree(created).get("id").asLong();

        mockMvc.perform(post("/api/products")
                .header("Authorization", "Bearer " + token)
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {
                      "sku": "sku-crud-01",
                      "productName": "Duplicate SKU",
                      "purchasePrice": 1.00,
                      "sellingPrice": 2.00,
                      "stockQuantity": 1,
                      "lowStockThreshold": 0
                    }
                    """))
            .andExpect(status().isConflict());

        mockMvc.perform(get("/api/products")
                .header("Authorization", "Bearer " + token)
                .param("search", "keyboard"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$[0].id").value(productId));

        mockMvc.perform(put("/api/products/" + productId)
                .header("Authorization", "Bearer " + token)
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {
                      "sku": "SKU-CRUD-01",
                      "productName": "Test Keyboard Pro",
                      "category": "Accessories",
                      "unit": "piece",
                      "purchasePrice": 550.00,
                      "sellingPrice": 899.00,
                      "stockQuantity": 999,
                      "lowStockThreshold": 5
                    }
                    """))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.productName").value("Test Keyboard Pro"))
            .andExpect(jsonPath("$.stockQuantity").value(12));

        mockMvc.perform(delete("/api/products/" + productId)
                .header("Authorization", "Bearer " + token))
            .andExpect(status().isNoContent());

        mockMvc.perform(get("/api/products")
                .header("Authorization", "Bearer " + token))
            .andExpect(status().isOk())
            .andExpect(content().json("[]"));
    }

    @Test
    void customerAndProductEndpointsRequireAuthentication() throws Exception {
        mockMvc.perform(get("/api/customers")).andExpect(status().isUnauthorized());
        mockMvc.perform(get("/api/products")).andExpect(status().isUnauthorized());
    }
}

package com.prakashone.security;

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
class TenantIsolationIntegrationTest {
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

    private String register(String label) throws Exception {
        String email = label + "." + UUID.randomUUID() + "@example.com";
        String response = mockMvc.perform(post("/api/auth/register")
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {
                      "ownerName": "Tenant Test Owner",
                      "businessName": "Tenant Test Store",
                      "email": "%s",
                      "password": "StrongPass123"
                    }
                    """.formatted(email)))
            .andExpect(status().isCreated())
            .andReturn().getResponse().getContentAsString();
        return objectMapper.readTree(response).get("accessToken").asText();
    }

    @Test
    void tenantsCannotModifyOrDeleteEachOthersCustomersAndProducts() throws Exception {
        String ownerToken = register("tenant-owner");
        String otherToken = register("other-owner");

        String customerResponse = mockMvc.perform(post("/api/customers")
                .header("Authorization", "Bearer " + ownerToken)
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {"customerName":"Private Customer","email":"private@example.com"}
                    """))
            .andExpect(status().isCreated())
            .andReturn().getResponse().getContentAsString();
        long customerId = objectMapper.readTree(customerResponse).get("id").asLong();

        String productResponse = mockMvc.perform(post("/api/products")
                .header("Authorization", "Bearer " + ownerToken)
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {
                      "sku":"TENANT-PRIVATE-01",
                      "productName":"Private Product",
                      "category":"Test",
                      "unit":"piece",
                      "purchasePrice":10.00,
                      "sellingPrice":15.00,
                      "stockQuantity":5,
                      "lowStockThreshold":1
                    }
                    """))
            .andExpect(status().isCreated())
            .andReturn().getResponse().getContentAsString();
        long productId = objectMapper.readTree(productResponse).get("id").asLong();

        mockMvc.perform(get("/api/customers").header("Authorization", "Bearer " + otherToken))
            .andExpect(status().isOk()).andExpect(content().json("[]"));
        mockMvc.perform(get("/api/products").header("Authorization", "Bearer " + otherToken))
            .andExpect(status().isOk()).andExpect(content().json("[]"));

        mockMvc.perform(put("/api/customers/" + customerId)
                .header("Authorization", "Bearer " + otherToken)
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {"customerName":"Hijacked Customer","email":"hijack@example.com"}
                    """))
            .andExpect(status().isNotFound());
        mockMvc.perform(put("/api/products/" + productId)
                .header("Authorization", "Bearer " + otherToken)
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {
                      "sku":"TENANT-PRIVATE-01",
                      "productName":"Hijacked Product",
                      "category":"Test",
                      "unit":"piece",
                      "purchasePrice":10.00,
                      "sellingPrice":15.00,
                      "stockQuantity":5,
                      "lowStockThreshold":1
                    }
                    """))
            .andExpect(status().isNotFound());

        mockMvc.perform(delete("/api/customers/" + customerId).header("Authorization", "Bearer " + otherToken))
            .andExpect(status().isNotFound());
        mockMvc.perform(delete("/api/products/" + productId).header("Authorization", "Bearer " + otherToken))
            .andExpect(status().isNotFound());

        mockMvc.perform(get("/api/customers").header("Authorization", "Bearer " + ownerToken))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$[0].id").value(customerId))
            .andExpect(jsonPath("$[0].customerName").value("Private Customer"));
        mockMvc.perform(get("/api/products").header("Authorization", "Bearer " + ownerToken))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$[0].id").value(productId))
            .andExpect(jsonPath("$[0].productName").value("Private Product"));
    }
}

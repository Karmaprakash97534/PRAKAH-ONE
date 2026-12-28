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

/**
 * Regression coverage for tenant-scoped team administration and one-time invitations.
 */
@SpringBootTest
@AutoConfigureMockMvc
class TeamSecurityIntegrationTest {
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

    private String registerOwner(String label) throws Exception {
        String email = label + "." + UUID.randomUUID() + "@example.com";
        String body = """
            {
              "ownerName": "Team Test Owner",
              "businessName": "Team Test Store",
              "email": "%s",
              "password": "StrongPass123"
            }
            """.formatted(email);
        String response = mockMvc.perform(post("/api/auth/register")
                .contentType(MediaType.APPLICATION_JSON)
                .content(body))
            .andExpect(status().isCreated())
            .andReturn().getResponse().getContentAsString();
        return objectMapper.readTree(response).get("accessToken").asText();
    }

    private JsonNode createInvitation(String ownerToken, String email, String role) throws Exception {
        String body = """
            {"email":"%s","role":"%s"}
            """.formatted(email, role);
        String response = mockMvc.perform(post("/api/team/invitations")
                .header("Authorization", "Bearer " + ownerToken)
                .contentType(MediaType.APPLICATION_JSON)
                .content(body))
            .andExpect(status().isCreated())
            .andReturn().getResponse().getContentAsString();
        return objectMapper.readTree(response);
    }

    private String acceptInvitation(JsonNode invitation, String name) throws Exception {
        String body = """
            {"token":"%s","ownerName":"%s","password":"StrongPass123"}
            """.formatted(invitation.get("inviteToken").asText(), name);
        String response = mockMvc.perform(post("/api/team/accept")
                .contentType(MediaType.APPLICATION_JSON)
                .content(body))
            .andExpect(status().isOk())
            .andReturn().getResponse().getContentAsString();
        return objectMapper.readTree(response).get("accessToken").asText();
    }

    @Test
    void teamRolesAreRestrictedAndInvitationsAreTenantScopedAndSingleUse() throws Exception {
        String ownerToken = registerOwner("team-owner");
        String unrelatedOwnerToken = registerOwner("unrelated-owner");

        String adminEmail = "team-admin." + UUID.randomUUID() + "@example.com";
        JsonNode adminInvite = createInvitation(ownerToken, adminEmail, "ADMIN");
        long adminInviteId = adminInvite.get("id").asLong();

        // A different tenant cannot revoke another owner's invitation.
        mockMvc.perform(delete("/api/team/invitations/" + adminInviteId)
                .header("Authorization", "Bearer " + unrelatedOwnerToken))
            .andExpect(status().isNotFound());
        mockMvc.perform(get("/api/team/invitations")
                .header("Authorization", "Bearer " + unrelatedOwnerToken))
            .andExpect(status().isOk())
            .andExpect(content().json("[]"));

        String adminToken = acceptInvitation(adminInvite, "Team Admin");

        // Admins may invite employees, but cannot grant another admin role.
        mockMvc.perform(post("/api/team/invitations")
                .header("Authorization", "Bearer " + adminToken)
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {"email":"blocked-admin@example.com","role":"ADMIN"}
                    """))
            .andExpect(status().isForbidden());

        String employeeEmail = "team-employee." + UUID.randomUUID() + "@example.com";
        JsonNode employeeInvite = createInvitation(adminToken, employeeEmail, "EMPLOYEE");
        String employeeToken = acceptInvitation(employeeInvite, "Team Employee");

        // Employees cannot view or administer the team.
        mockMvc.perform(get("/api/team")
                .header("Authorization", "Bearer " + employeeToken))
            .andExpect(status().isForbidden());
        mockMvc.perform(get("/api/team/invitations")
                .header("Authorization", "Bearer " + employeeToken))
            .andExpect(status().isForbidden());
        mockMvc.perform(post("/api/team/invitations")
                .header("Authorization", "Bearer " + employeeToken)
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {"email":"blocked-employee@example.com","role":"EMPLOYEE"}
                    """))
            .andExpect(status().isForbidden());

        // An accepted invitation cannot be replayed to create another account.
        mockMvc.perform(post("/api/team/accept")
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {"token":"%s","ownerName":"Replay Attempt","password":"StrongPass123"}
                    """.formatted(employeeInvite.get("inviteToken").asText())))
            .andExpect(status().isGone());

        // Owner sees only the members belonging to this tenant (owner + admin + employee).
        mockMvc.perform(get("/api/team")
                .header("Authorization", "Bearer " + ownerToken))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.length()").value(3));
    }
}

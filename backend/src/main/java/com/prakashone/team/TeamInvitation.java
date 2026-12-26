package com.prakashone.team;

import jakarta.persistence.*;
import java.time.Instant;

@Entity
@Table(name = "team_invitations")
public class TeamInvitation {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY) private Long id;
    @Column(name = "tenant_owner_id", nullable = false) private Long tenantOwnerId;
    @Column(name = "invited_by_user_id", nullable = false) private Long invitedByUserId;
    @Column(nullable = false, length = 255) private String email;
    @Column(nullable = false, length = 20) private String role;
    @Column(name = "token_hash", nullable = false, unique = true, length = 64) private String tokenHash;
    @Column(name = "expires_at", nullable = false) private Instant expiresAt;
    @Column(name = "accepted_at") private Instant acceptedAt;
    @Column(name = "created_at", nullable = false, updatable = false) private Instant createdAt;
    protected TeamInvitation() {}
    public TeamInvitation(Long tenantOwnerId, Long invitedByUserId, String email, String role, String tokenHash, Instant expiresAt) { this.tenantOwnerId=tenantOwnerId; this.invitedByUserId=invitedByUserId; this.email=email; this.role=role; this.tokenHash=tokenHash; this.expiresAt=expiresAt; }
    @PrePersist void onCreate(){createdAt=Instant.now();}
    public Long getId(){return id;} public Long getTenantOwnerId(){return tenantOwnerId;} public Long getInvitedByUserId(){return invitedByUserId;} public String getEmail(){return email;} public String getRole(){return role;} public String getTokenHash(){return tokenHash;} public Instant getExpiresAt(){return expiresAt;} public Instant getAcceptedAt(){return acceptedAt;} public Instant getCreatedAt(){return createdAt;} public void markAccepted(){acceptedAt=Instant.now();}
}

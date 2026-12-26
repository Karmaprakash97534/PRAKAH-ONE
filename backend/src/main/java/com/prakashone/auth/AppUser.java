package com.prakashone.auth;

import jakarta.persistence.*;
import java.time.Instant;

@Entity
@Table(name = "app_users", uniqueConstraints = @UniqueConstraint(name = "uk_app_users_email", columnNames = "email"))
public class AppUser {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "owner_name", nullable = false, length = 120)
    private String ownerName;

    @Column(name = "business_name", nullable = false, length = 150)
    private String businessName;

    @Column(nullable = false, length = 255)
    private String email;

    @Column(name = "password_hash", nullable = false, length = 100)
    private String passwordHash;

    @Column(name = "tenant_owner_id")
    private Long tenantOwnerId;

    @Column(name = "account_role", nullable = false, length = 20)
    private String role = "OWNER";

    @Column(length = 20)
    private String phone;

    @Column(columnDefinition = "TEXT")
    private String address;

    @Column(length = 15)
    private String gstin;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    protected AppUser() {}

    public AppUser(String ownerName, String businessName, String email, String passwordHash) {
        this.ownerName = ownerName;
        this.businessName = businessName;
        this.email = email;
        this.passwordHash = passwordHash;
        this.role = "OWNER";
    }

    @PrePersist
    void onCreate() { createdAt = Instant.now(); }

    public Long getId() { return id; }
    public String getOwnerName() { return ownerName; }
    public String getBusinessName() { return businessName; }
    public String getEmail() { return email; }
    public String getPasswordHash() { return passwordHash; }
    public Instant getCreatedAt() { return createdAt; }
    public String getPhone() { return phone; }
    public String getAddress() { return address; }
    public String getGstin() { return gstin; }
    public String getRole() { return role == null ? "OWNER" : role; }
    public Long getTenantOwnerId() { return tenantOwnerId == null ? id : tenantOwnerId; }

    public void initializeOwnerTenant() {
        if (this.tenantOwnerId == null) this.tenantOwnerId = this.id;
    }

    public void configureTeamAccount(Long ownerId, String role) {
        this.tenantOwnerId = ownerId;
        this.role = role;
    }

    public void updateBusinessProfile(String businessName, String ownerName, String phone, String address, String gstin) {
        this.businessName = businessName; this.ownerName = ownerName; this.phone = phone; this.address = address; this.gstin = gstin;
    }
}

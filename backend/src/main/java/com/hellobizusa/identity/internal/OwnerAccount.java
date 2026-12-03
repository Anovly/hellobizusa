package com.hellobizusa.identity.internal;

import com.hellobizusa.identity.OwnerView;
import com.hellobizusa.identity.Plan;
import jakarta.persistence.*;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "owner_account", schema = "identity")
class OwnerAccount {
    enum Role { OWNER, ADMIN }

    @Id private UUID id;
    @Column(nullable = false, unique = true) private String email;
    @Column(name = "password_hash", nullable = false) private String passwordHash;
    @Column(name = "full_name", nullable = false) private String fullName;
    private String phone;
    @Enumerated(EnumType.STRING) @Column(nullable = false) private Role role = Role.OWNER;
    @Enumerated(EnumType.STRING) @Column(nullable = false) private Plan plan = Plan.FREE;
    @Column(name = "email_verified") private boolean emailVerified;
    @Column(name = "phone_verified") private boolean phoneVerified;
    @Column(name = "created_at", nullable = false) private Instant createdAt;
    @Column(name = "last_login_at") private Instant lastLoginAt;
    @Column(name = "email_code_at") private Instant emailCodeAt;
    @Column(name = "phone_code_at") private Instant phoneCodeAt;
    @Column(name = "password_changed_at") private Instant passwordChangedAt;

    protected OwnerAccount() {}

    OwnerAccount(String email, String passwordHash, String fullName, String phone, Role role) {
        this.id = UUID.randomUUID();
        this.email = email.trim().toLowerCase();
        this.passwordHash = passwordHash;
        this.fullName = fullName.trim();
        this.phone = phone;
        this.role = role;
        this.createdAt = Instant.now();
    }

    OwnerView view() { return view(null); }

    OwnerView view(java.time.Duration stepUpWindow) {
        Instant until = null;
        if (stepUpWindow != null && emailCodeAt != null && phoneCodeAt != null) {
            Instant older = emailCodeAt.isBefore(phoneCodeAt) ? emailCodeAt : phoneCodeAt;
            until = older.plus(stepUpWindow);
        }
        return new OwnerView(id, email, fullName, phone, role.name(), plan, emailVerified, phoneVerified, createdAt, until);
    }

    UUID getId() { return id; }
    String getEmail() { return email; }
    String getPasswordHash() { return passwordHash; }
    Role getRole() { return role; }
    Plan getPlan() { return plan; }
    void setPlan(Plan plan) { this.plan = plan; }
    void setPhone(String phone) { this.phone = phone; this.phoneVerified = false; }
    void setFullName(String fullName) { this.fullName = fullName; }
    void markEmailVerified() { this.emailVerified = true; this.emailCodeAt = Instant.now(); }
    void markPhoneVerified() { this.phoneVerified = true; this.phoneCodeAt = Instant.now(); }
    void touchLogin() { this.lastLoginAt = Instant.now(); }
    String getPhone() { return phone; }
    Instant getPasswordChangedAt() { return passwordChangedAt; }
    /** New password; whole seconds so a token issued in the same second (the new session) stays valid. */
    void changePassword(String newHash) {
        this.passwordHash = newHash;
        this.passwordChangedAt = Instant.now().truncatedTo(java.time.temporal.ChronoUnit.SECONDS);
    }
}

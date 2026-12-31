package com.kyobo.backend.auth.account;


import jakarta.persistence.*;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "admin_accounts")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class AdminAccount {
    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID accountId; //나중에 JWT의 sub
    @Column(nullable = false, unique = true)
    private String email;
    private Instant emailVerifiedAt;
    @Column(nullable = false)
    private String password;
    @Column(nullable = false)
    private Instant passwordChangedAt;
    @Column(nullable = false)
    private Instant createdAt;

    public AdminAccount(String encryptedEmail, String passwordHash, Instant now) {
        this.email = encryptedEmail;
        this.password = passwordHash;
        this.emailVerifiedAt = now;
        this.passwordChangedAt = now;
        this.createdAt = now;

    }
    public void changePassword(String passwordHash, Instant now) {
        this.password = passwordHash;
        this.passwordChangedAt = now;
    }
}

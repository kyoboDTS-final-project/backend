package com.kyobo.backend.auth.account;

import jakarta.persistence.*;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.util.UUID;
import java.time.Instant;

@Entity
@Table(name = "admins")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class Admin {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long adminId;

    @Column(nullable = false,unique = true)
    private UUID authSubject;

    @Column(nullable = false, unique = true)
    private String email;

    @Column(nullable = false, columnDefinition = "bytea")
    private byte[] name;

    @Column(nullable = false)
    private Instant createdAt;

    public Admin(UUID authSubject, String encryptedEmail, byte[] encryptedName, Instant now) {
        this.authSubject = authSubject;   // AdminAccount의 accountId → 두 테이블을 연결
        this.email = encryptedEmail;
        this.name = encryptedName;
        this.createdAt = now;
    }
}

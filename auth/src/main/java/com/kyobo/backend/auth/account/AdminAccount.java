package com.kyobo.backend.auth.account;


import jakarta.persistence.*;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.time.Instant;
import java.util.UUID;

//TODO DB adin_accounts 테이블과 연결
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
}

package com.kyobo.backend.api.organization;

import java.time.Instant;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Entity
@Table(name = "organizations")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class Organization {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	@Column(name = "organization_id", nullable = false)
	private Integer organizationId;

	@Column(name = "name", nullable = false, unique = true, length = 100)
	private String name;

	@Column(name = "password_hash", nullable = false)
	private String password;

	@Column(name = "password_changed_at")
	private Instant passwordChangedAt;

	@Column(name = "created_at", nullable = false)
	private Instant createdAt;

	@Column(name = "super_admin_id")
	private Integer superAdminId;

	public Organization(String name, String password, Instant createdAt) {
		this.name = name;
		this.password = password;
		this.createdAt = createdAt;
	}

	public Organization(String name, String password, Instant createdAt, Integer superAdminId) {
		this(name, password, createdAt);
		this.superAdminId = superAdminId;
	}
}

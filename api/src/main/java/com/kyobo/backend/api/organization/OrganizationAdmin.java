package com.kyobo.backend.api.organization;

import java.time.Instant;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Entity
@Table(
		name = "organizations_admins",
		uniqueConstraints = @UniqueConstraint(
				name = "uq_organizations_admins",
				columnNames = {"organization_id", "admin_id"}))
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class OrganizationAdmin {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	@Column(name = "organization_admin_id")
	private Long id;

	@Column(name = "organization_id", nullable = false)
	private Long organizationId;

	@Column(name = "admin_id", nullable = false)
	private Long adminId;

	@Column(name = "last_visited_at")
	private Instant lastVisitedAt;

	public OrganizationAdmin(Long organizationId, Long adminId, Instant lastVisitedAt) {
		this.organizationId = organizationId;
		this.adminId = adminId;
		this.lastVisitedAt = lastVisitedAt;
	}
}

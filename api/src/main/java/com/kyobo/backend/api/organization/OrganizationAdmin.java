package com.kyobo.backend.api.organization;

import java.time.Instant;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.IdClass;
import jakarta.persistence.Table;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Entity
@Table(name = "organizations_admins")
@IdClass(OrganizationAdminId.class)
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class OrganizationAdmin {

	@Id
	@Column(name = "organization_id", nullable = false)
	private Integer organizationId;

	@Id
	@Column(name = "admin_id", nullable = false)
	private Long adminId;

	@Column(name = "last_visited_at")
	private Instant lastVisitedAt;

	public OrganizationAdmin(Integer organizationId, Long adminId, Instant lastVisitedAt) {
		this.organizationId = organizationId;
		this.adminId = adminId;
		this.lastVisitedAt = lastVisitedAt;
	}
}

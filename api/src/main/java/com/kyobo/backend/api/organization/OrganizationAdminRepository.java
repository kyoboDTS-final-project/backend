package com.kyobo.backend.api.organization;

import org.springframework.data.jpa.repository.JpaRepository;

public interface OrganizationAdminRepository extends JpaRepository<OrganizationAdmin, Long> {

	boolean existsByOrganizationIdAndAdminId(Long organizationId, Long adminId);
}

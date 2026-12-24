package com.kyobo.backend.api.organization;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface OrganizationAdminRepository extends JpaRepository<OrganizationAdmin, OrganizationAdminId> {

	@Query("select oa.organizationId from OrganizationAdmin oa where oa.adminId = :adminId")
	List<Integer> findOrganizationIdsByAdminId(@Param("adminId") Long adminId);
}

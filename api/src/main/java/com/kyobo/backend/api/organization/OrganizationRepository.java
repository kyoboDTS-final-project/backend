package com.kyobo.backend.api.organization;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface OrganizationRepository extends JpaRepository<Organization, Long> {

	Optional<Organization> findByName(String name);

	boolean existsByName(String name);

	@Query("""
			select o from Organization o, OrganizationAdmin oa
			where o.organizationId = oa.organizationId
			  and oa.adminId = :adminId
			order by oa.lastVisitedAt desc nulls first
			""")
	List<Organization> findAllByAdminIdOrderByLastVisitedAtDesc(@Param("adminId") Long adminId);

	@Modifying
	@Query("update Organization o set o.password = :passwordHash, o.passwordChangedAt = :changedAt where o.organizationId = :organizationId")
	void updatePassword(
			@Param("organizationId") Long organizationId,
			@Param("passwordHash") String passwordHash,
			@Param("changedAt") Instant passwordChangedAt);
}

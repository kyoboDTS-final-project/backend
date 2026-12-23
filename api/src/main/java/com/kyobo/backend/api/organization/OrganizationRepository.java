package com.kyobo.backend.api.organization;

import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

public interface OrganizationRepository extends JpaRepository<Organization, Integer> {

	Optional<Organization> findByName(String name);

	Optional<Organization> findById(Integer organizationId);

	void updatePassword(Integer organizationId, String password_hash, Instant passwordChangedAt);
}

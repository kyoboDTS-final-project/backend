package com.kyobo.backend.api.organization;

import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.kyobo.backend.common.response.ApiSuccess;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;

@RestController
@RequestMapping("/organizations")
@RequiredArgsConstructor
public class OrganizationController {

	private final OrganizationService organizationService;

	@PostMapping
	public ApiSuccess<CreateOrganizationResponse> create(
			@Valid @RequestBody CreateOrganizationRequest request,
			@AuthenticationPrincipal Jwt jwt) {
		Long adminId = AdminIds.requireAdminId(jwt);
		Organization organization = organizationService.create(request.name(), request.password(), adminId);
		return ApiSuccess.of(new CreateOrganizationResponse(
				organization.getOrganizationId(),
				organization.getName()));
	}
}

package com.kyobo.backend.api.organization;

import java.util.List;

import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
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

	@GetMapping
	public ApiSuccess<List<CreateOrganizationResponse>> findAll(@AuthenticationPrincipal Jwt jwt) {
		return ApiSuccess.of(organizationService.findAll(AdminIds.requireAdminId(jwt)));
	}

	@PostMapping
	public ApiSuccess<CreateOrganizationResponse> create(
			@Valid @RequestBody CreateOrganizationRequest request,
			@AuthenticationPrincipal Jwt jwt) {
		Organization organization = organizationService.create(
				request.name(), request.password(), AdminIds.requireAdminId(jwt));
		return ApiSuccess.of(new CreateOrganizationResponse(
				organization.getOrganizationId(),
				organization.getName()));
	}

	@PostMapping("/check-password")
	public ApiSuccess<Void> checkPassword(
			@Valid @RequestBody CheckOrganizationPWRequest request,
			@AuthenticationPrincipal Jwt jwt) {
		AdminIds.requireAdminId(jwt);
		organizationService.checkPassword(request.organizationId(), request.password());
		return ApiSuccess.ok();
	}

	@PatchMapping("/password")
	public ApiSuccess<Void> updatePassword(
			@Valid @RequestBody UpdateOrganizationPWRequest request,
			@AuthenticationPrincipal Jwt jwt) {
		AdminIds.requireAdminId(jwt);
		organizationService.updatePassword(request.organizationId(), request.password());
		return ApiSuccess.ok();
	}
}

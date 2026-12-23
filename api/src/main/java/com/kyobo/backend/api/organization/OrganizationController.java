package com.kyobo.backend.api.organization;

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

	// TODO: encrypt password
	// TODO: admin id
	@PostMapping
	public ApiSuccess<CreateOrganizationResponse> create(@Valid @RequestBody CreateOrganizationRequest request) {
		Organization organization = organizationService.create(request.name(), request.password());
		return ApiSuccess.of(new CreateOrganizationResponse(
				organization.getOrganizationId(),
				organization.getName()));
	}

	// TODO: encrypt password
	@PostMapping("check-password")
	public ApiSuccess<CreateOrganizationResponse> updatePassword(
			@Valid @RequestBody UpdateOrganizationPWRequest request) {
		Organization organization = organizationService.checkPassword(request.organizationId(), request.password());
		return ApiSuccess.ok();
	}

	// TODO: encrypt password
	@PatchMapping
	public ApiSuccess<CreateOrganizationResponse> updatePassword(
			@Valid @RequestBody UpdateOrganizationPWRequest request) {
		Organization organization = organizationService.updatePassword(request.organizationId(), request.password());
		return ApiSuccess.ok();
	}
}

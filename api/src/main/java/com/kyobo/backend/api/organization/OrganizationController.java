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
		return ApiSuccess.of(organizationService.findAll(adminId(jwt)));
	}

	@PostMapping
	public ApiSuccess<CreateOrganizationResponse> create(
			@Valid @RequestBody CreateOrganizationRequest request,
			@AuthenticationPrincipal Jwt jwt) {
		Organization organization = organizationService.create(request.name(), request.password(), adminId(jwt));
		return ApiSuccess.of(new CreateOrganizationResponse(
				organization.getOrganizationId(),
				organization.getName()));
	}

	@PostMapping("/check-password")
	public ApiSuccess<Void> checkPassword(
			@Valid @RequestBody CheckOrganizationPWRequest request,
			@AuthenticationPrincipal Jwt jwt) {
		organizationService.checkPassword(request.organizationId(), request.password(), adminId(jwt));
		return ApiSuccess.ok();
	}

	@PatchMapping("/password")
	public ApiSuccess<Void> updatePassword(
			@Valid @RequestBody UpdateOrganizationPWRequest request,
			@AuthenticationPrincipal Jwt jwt) {
		organizationService.updatePassword(request.organizationId(), request.password(), adminId(jwt));
		return ApiSuccess.ok();
	}

	private static Long adminId(Jwt jwt) {
		Object value = jwt.getClaim("admin_id");
		if (value instanceof Number number) {
			return number.longValue();
		}
		return null;
	}
}

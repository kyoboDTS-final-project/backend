package com.kyobo.backend.api.organization;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.kyobo.backend.common.response.ApiSuccess;

import java.util.List;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;

// import org.springframework.http.HttpStatus;
// import org.springframework.security.core.annotation.AuthenticationPrincipal;
// import org.springframework.security.oauth2.jwt.Jwt;
// import org.springframework.web.server.ResponseStatusException;

@RestController
@RequestMapping("/organizations")
@RequiredArgsConstructor
public class OrganizationController {

	private final OrganizationService organizationService;

	// TODO: admin id — Bearer JWT가 오면 주석을 해제한다.
	@GetMapping
	public ApiSuccess<List<CreateOrganizationResponse>> findAll(
	// @AuthenticationPrincipal Jwt jwt
	) {
		// if (jwt == null) {
		// throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "로그인이 필요합니다");
		// }
		// java.util.List<String> roles = jwt.getClaimAsStringList("roles");
		// if (roles == null) {
		// roles = java.util.List.of();
		// }
		// boolean admin = roles.contains("ROLE_ADMIN") || roles.contains("ADMIN");
		// if (!admin) {
		// throw new ResponseStatusException(HttpStatus.FORBIDDEN, "관리자만 조직 목록을 조회할 수
		// 있습니다");
		// }
		// Long adminId = jwt.getClaim("admin_id");
		// if (adminId == null && jwt.getSubject() != null) {
		// adminId = Long.valueOf(jwt.getSubject());
		// }
		Long adminId = null;
		return ApiSuccess.of(organizationService.findAll(1L));
	}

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
	// TODO: admin id — Bearer JWT가 오면 주석을 해제한다.
	@PostMapping("/check-password")
	public ApiSuccess<Void> checkPassword(
			@Valid @RequestBody CheckOrganizationPWRequest request
	// , @AuthenticationPrincipal Jwt jwt
	) {
		// if (jwt == null) {
		// throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "로그인이 필요합니다");
		// }
		// java.util.List<String> roles = jwt.getClaimAsStringList("roles");
		// if (roles == null) {
		// roles = java.util.List.of();
		// }
		// boolean admin = roles.contains("ROLE_ADMIN") || roles.contains("ADMIN");
		// if (!admin) {
		// throw new ResponseStatusException(HttpStatus.FORBIDDEN, "관리자만 조직 비밀번호를 확인할 수
		// 있습니다");
		// }
		organizationService.checkPassword(request.organizationId(), request.password());
		return ApiSuccess.ok();
	}

	// TODO: encrypt password
	// TODO: admin id — Bearer JWT가 오면 주석을 해제한다.
	@PatchMapping("/password")
	public ApiSuccess<Void> updatePassword(
			@Valid @RequestBody UpdateOrganizationPWRequest request
	// , @AuthenticationPrincipal Jwt jwt
	) {
		// if (jwt == null) {
		// throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "로그인이 필요합니다");
		// }
		// java.util.List<String> roles = jwt.getClaimAsStringList("roles");
		// if (roles == null) {
		// roles = java.util.List.of();
		// }
		// boolean admin = roles.contains("ROLE_ADMIN") || roles.contains("ADMIN");
		// if (!admin) {
		// throw new ResponseStatusException(HttpStatus.FORBIDDEN, "관리자만 조직 비밀번호를 변경할 수
		// 있습니다");
		// }
		organizationService.updatePassword(request.organizationId(), request.password());
		return ApiSuccess.ok();
	}
}

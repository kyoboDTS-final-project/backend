package com.kyobo.backend.api.organization;

import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.kyobo.backend.common.response.ApiSuccess;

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

	// TODO: encrypt password
	// TODO: admin id — Bearer JWT가 오면 주석을 해제한다.
	@PostMapping
	public ApiSuccess<CreateOrganizationResponse> create(
			@Valid @RequestBody CreateOrganizationRequest request
			// , @AuthenticationPrincipal Jwt jwt
			) {
		// if (jwt == null) {
		// 	throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "로그인이 필요합니다");
		// }
		// java.util.List<String> roles = jwt.getClaimAsStringList("roles");
		// if (roles == null) {
		// 	roles = java.util.List.of();
		// }
		// boolean admin = roles.contains("ROLE_ADMIN") || roles.contains("ADMIN");
		// if (!admin) {
		// 	throw new ResponseStatusException(HttpStatus.FORBIDDEN, "관리자만 조직을 생성할 수 있습니다");
		// }
		// Long adminId = jwt.getClaim("admin_id");
		// if (adminId == null && jwt.getSubject() != null) {
		// 	adminId = Long.valueOf(jwt.getSubject());
		// }
		Long adminId = 1L;
		Organization organization = organizationService.create(request.name(), request.password(), adminId);
		return ApiSuccess.of(new CreateOrganizationResponse(
				organization.getOrganizationId(),
				organization.getName()));
	}
}

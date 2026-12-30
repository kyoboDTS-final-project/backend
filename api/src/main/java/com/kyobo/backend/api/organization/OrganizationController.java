package com.kyobo.backend.api.organization;

import java.util.List;

// import org.antlr.v4.runtime.misc.NotNull;
// import org.hibernate.annotations.processing.Pattern;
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
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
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

	public record CreateOrganizationRequest(
			@NotBlank(message = "조직명을 입력해주세요") @Size(max = 100, message = "조직명은 100자 이하여야 합니다") String name,
			@NotBlank(message = "비밀번호를 입력해주세요") @Size(min = 8, message = "비밀번호는 8자 이상이어야 합니다") @Pattern(regexp = "^(?=.*[A-Za-z])(?=.*\\d)(?=.*[!@#$%^&*()_+\\-=\\[\\]{};':\"\\\\|,.<>/?]).*$", message = "비밀번호는 영문, 숫자, 특수문자를 포함해야 합니다") String password) {
	}

	public record CreateOrganizationResponse(Integer organizationId, String name) {
	}

	public record CheckOrganizationPWRequest(
			@NotNull(message = "조직 아이디를 입력해주세요") Integer organizationId,
			@NotBlank(message = "비밀번호를 입력해주세요") @Size(min = 8, message = "비밀번호가 일치하지 않습니다") @Pattern(regexp = "^(?=.*[A-Za-z])(?=.*\\d)(?=.*[!@#$%^&*()_+\\-=\\[\\]{};':\"\\\\|,.<>/?]).*$", message = "비밀번호가 일치하지 않습니다") String password) {
	}

	public record UpdateOrganizationPWRequest(
			@NotNull(message = "조직 아이디를 입력해주세요") Integer organizationId,
			@NotBlank(message = "비밀번호를 입력해주세요") @Size(min = 8, message = "비밀번호는 8자 이상이어야 합니다") @Pattern(regexp = "^(?=.*[A-Za-z])(?=.*\\d)(?=.*[!@#$%^&*()_+\\-=\\[\\]{};':\"\\\\|,.<>/?]).*$", message = "비밀번호는 영문, 숫자, 특수문자를 포함해야 합니다") String password) {
	}
}

package com.kyobo.backend.api.organization;

import org.springframework.http.HttpStatus;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.server.ResponseStatusException;

final class AdminIds {

	private AdminIds() {
	}

	static Long requireAdminId(Jwt jwt) {
		if (jwt == null) {
			throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "로그인이 필요합니다");
		}
		Object claim = jwt.getClaim("admin_id");
		if (claim instanceof Number adminId) {
			return adminId.longValue();
		}
		throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "토큰에 관리자 정보가 없습니다");
	}
}

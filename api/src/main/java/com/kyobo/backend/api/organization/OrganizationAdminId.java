package com.kyobo.backend.api.organization;

import java.io.Serializable;

import lombok.AccessLevel;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Getter
@EqualsAndHashCode
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class OrganizationAdminId implements Serializable {

	private Integer organizationId;
	private Long adminId;
}

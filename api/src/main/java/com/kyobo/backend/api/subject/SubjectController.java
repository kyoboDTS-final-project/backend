package com.kyobo.backend.api.subject;

import com.kyobo.backend.common.response.ApiSuccess;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import lombok.RequiredArgsConstructor;

@RestController
@RequestMapping("/subjects")
@RequiredArgsConstructor
public class SubjectController {

    private final SubjectService subjectService;

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public ApiSuccess<CreateSubjectResponse> create(
            @Valid @RequestBody CreateSubjectRequest request,
            @AuthenticationPrincipal Jwt jwt) {
        Long adminId = jwt.getClaim("admin_id");
        Subject saved = subjectService.create(
                request.orgId(), request.examCategoryId(), request.name(), request.displayOrder(), adminId);
        return ApiSuccess.of(new CreateSubjectResponse(saved.getId(), saved.getName(), saved.getDisplayOrder()));
    }

    @PatchMapping
    public ApiSuccess<RenameSubjectResponse> rename(
            @Valid @RequestBody RenameSubjectRequest request,
            @AuthenticationPrincipal Jwt jwt) {
        Long adminId = jwt.getClaim("admin_id");
        Subject renamed = subjectService.rename(
                request.orgId(), request.examCategoryId(), request.id(), request.name(), adminId);
        return ApiSuccess.of(new RenameSubjectResponse(renamed.getId(), renamed.getName()));
    }

    @DeleteMapping
    public ApiSuccess<Void> delete(
            @RequestParam("orgId") Long orgId,
            @RequestParam("id") Long subjectId,
            @AuthenticationPrincipal Jwt jwt) {
        Long adminId = jwt.getClaim("admin_id");
        subjectService.delete(orgId, subjectId, adminId);
        return ApiSuccess.ok();
    }

    public record CreateSubjectRequest(
            @NotNull(message = "조직 번호를 입력해 주세요.")
            Long orgId,
            @NotNull(message = "시험 분류 번호를 입력해 주세요.")
            Long examCategoryId,
            @NotBlank(message = "과목명을 입력해 주세요.")
            @Size(max = 100, message = "과목명은 100자 이하여야 합니다.")
            String name,
            @NotNull(message = "표시 순서를 입력해 주세요.")
            Short displayOrder) {
        public CreateSubjectRequest {
            if (name != null) {
                name = name.strip();
            }
        }
    }

    public record CreateSubjectResponse(Long id, String name, short displayOrder) {
    }

    public record RenameSubjectRequest(
            @NotNull(message = "조직 번호를 입력해 주세요.")
            Long orgId,
            @NotNull(message = "시험 분류 번호를 입력해 주세요.")
            Long examCategoryId,
            @NotNull(message = "세부 과목 번호를 입력해 주세요.")
            Long id,
            @NotBlank(message = "과목명을 입력해 주세요.")
            @Size(max = 100, message = "과목명은 100자 이하여야 합니다.")
            String name) {
        public RenameSubjectRequest {
            if (name != null) {
                name = name.strip();
            }
        }
    }

    public record RenameSubjectResponse(Long id, String name) {
    }
}

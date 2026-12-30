package com.kyobo.backend.api.examcategory;

import com.kyobo.backend.common.response.ApiSuccess;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import lombok.RequiredArgsConstructor;

@RestController
@RequestMapping("/exam-categories")
@RequiredArgsConstructor
public class ExamCategoryController {

    private final ExamCategoryService examCategoryService;

    @GetMapping
    public ApiSuccess<List<ExamCategoryListItem>> findAll(
            @Valid @ModelAttribute ExamCategoryListRequest request,
            @AuthenticationPrincipal Jwt jwt) {
        Long adminId = jwt.getClaim("admin_id");
        return ApiSuccess.of(examCategoryService.findAll(request.orgId(), adminId));
    }

    public record ExamCategoryListRequest(
            @NotNull(message = "조직 번호를 입력해 주세요.")
            @Positive(message = "조직 번호는 양수여야 합니다.")
            Long orgId) {
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public ApiSuccess<CreateExamCategoryResponse> create(
            @Valid @RequestBody CreateExamCategoryRequest request,
            @AuthenticationPrincipal Jwt jwt) {
        Long adminId = jwt.getClaim("admin_id");
        ExamCategory saved = examCategoryService.create(request.orgId(), request.name(), adminId);
        return ApiSuccess.of(new CreateExamCategoryResponse(saved.getId(), saved.getName()));
    }

    @PatchMapping
    public ApiSuccess<RenameExamCategoryResponse> rename(
            @Valid @RequestBody RenameExamCategoryRequest request,
            @AuthenticationPrincipal Jwt jwt) {
        Long adminId = jwt.getClaim("admin_id");
        ExamCategory renamed = examCategoryService.rename(request.orgId(), request.id(), request.name(), adminId);
        return ApiSuccess.of(new RenameExamCategoryResponse(renamed.getId(), renamed.getName()));
    }

    @DeleteMapping
    public ApiSuccess<Void> delete(
            @RequestParam("orgId") Long orgId,
            @RequestParam("id") Long examCategoryId,
            @AuthenticationPrincipal Jwt jwt) {
        Long adminId = jwt.getClaim("admin_id");
        examCategoryService.delete(orgId, examCategoryId, adminId);
        return ApiSuccess.ok();
    }

    public record CreateExamCategoryRequest(
            @NotNull(message = "조직 번호를 입력해 주세요.")
            Long orgId,
            @NotBlank(message = "시험 분류명을 입력해 주세요.")
            @Size(max = 100, message = "시험 분류명은 100자 이하여야 합니다.")
            String name) {
        public CreateExamCategoryRequest {
            if (name != null) {
                name = name.strip();
            }
        }
    }

    public record CreateExamCategoryResponse(Long id, String name) {
    }

    public record RenameExamCategoryRequest(
            @NotNull(message = "조직 번호를 입력해 주세요.")
            Long orgId,
            @NotNull(message = "시험 분류 번호를 입력해 주세요.")
            Long id,
            @NotBlank(message = "시험 분류명을 입력해 주세요.")
            @Size(max = 100, message = "시험 분류명은 100자 이하여야 합니다.")
            String name) {
        public RenameExamCategoryRequest {
            if (name != null) {
                name = name.strip();
            }
        }
    }

    public record RenameExamCategoryResponse(Long id, String name) {
    }
}

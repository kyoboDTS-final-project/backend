package com.kyobo.backend.api.examcategory;

import com.kyobo.backend.common.response.ApiSuccess;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestMethod;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/exam-categories")
public class ExamCategoryController {

    private final ExamCategoryService examCategoryService;

    public ExamCategoryController(ExamCategoryService examCategoryService) {
        this.examCategoryService = examCategoryService;
    }

    @RequestMapping(method = RequestMethod.POST)
    @ResponseStatus(HttpStatus.CREATED)
    public ApiSuccess<CreateExamCategoryResponse> create(@RequestBody CreateExamCategoryRequest request) {
        if (request.orgId() == null) {
            throw new IllegalArgumentException("조직 번호를 입력해 주세요.");
        }

        String name = validateName(request.name());
        ExamCategory saved = examCategoryService.create(request.orgId(), name);
        return ApiSuccess.of(new CreateExamCategoryResponse(saved.getId(), name));
    }

    @RequestMapping(method = RequestMethod.PATCH)
    public ApiSuccess<RenameExamCategoryResponse> rename(@RequestBody RenameExamCategoryRequest request) {
        if (request.orgId() == null) {
            throw new IllegalArgumentException("조직 번호를 입력해 주세요.");
        }
        if (request.id() == null) {
            throw new IllegalArgumentException("시험 분류 번호를 입력해 주세요.");
        }

        String newName = validateName(request.name());
        ExamCategory renamed = examCategoryService.rename(request.orgId(), request.id(), newName);
        return ApiSuccess.of(new RenameExamCategoryResponse(renamed.getId(), newName));
    }

    @RequestMapping(method = RequestMethod.DELETE)
    @ResponseStatus(HttpStatus.OK)
    public ApiSuccess<Void> delete(@RequestParam("id") Long examCategoryId) {
        examCategoryService.delete(examCategoryId);
        return ApiSuccess.ok();
    }

    private String validateName(String requestedName) {
        if (requestedName == null || requestedName.isBlank()) {
            throw new IllegalArgumentException("시험 분류명을 입력해 주세요.");
        }

        String name = requestedName.strip();
        if (name.codePointCount(0, name.length()) > 100) {
            throw new IllegalArgumentException("시험 분류명은 100자 이하여야 합니다.");
        }
        return name;
    }

    public record CreateExamCategoryRequest(Long orgId, String name) {
    }

    public record CreateExamCategoryResponse(Long id, String name) {
    }

    public record RenameExamCategoryRequest(Long orgId, Long id, String name) {
    }

    public record RenameExamCategoryResponse(Long id, String name) {
    }
}

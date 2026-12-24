package com.kyobo.backend.api.examcategory.controller;

import com.kyobo.backend.api.examcategory.domain.ExamCategory;
import com.kyobo.backend.api.examcategory.service.ExamCategoryService;
import com.kyobo.backend.common.response.ApiSuccess;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestMethod;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/organizations/{orgId}/exam-categories")
public class ExamCategoryController {

    private final ExamCategoryService examCategoryService;

    public ExamCategoryController(ExamCategoryService examCategoryService) {
        this.examCategoryService = examCategoryService;
    }

    @RequestMapping(method = RequestMethod.POST)
    @ResponseStatus(HttpStatus.CREATED)
    public ApiSuccess<CreateExamCategoryResponse> create(
            @PathVariable("orgId") Long orgId,
            @RequestBody CreateExamCategoryRequest request
    ) {
        if (request.name() == null || request.name().isBlank()) {
            throw new IllegalArgumentException("시험 분류명을 입력해 주세요.");
        }

        String name = request.name().strip();
        if (name.codePointCount(0, name.length()) > 100) {
            throw new IllegalArgumentException("시험 분류명은 100자 이하여야 합니다.");
        }

        ExamCategory saved = examCategoryService.create(orgId, name);
        return ApiSuccess.of(new CreateExamCategoryResponse(saved.getId(), name));
    }

    @RequestMapping(path = "/{examCategoryId}", method = RequestMethod.PATCH)
    public ApiSuccess<RenameExamCategoryResponse> rename(
            @PathVariable("orgId") Long orgId,
            @PathVariable("examCategoryId") Long examCategoryId,
            @RequestBody RenameExamCategoryRequest request
    ) {
        String newName = validateName(request.name());
        ExamCategory renamed = examCategoryService.rename(orgId, examCategoryId, newName);
        return ApiSuccess.of(new RenameExamCategoryResponse(renamed.getId(), newName));
    }

    @RequestMapping(path = "/{examCategoryId}", method = RequestMethod.DELETE)
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(
            @PathVariable("orgId") Long orgId,
            @PathVariable("examCategoryId") Long examCategoryId
    ) {
        examCategoryService.delete(orgId, examCategoryId);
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

    public record CreateExamCategoryRequest(String name) {
    }

    public record CreateExamCategoryResponse(Long id, String name) {
    }

    public record RenameExamCategoryRequest(String name) {
    }

    public record RenameExamCategoryResponse(Long id, String name) {
    }
}

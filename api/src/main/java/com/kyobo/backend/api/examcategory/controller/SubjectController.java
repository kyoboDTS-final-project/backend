package com.kyobo.backend.api.examcategory.controller;

import com.kyobo.backend.api.examcategory.domain.Subject;
import com.kyobo.backend.api.examcategory.service.SubjectService;
import com.kyobo.backend.common.response.ApiSuccess;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestMethod;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/organizations/{orgId}/exam-categories/{examCategoryId}/subjects")
public class SubjectController {

    private final SubjectService subjectService;

    public SubjectController(SubjectService subjectService) {
        this.subjectService = subjectService;
    }

    @RequestMapping(method = RequestMethod.POST)
    @ResponseStatus(HttpStatus.CREATED)
    public ApiSuccess<CreateSubjectResponse> create(
            @PathVariable("orgId") Long orgId,
            @PathVariable("examCategoryId") Long examCategoryId,
            @RequestBody CreateSubjectRequest request
    ) {
        String name = validateName(request.name());

        if (request.displayOrder() == null) {
            throw new IllegalArgumentException("표시 순서를 입력해 주세요.");
        }

        Subject saved = subjectService.create(orgId, examCategoryId, name, request.displayOrder());
        return ApiSuccess.of(new CreateSubjectResponse(saved.getId(), name, request.displayOrder()));
    }

    @RequestMapping(path = "/{subjectId}", method = RequestMethod.PATCH)
    public ApiSuccess<RenameSubjectResponse> rename(
            @PathVariable("orgId") Long orgId,
            @PathVariable("examCategoryId") Long examCategoryId,
            @PathVariable("subjectId") Long subjectId,
            @RequestBody RenameSubjectRequest request
    ) {
        String newName = validateName(request.name());
        Subject renamed = subjectService.rename(orgId, examCategoryId, subjectId, newName);
        return ApiSuccess.of(new RenameSubjectResponse(renamed.getId(), newName));
    }

    @RequestMapping(path = "/{subjectId}", method = RequestMethod.DELETE)
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(
            @PathVariable("orgId") Long orgId,
            @PathVariable("examCategoryId") Long examCategoryId,
            @PathVariable("subjectId") Long subjectId
    ) {
        subjectService.delete(orgId, examCategoryId, subjectId);
    }

    private String validateName(String requestedName) {
        if (requestedName == null || requestedName.isBlank()) {
            throw new IllegalArgumentException("과목명을 입력해 주세요.");
        }

        String name = requestedName.strip();
        if (name.codePointCount(0, name.length()) > 100) {
            throw new IllegalArgumentException("과목명은 100자 이하여야 합니다.");
        }

        return name;
    }

    public record CreateSubjectRequest(String name, Short displayOrder) {
    }

    public record CreateSubjectResponse(Long id, String name, short displayOrder) {
    }

    public record RenameSubjectRequest(String name) {
    }

    public record RenameSubjectResponse(Long id, String name) {
    }
}
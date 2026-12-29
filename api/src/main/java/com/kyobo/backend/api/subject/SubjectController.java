package com.kyobo.backend.api.subject;

import com.kyobo.backend.common.response.ApiSuccess;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestMethod;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/subjects")
public class SubjectController {

    private final SubjectService subjectService;

    public SubjectController(SubjectService subjectService) {
        this.subjectService = subjectService;
    }

    @RequestMapping(method = RequestMethod.POST)
    @ResponseStatus(HttpStatus.CREATED)
    public ApiSuccess<CreateSubjectResponse> create(@RequestBody CreateSubjectRequest request) {
        if (request.orgId() == null) {
            throw new IllegalArgumentException("조직 번호를 입력해 주세요.");
        }
        if (request.examCategoryId() == null) {
            throw new IllegalArgumentException("시험 분류 번호를 입력해 주세요.");
        }

        String name = validateName(request.name());

        if (request.displayOrder() == null) {
            throw new IllegalArgumentException("표시 순서를 입력해 주세요.");
        }

        Subject saved = subjectService.create(request.orgId(), request.examCategoryId(), name, request.displayOrder());
        return ApiSuccess.of(new CreateSubjectResponse(saved.getId(), name, request.displayOrder()));
    }

    @RequestMapping(method = RequestMethod.PATCH)
    public ApiSuccess<RenameSubjectResponse> rename(@RequestBody RenameSubjectRequest request) {
        if (request.orgId() == null) {
            throw new IllegalArgumentException("조직 번호를 입력해 주세요.");
        }
        if (request.examCategoryId() == null) {
            throw new IllegalArgumentException("시험 분류 번호를 입력해 주세요.");
        }
        if (request.id() == null) {
            throw new IllegalArgumentException("세부 과목 번호를 입력해 주세요.");
        }

        String newName = validateName(request.name());
        Subject renamed = subjectService.rename(request.orgId(), request.examCategoryId(), request.id(), newName);
        return ApiSuccess.of(new RenameSubjectResponse(renamed.getId(), newName));
    }

    @RequestMapping(method = RequestMethod.DELETE)
    @ResponseStatus(HttpStatus.OK)
    public ApiSuccess<Void> delete(@RequestParam("id") Long subjectId) {
        subjectService.delete(subjectId);
        return ApiSuccess.ok();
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

    public record CreateSubjectRequest(Long orgId, Long examCategoryId, String name, Short displayOrder) {
    }

    public record CreateSubjectResponse(Long id, String name, short displayOrder) {
    }

    public record RenameSubjectRequest(Long orgId, Long examCategoryId, Long id, String name) {
    }

    public record RenameSubjectResponse(Long id, String name) {
    }
}

public record CheckOrganizationPWRequest(
    @NotNull Integer organizationId,
    @NotBlank(message = "비밀번호를 입력해주세요") @Size(min = 8, message = "비밀번호가 일치하지 않습니다") @Pattern(regexp = "^(?=.*[A-Za-z])(?=.*\\d)(?=.*[!@#$%^&*()_+\\-=\\[\\]{};':\"\\\\|,.<>/?]).*$", message = "비밀번호가 일치하지 않습니다") String password) {
}

# 채점냥이 Backend

교보DTS 시험 플랫폼의 서버입니다. 시험 출제, 응시, 채점, 성적, 통계를 한 시스템에서 처리합니다.

## 1. 프로젝트 개요

| 구분 | 내용 |
| --- | --- |
| 프로젝트명 | 교보DTS 시험 플랫폼 구축 프로젝트 |
| 서비스 대상 | 대한상공회의소 자격시험 |
| 핵심 기술 | AI 기반 채점 및 규칙 기반 자동 채점 |
| 핵심 가치 | 채점 객관성, 일관성, 공정성 확보 및 운영 비용 절감 |
| 주요 사용자 | 관리자, 출제자, 감독관, 채점자, 응시자 |
| 주요 차별점 | AI 채점, 출제자 지원, 채점 확신도 기반 검수, 실시간 시험 감독 |

### 프로젝트 목적 및 기대효과

| As-Is | To-Be |
| --- | --- |
| 수작업 채점으로 인한 인적·시간적 비용 발생 | 자동 채점을 통한 운영 비용 절감 |
| 채점자별 판단 기준의 편차 발생 | 문서화된 채점 기준과 동일 AI 모델 버전을 통한 일관성 확보 |
| 채점자의 암묵적인 판단 기준 | 명시적이고 정형화된 채점 기준 관리 |
| 시험 운영 및 채점 업무의 분산 | 시험 전 과정의 통합 관리 |
| 출제자의 수작업 검토 | AI 기반 출제 지원 및 문항 검증 |

## 2. 팀

| 이름 | 직책 | 역할 | GitHub |
| --- | --- | --- | --- |
| 박상희 | 팀장 | Full Stack | [Sangddong](https://github.com/Sangddong) |
| 박형준 | 팀원 | Full Stack | [jjunpark01](https://github.com/jjunpark01) |
| 이광호 | 팀원 | Full Stack | [ghlee21122136](https://github.com/ghlee21122136) |

## 3. 기술 스택

| 구분 | 사용 |
| --- | --- |
| 언어 | Java 21 |
| 프레임워크 | Spring Boot 4.2.0 |
| 빌드 | Gradle Groovy |
| 설정 | `application.properties`, 로컬 DB·SMTP는 `application-local.properties` |
| 모듈 | `api` (업무, 8080), `auth` (인증, 9000), `common` (공용, SMTP 포함) |
| 패키지 | `com.kyobo.backend.api`, `com.kyobo.backend.auth`, `com.kyobo.backend.common` |

## 4. 시작하기

### 요구 사항

- JDK 21
- Git

### 실행

```bash
git clone https://github.com/kyoboDTS-final-project/backend.git
cd backend
cp .githooks/pre-push .git/hooks/pre-push && chmod +x .git/hooks/pre-push
cp api/src/main/resources/application-local.properties.example api/src/main/resources/application-local.properties
cp auth/src/main/resources/application-local.properties.example auth/src/main/resources/application-local.properties
./gradlew :api:bootRun --args='--spring.profiles.active=local'
./gradlew :auth:bootRun --args='--spring.profiles.active=local'
```

`application-local.properties`에 Supabase JDBC URL·username·password와 Gmail SMTP(`spring.mail.username`, `spring.mail.password`)를 채운 뒤 실행합니다. 앱 비밀번호는 공백 없이 16자리입니다. 이 파일은 Git에 올리지 않습니다.

메일 발송은 `common`의 `SmtpMailService`를 주입해 `send(to, subject, body)`로 사용합니다.

`main`으로의 직접 push는 이 훅이 거부합니다. `.git/hooks`는 클론에 포함되지 않으므로, 저장소를 받은 뒤 위 복사 명령을 한 번 실행합니다.

### 테스트

```bash
./gradlew test
```

## 프로젝트 구조

```text
.
├── .githooks/pre-push                         main push 거부 훅
├── .github/ISSUE_TEMPLATE/task.md             작업 이슈 템플릿
├── .github/PULL_REQUEST_TEMPLATE.md           PR 템플릿
├── api/                                       업무 API (포트 8080)
└── auth/                                      인증 서버 (포트 9000)
```

## 5. 협업 규칙

### 작업 분류

브랜치명과 커밋 메시지의 분류는 아래 다섯 가지만 사용합니다.

| 분류 | 설명 |
| --- | --- |
| `feat` | 신규 기능 구현, 기존 기능 개선 |
| `fix` | 버그 수정, 보안 취약점 조치 |
| `refactor` | 기능 변경 없는 구조 개선, 성능 개선 |
| `docs` | 문서와 산출물 작성·수정 |
| `chore` | 빌드, 배포, 환경 설정, 의존성 관리 |

### 브랜치 이름

```text
{작업 분류}/{이름 이니셜}/{이슈 번호}/{작업 요약}
```

- 이니셜은 영문 대문자입니다.
- 이슈 번호는 `#` 없이 숫자만 씁니다.
- 작업 요약은 영문 소문자 snake_case입니다.
- 브랜치 하나에는 이슈 하나만 담습니다.
- PR이 `main`에 병합되면 작업 브랜치를 삭제합니다.

```text
feat/PSH/12/exam_creation
fix/PSH/13/grading_error
refactor/PSH/14/grading_service
docs/PSH/15/api_specification
chore/PSH/16/ci_cd_pipeline
```

### 커밋 메시지

```text
{작업 분류}: {작업 내용}
```

- 분류는 영문 소문자, 내용은 한글입니다.
- 마침표를 붙이지 않습니다.
- 제목은 50자 안쪽으로 씁니다.
- 커밋 하나는 논리적으로 하나의 변경만 담습니다.
- `수정`, `작업 완료`, `테스트`처럼 무엇을 바꿨는지 알 수 없는 메시지는 쓰지 않습니다.

```text
feat: 시험 생성 API 구현
feat: 시험 생성 API 단위 테스트 작성
fix: AI 채점 결과 누락 오류 수정
fix: 관리자 접근 권한 검증 누락 수정
refactor: 채점 서비스 중복 로직 제거
refactor: 불필요한 DB 조회 최적화
docs: D-08 인터페이스 설계서 현행화
docs: D-11 테스트결과서 작성
chore: GitHub Actions 파이프라인 구성
chore: 외부 라이브러리 버전 업데이트
```

### 브랜치 전략

| 브랜치 | 역할 | 반영 방법 |
| --- | --- | --- |
| `main` | 리뷰가 끝난 기준 코드 | PR 승인 후에만 병합 |
| `develop` | 통합 확인 | 빌드와 실행이 되면 PR 없이 병합 |
| 작업 브랜치 | 이슈 하나의 구현 | `develop`에는 직접 병합, `main`에는 PR |

![브랜치 전략](docs/branch_strategy.svg)

## 이슈와 PR

- 작업 이슈는 `.github/ISSUE_TEMPLATE/task.md`를 사용합니다.
- PR 본문은 `.github/PULL_REQUEST_TEMPLATE.md`를 채웁니다.
- PR 본문 또는 머지 커밋에 `Close #이슈번호`를 적으면, `main`에 병합될 때 해당 이슈가 닫힙니다.

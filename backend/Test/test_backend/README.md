# StudyY Test Backend

This Spring Boot service supports multiple-choice test authoring, public search,
timed attempts, and answer review. Each question has one correct option.
Each retry creates a separate attempt. Results report question counts.

## Package layout

Sources live under `src/main/java/com/studyy/test/`. Start with the controller
for the workflow you want to follow.

| Controller | DTO container | Service |
| --- | --- | --- |
| TestController | TestDTO | service.test.StudyTestService |
| TestQuestionController | TestQuestionDTO | service.test.TestQuestionService |
| PublicTestController | PublicTestDTO | service.test.PublicTestService |
| TestAttemptController | TestAttemptDTO | service.attempt.TestAttemptService |
| AttemptReviewController | AttemptReviewDTO | service.attempt.AttemptReviewService |

- `dto/` keeps request and response records together by controller. Public options omit the correct answer. Authoring and review use separate option records.
- `common/` contains `ApiResponse` and `ApiErrorResponse`. The health endpoint uses the shared success response.
- `exception/` groups errors under `test/`, `question/`, and `attempt/`. The authentication service error stays at the package root. `handler/GlobalExceptionHandler` maps exceptions to HTTP responses.
- `entity/`, `enums/`, and `repository/` define persistence models, statuses, and data access.
- `config/` and `security/` configure request authentication and JWT session checks.

Integration tests under `src/test/java/com/studyy/test/service/` cover test
options, clearing saved answers, and concurrent attempts. The test profile uses H2.

## Local configuration

Use Java 21. See [example environment variables](src/main/resources/application.example.properties)
for the PostgreSQL connection and Authentication service settings. Set the JWT
and internal secrets to match the local Authentication service.

The service listens on `127.0.0.1:8083` by default and uses the shared PostgreSQL
database `studyy_dtb`, isolated under schema `test`.

Initialize the Test schema in a new database:

```powershell
psql -U studyy_app -d studyy_dtb -f database/schema.sql
```

Run tests:

```powershell
.\mvnw.cmd test
```

Run locally:

```powershell
.\mvnw.cmd spring-boot:run
```

Health check:

```text
GET http://127.0.0.1:8083/api/v1/health
```

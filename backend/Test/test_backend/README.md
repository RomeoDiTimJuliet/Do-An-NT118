# StudyY Test Backend

Spring Boot skeleton for the StudyY `TestAPI`.

## Scope v1

- Multiple-choice tests only.
- Exactly one correct option for each question.
- Test metadata includes title, description, duration and question count.
- Publishing/uploading a valid test makes it public automatically.
- Users can retry; each run is stored as a separate attempt.
- Results record question counts only. There is no score/point system.

## Structure

```text
backend/Test/test_backend/
├── database/
│   ├── schema.sql
│   └── migrate_v1_test.sql
├── src/main/java/com/studyy/test/
│   ├── TestBackendApplication.java
│   ├── controller/
│   └── dto/
├── src/main/resources/
├── src/test/
├── pom.xml
├── mvnw
└── mvnw.cmd
```

Entity, repository, service, business endpoints and JWT/Auth integration are intentionally
left for the next phases.

## Local configuration

The service listens on `127.0.0.1:8083` by default and uses the shared PostgreSQL
database `studyy_dtb`, isolated under schema `test`.

Apply the first migration:

```powershell
psql -U studyy_app -d studyy_dtb -f database/migrate_v1_test.sql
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

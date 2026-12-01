# StudyY Test Backend – Postman Endpoint Test Guide

> Nguồn: `backend/Test/test_backend` trên branch `fix_study_be`  
> Base URL local: `http://127.0.0.1:8083`  
> Mục tiêu: kiểm tra toàn bộ flow Test Backend bằng Postman trước khi tích hợp frontend.

---

## 1. Chuẩn bị Postman Environment

Tạo một Postman Environment, ví dụ: **StudyY Local**.

| Variable | Initial value gợi ý | Ý nghĩa |
|---|---|---|
| `TEST_BASE_URL` | `http://127.0.0.1:8083` | Base URL Test Backend |
| `ACCESS_TOKEN` | để trống | Access Token lấy từ Authentication Backend |
| `TEST_ID` | để trống | ID bài test vừa tạo |
| `TEST_CODE` | để trống | Mã public của bài test |
| `QUESTION_ID` | để trống | ID câu hỏi |
| `OPTION_ID` | để trống | ID một đáp án |
| `CORRECT_OPTION_ID` | để trống | ID đáp án đúng |
| `ATTEMPT_ID` | để trống | ID lượt làm bài |

### Header cho endpoint cần đăng nhập

```http
Authorization: Bearer {{ACCESS_TOKEN}}
Content-Type: application/json
```

Các endpoint public không cần `Authorization`.

---

# 2. Tổng hợp endpoint

## Health

| Method | Endpoint | Auth | Chức năng |
|---|---|---|---|
| GET | `/api/v1/health` | Không | Kiểm tra Test service đang chạy |

## Quản lý Test

| Method | Endpoint | Auth | Chức năng |
|---|---|---|---|
| POST | `/api/v1/tests` | Có | Tạo test mới |
| GET | `/api/v1/tests/{testId}` | Có | Owner xem test |
| PATCH | `/api/v1/tests/{testId}` | Có | Sửa metadata test |
| DELETE | `/api/v1/tests/{testId}` | Có | Xóa mềm test |
| POST | `/api/v1/tests/{testId}/publish` | Có | Publish test |

## Question / Option

| Method | Endpoint | Auth | Chức năng |
|---|---|---|---|
| GET | `/api/v1/tests/{testId}/questions` | Có | Owner xem danh sách câu hỏi |
| POST | `/api/v1/tests/{testId}/questions` | Có | Thêm câu hỏi |
| PATCH | `/api/v1/tests/{testId}/questions/{questionId}` | Có | Sửa câu hỏi |
| DELETE | `/api/v1/tests/{testId}/questions/{questionId}` | Có | Xóa câu hỏi |
| POST | `/api/v1/tests/{testId}/questions/{questionId}/options` | Có | Thêm đáp án |
| PATCH | `/api/v1/tests/{testId}/questions/{questionId}/options/{optionId}` | Có | Sửa đáp án |
| DELETE | `/api/v1/tests/{testId}/questions/{questionId}/options/{optionId}` | Có | Xóa đáp án |

## Public Test

| Method | Endpoint | Auth | Chức năng |
|---|---|---|---|
| GET | `/api/v1/public/tests` | Không | Search test đã publish |
| GET | `/api/v1/public/tests/{testId}` | Không | Xem test public theo ID |
| GET | `/api/v1/public/tests/code/{code}` | Không | Xem test public theo code |

## Attempt

| Method | Endpoint | Auth | Chức năng |
|---|---|---|---|
| POST | `/api/v1/tests/{testId}/attempts` | Có | Bắt đầu/resume lượt làm |
| PUT | `/api/v1/attempts/{attemptId}/answer` | Có | Lưu/thay đổi đáp án |
| POST | `/api/v1/attempts/{attemptId}/submit` | Có | Nộp bài |
| GET | `/api/v1/attempts/{attemptId}/result` | Có | Xem kết quả |

## Review

| Method | Endpoint | Auth | Chức năng |
|---|---|---|---|
| GET | `/api/v1/attempts/{attemptId}/review?filter=all` | Có | Review toàn bộ |
| GET | `/api/v1/attempts/{attemptId}/review?filter=correct` | Có | Chỉ câu đúng |
| GET | `/api/v1/attempts/{attemptId}/review?filter=wrong` | Có | Chỉ câu sai |

---

# 3. Flow test Postman đề xuất

## Bước 0 – Health check

### Request

```http
GET {{TEST_BASE_URL}}/api/v1/health
```

Không cần token.

### Expected

HTTP `200 OK`

Ví dụ:

```json
{
  "success": true,
  "message": "Test service đang hoạt động",
  "data": {
    "service": "test_backend"
  }
}
```

---

# 4. Tạo và quản lý Test

## 4.1 Tạo Test

### Request

```http
POST {{TEST_BASE_URL}}/api/v1/tests
Authorization: Bearer {{ACCESS_TOKEN}}
Content-Type: application/json
```

### Body

```json
{
  "title": "Test Java cơ bản",
  "description": "Bài kiểm tra thử nghiệm cho Test Backend",
  "durationSeconds": 600
}
```

### Expected

HTTP `201 Created`

Response có dạng:

```json
{
  "id": 1,
  "code": "ABC123XY",
  "title": "Test Java cơ bản",
  "description": "Bài kiểm tra thử nghiệm cho Test Backend",
  "durationSeconds": 600,
  "questionCount": 0,
  "status": "DRAFT",
  "publishedAt": null,
  "createdAt": "...",
  "updatedAt": "..."
}
```

Lưu:

```text
TEST_ID = id
TEST_CODE = code
```

### Postman Tests script gợi ý

```javascript
const json = pm.response.json();
pm.environment.set("TEST_ID", json.id);
pm.environment.set("TEST_CODE", json.code);
```

---

## 4.2 Owner xem Test

```http
GET {{TEST_BASE_URL}}/api/v1/tests/{{TEST_ID}}
Authorization: Bearer {{ACCESS_TOKEN}}
```

Expected: `200 OK`.

---

## 4.3 Sửa Test

```http
PATCH {{TEST_BASE_URL}}/api/v1/tests/{{TEST_ID}}
Authorization: Bearer {{ACCESS_TOKEN}}
Content-Type: application/json
```

Body có thể chỉ gửi field muốn sửa:

```json
{
  "title": "Test Java cơ bản - bản cập nhật",
  "durationSeconds": 900
}
```

Expected: `200 OK`.

Các field hỗ trợ:

- `title`: 1–200 ký tự.
- `description`: 1–2000 ký tự.
- `durationSeconds`: số nguyên > 0.

---

# 5. Question và Option

## 5.1 Thêm câu hỏi

```http
POST {{TEST_BASE_URL}}/api/v1/tests/{{TEST_ID}}/questions
Authorization: Bearer {{ACCESS_TOKEN}}
Content-Type: application/json
```

Body:

```json
{
  "content": "Java là ngôn ngữ lập trình thuộc loại nào?"
}
```

Expected: `201 Created`.

Ví dụ:

```json
{
  "id": 1,
  "questionOrder": 1,
  "content": "Java là ngôn ngữ lập trình thuộc loại nào?",
  "options": []
}
```

Lưu `QUESTION_ID`.

Postman Tests:

```javascript
const json = pm.response.json();
pm.environment.set("QUESTION_ID", json.id);
```

---

## 5.2 Thêm đáp án sai

```http
POST {{TEST_BASE_URL}}/api/v1/tests/{{TEST_ID}}/questions/{{QUESTION_ID}}/options
Authorization: Bearer {{ACCESS_TOKEN}}
Content-Type: application/json
```

Body:

```json
{
  "content": "Ngôn ngữ đánh dấu",
  "correct": false
}
```

Expected: `201 Created`.

Lưu `OPTION_ID` nếu muốn dùng endpoint update/delete.

---

## 5.3 Thêm đáp án đúng

```http
POST {{TEST_BASE_URL}}/api/v1/tests/{{TEST_ID}}/questions/{{QUESTION_ID}}/options
Authorization: Bearer {{ACCESS_TOKEN}}
Content-Type: application/json
```

Body:

```json
{
  "content": "Ngôn ngữ lập trình hướng đối tượng",
  "correct": true
}
```

Expected: `201 Created`.

Postman Tests:

```javascript
const json = pm.response.json();
pm.environment.set("CORRECT_OPTION_ID", json.id);
```

> Mỗi câu hỏi chỉ được có tối đa một option `correct=true`.

---

## 5.4 Xem câu hỏi của Test

```http
GET {{TEST_BASE_URL}}/api/v1/tests/{{TEST_ID}}/questions
Authorization: Bearer {{ACCESS_TOKEN}}
```

Expected: `200 OK`.

Owner response có trường `correct` để biết đáp án nào đúng.

---

## 5.5 Sửa câu hỏi

```http
PATCH {{TEST_BASE_URL}}/api/v1/tests/{{TEST_ID}}/questions/{{QUESTION_ID}}
Authorization: Bearer {{ACCESS_TOKEN}}
Content-Type: application/json
```

Body:

```json
{
  "content": "Java chủ yếu hỗ trợ mô hình lập trình nào?"
}
```

Expected: `200 OK`.

---

## 5.6 Sửa option

```http
PATCH {{TEST_BASE_URL}}/api/v1/tests/{{TEST_ID}}/questions/{{QUESTION_ID}}/options/{{OPTION_ID}}
Authorization: Bearer {{ACCESS_TOKEN}}
Content-Type: application/json
```

Body ví dụ:

```json
{
  "content": "Ngôn ngữ markup",
  "correct": false
}
```

Expected: `200 OK`.

---

# 6. Publish Test

Trước khi publish, test phải hợp lệ:

- Có ít nhất 1 câu hỏi.
- Mỗi câu hỏi có ít nhất 2 options.
- Mỗi câu có đúng 1 đáp án đúng.

### Request

```http
POST {{TEST_BASE_URL}}/api/v1/tests/{{TEST_ID}}/publish
Authorization: Bearer {{ACCESS_TOKEN}}
```

Không cần body.

Expected: `200 OK`.

Response phải có:

```json
{
  "status": "PUBLISHED",
  "publishedAt": "..."
}
```

> Sau khi publish, cấu trúc câu hỏi/option bị khóa trong phiên bản v1.

---

# 7. Public API

## 7.1 Search Test

```http
GET {{TEST_BASE_URL}}/api/v1/public/tests?q=Java&page=0&size=10
```

Không cần token.

Expected: `200 OK`.

Response là Spring `Page`, thường có:

```json
{
  "content": [
    {
      "id": 1,
      "code": "ABC123XY",
      "title": "Test Java cơ bản - bản cập nhật",
      "description": "...",
      "durationSeconds": 900,
      "questionCount": 1
    }
  ],
  "page": {
    "...": "..."
  }
}
```

---

## 7.2 Xem Test public theo ID

```http
GET {{TEST_BASE_URL}}/api/v1/public/tests/{{TEST_ID}}
```

Không cần token.

Expected: `200 OK`.

Điểm cần kiểm tra:

- Có `questions`.
- Có `options`.
- **Không có trường `correct` trong public option.**

---

## 7.3 Xem Test public theo code

```http
GET {{TEST_BASE_URL}}/api/v1/public/tests/code/{{TEST_CODE}}
```

Không cần token.

Expected: `200 OK`.

---

# 8. Attempt – Làm bài

## 8.1 Start / Resume Attempt

```http
POST {{TEST_BASE_URL}}/api/v1/tests/{{TEST_ID}}/attempts
Authorization: Bearer {{ACCESS_TOKEN}}
```

Không cần body.

Expected: `201 Created`.

Ví dụ:

```json
{
  "attemptId": 1,
  "testId": 1,
  "attemptNo": 1,
  "totalQuestions": 1,
  "startedAt": "...",
  "expiresAt": "..."
}
```

Lưu `ATTEMPT_ID`.

Postman Tests:

```javascript
const json = pm.response.json();
pm.environment.set("ATTEMPT_ID", json.attemptId);
```

Nếu gọi lại trong khi attempt hiện tại vẫn còn active, backend dùng logic resume thay vì tạo hai attempt active song song.

---

## 8.2 Save Answer

### Chọn đáp án đúng

```http
PUT {{TEST_BASE_URL}}/api/v1/attempts/{{ATTEMPT_ID}}/answer
Authorization: Bearer {{ACCESS_TOKEN}}
Content-Type: application/json
```

Body:

```json
{
  "questionId": {{QUESTION_ID}},
  "selectedOptionId": {{CORRECT_OPTION_ID}}
}
```

Expected: `200 OK`.

Ví dụ:

```json
{
  "questionId": 1,
  "selectedOptionId": 2,
  "answeredAt": "..."
}
```

> API này không trả `correct=true/false` trong lúc đang làm bài để tránh lộ đáp án.

---

## 8.3 Submit Attempt

```http
POST {{TEST_BASE_URL}}/api/v1/attempts/{{ATTEMPT_ID}}/submit
Authorization: Bearer {{ACCESS_TOKEN}}
```

Không cần body.

Expected: `200 OK`.

Ví dụ:

```json
{
  "attemptId": 1,
  "testId": 1,
  "attemptNo": 1,
  "totalQuestions": 1,
  "correctCount": 1,
  "wrongCount": 0,
  "closedReason": "USER_SUBMITTED",
  "startedAt": "...",
  "submittedAt": "..."
}
```

`wrongCount` được tính theo:

```text
wrongCount = totalQuestions - correctCount
```

Câu không trả lời cũng được tính là sai khi tổng kết.

---

## 8.4 Xem Result

```http
GET {{TEST_BASE_URL}}/api/v1/attempts/{{ATTEMPT_ID}}/result
Authorization: Bearer {{ACCESS_TOKEN}}
```

Expected: `200 OK` sau khi attempt đã submit.

---

# 9. Review

## 9.1 Review tất cả

```http
GET {{TEST_BASE_URL}}/api/v1/attempts/{{ATTEMPT_ID}}/review?filter=all
Authorization: Bearer {{ACCESS_TOKEN}}
```

## 9.2 Chỉ câu đúng

```http
GET {{TEST_BASE_URL}}/api/v1/attempts/{{ATTEMPT_ID}}/review?filter=correct
Authorization: Bearer {{ACCESS_TOKEN}}
```

## 9.3 Chỉ câu sai

```http
GET {{TEST_BASE_URL}}/api/v1/attempts/{{ATTEMPT_ID}}/review?filter=wrong
Authorization: Bearer {{ACCESS_TOKEN}}
```

Expected: `200 OK`.

Review response có:

```json
{
  "attemptId": 1,
  "testId": 1,
  "totalQuestions": 1,
  "correctCount": 1,
  "wrongCount": 0,
  "questions": [
    {
      "questionId": 1,
      "questionOrder": 1,
      "content": "...",
      "selectedOptionId": 2,
      "correct": true,
      "options": [
        {
          "id": 1,
          "optionOrder": 1,
          "content": "...",
          "selected": false,
          "correct": false
        },
        {
          "id": 2,
          "optionOrder": 2,
          "content": "...",
          "selected": true,
          "correct": true
        }
      ]
    }
  ]
}
```

`filter` chỉ nhận:

```text
all
correct
wrong
```

Giá trị khác trả `400 Bad Request`.

---

# 10. Delete endpoint – test riêng sau flow chính

Nên test delete **sau khi đã hoàn tất flow chính**, vì xóa dữ liệu sớm sẽ làm các bước sau thiếu ID.

## Xóa option

```http
DELETE {{TEST_BASE_URL}}/api/v1/tests/{{TEST_ID}}/questions/{{QUESTION_ID}}/options/{{OPTION_ID}}
Authorization: Bearer {{ACCESS_TOKEN}}
```

Expected: `204 No Content`.

## Xóa question

```http
DELETE {{TEST_BASE_URL}}/api/v1/tests/{{TEST_ID}}/questions/{{QUESTION_ID}}
Authorization: Bearer {{ACCESS_TOKEN}}
```

Expected: `204 No Content`.

## Xóa Test

```http
DELETE {{TEST_BASE_URL}}/api/v1/tests/{{TEST_ID}}
Authorization: Bearer {{ACCESS_TOKEN}}
```

Expected: `204 No Content`.

Test dùng soft delete ở cấp Test để giữ dữ liệu lịch sử cần thiết.

---

# 11. Negative test nên chạy

## Không gửi Access Token

Ví dụ:

```http
POST {{TEST_BASE_URL}}/api/v1/tests
```

Expected:

```text
401 Unauthorized
```

## Access Token sai / hết hạn

Expected:

```text
401 Unauthorized
```

## Auth Service không khả dụng khi gọi protected endpoint

Nếu Test không xác minh được session qua Auth Service:

```text
503 Service Unavailable
```

## User khác cố sửa Test không thuộc sở hữu

Expected:

```text
403 Forbidden
```

## ID không tồn tại

Ví dụ:

```http
GET {{TEST_BASE_URL}}/api/v1/tests/999999999
```

Expected:

```text
404 Not Found
```

## Body validation lỗi

Ví dụ tạo Test:

```json
{
  "title": "",
  "description": "",
  "durationSeconds": 0
}
```

Expected:

```text
400 Bad Request
```

## Publish khi Test chưa hợp lệ

Ví dụ:

- Không có question.
- Question có dưới 2 option.
- Question không có đúng 1 đáp án đúng.

Expected:

```text
400 Bad Request
```

## Sửa cấu trúc Test sau khi publish

Expected:

```text
409 Conflict
```

## Xem result/review khi attempt chưa submit

Expected:

```text
409 Conflict
```

## Lưu answer khi attempt đã hết hạn / không còn IN_PROGRESS

Expected:

```text
409 Conflict
```

---

# 12. HTTP status quan trọng

| Status | Ý nghĩa trong Test Backend |
|---|---|
| `200 OK` | Request thành công |
| `201 Created` | Tạo Test / Question / Option / Attempt thành công |
| `204 No Content` | Delete thành công |
| `400 Bad Request` | Validation hoặc nghiệp vụ đầu vào không hợp lệ |
| `401 Unauthorized` | Chưa đăng nhập / JWT không hợp lệ |
| `403 Forbidden` | Có đăng nhập nhưng không có quyền với resource |
| `404 Not Found` | Không tìm thấy Test / Question / Option / Attempt |
| `409 Conflict` | Trạng thái hiện tại không cho phép thao tác hoặc vi phạm constraint |
| `503 Service Unavailable` | Test không kết nối/xác minh được Authentication Service |

---

# 13. Checklist test end-to-end

Chạy theo đúng thứ tự:

```text
[ ] 1. GET /api/v1/health

[ ] 2. Có ACCESS_TOKEN hợp lệ từ Authentication Backend

[ ] 3. POST /api/v1/tests
      → lưu TEST_ID + TEST_CODE

[ ] 4. GET /api/v1/tests/{TEST_ID}

[ ] 5. PATCH /api/v1/tests/{TEST_ID}

[ ] 6. POST /api/v1/tests/{TEST_ID}/questions
      → lưu QUESTION_ID

[ ] 7. POST option sai

[ ] 8. POST option đúng
      → lưu CORRECT_OPTION_ID

[ ] 9. GET /api/v1/tests/{TEST_ID}/questions

[ ] 10. POST /api/v1/tests/{TEST_ID}/publish

[ ] 11. GET /api/v1/public/tests?q=...

[ ] 12. GET /api/v1/public/tests/{TEST_ID}

[ ] 13. GET /api/v1/public/tests/code/{TEST_CODE}

[ ] 14. POST /api/v1/tests/{TEST_ID}/attempts
       → lưu ATTEMPT_ID

[ ] 15. PUT /api/v1/attempts/{ATTEMPT_ID}/answer

[ ] 16. POST /api/v1/attempts/{ATTEMPT_ID}/submit

[ ] 17. GET /api/v1/attempts/{ATTEMPT_ID}/result

[ ] 18. GET review?filter=all

[ ] 19. GET review?filter=correct

[ ] 20. GET review?filter=wrong

[ ] 21. Chạy negative tests

[ ] 22. Test delete ở cuối nếu cần
```

---

# 14. Ghi chú kiến trúc để giải thích khi bảo vệ

- `owner_user_id` và `user_id` lấy từ Access Token, client không được tự gửi user ID.
- Test Backend tự verify JWT và hỏi Authentication Backend `/api/v1/auth/me` để đảm bảo session vẫn active.
- Public Test API không trả field `correct`.
- Một question chỉ có một đáp án đúng.
- Test chỉ hỗ trợ trắc nghiệm trong phiên bản hiện tại.
- Không lưu điểm (`score`); backend lưu `totalQuestions` và `correctCount`, còn `wrongCount = totalQuestions - correctCount`.
- Test đã publish không cho sửa cấu trúc question/option trong v1.
- Mỗi user chỉ có tối đa một attempt `IN_PROGRESS` trên cùng một test tại một thời điểm.
- Retry tạo `attemptNo` mới.
- `is_correct` của câu trả lời chưa được chấm trong lúc user đang làm; backend chấm khi submit/timeout.

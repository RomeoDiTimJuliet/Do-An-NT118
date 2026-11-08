# StudyY – Study Time Tracking & Outside Study Concept Report

**Project:** StudyY – Ứng dụng hỗ trợ học tập nhóm  
**Module:** Study Session / Study Time Tracking / Outside Study  
**Status:** Concept & Architecture Proposal  
**Date:** 2026-11-08

---

## 1. Mục tiêu

Tài liệu này ghi lại concept đã thống nhất cho hệ thống đo thời gian học của StudyY, tập trung vào hai nhóm hoạt động:

1. **Tự học ngoài ứng dụng (Outside Study)**  
   Người dùng học bằng tài nguyên bên ngoài StudyY như đọc sách, nghe giảng, làm bài giấy,... StudyY chỉ đóng vai trò hỗ trợ tập trung bằng cách ghi nhận thời gian khi điện thoại được úp xuống.

2. **Học trong ứng dụng (In-app Study)**  
   Người dùng học trực tiếp thông qua các chức năng của StudyY như Flashcard, Luyện đề, Học nhóm,... Thời gian sử dụng các tính năng này được tự động ghi nhận.

Mục tiêu dài hạn là dùng chung một kiến trúc dữ liệu để:
- hiển thị tổng thời gian học hôm nay trên Main;
- thống kê tổng thời gian học;
- thống kê thời gian theo từng tính năng;
- hỗ trợ thống kê ngày / tuần / tháng;
- mở rộng thêm các loại hoạt động học trong tương lai mà không phải thiết kế lại hệ thống thời gian.

---

## 2. Concept tổng quát

StudyY coi mỗi hoạt động học là một **Study Session**.

Mỗi session có một `activity_type` để xác định người dùng đang học bằng cách nào.

Các type ban đầu:

```text
OUTSIDE_STUDY
FLASHCARD
TEST
GROUP_STUDY
```

Có thể mở rộng sau này:

```text
VIDEO_LESSON
DOCUMENT_STUDY
QUIZ
...
```

Tất cả cùng dùng chung cấu trúc dữ liệu.

```text
                 study_sessions
                        │
                 activity_type
                        │
        ┌───────────────┼───────────────┐
        ↓               ↓               ↓
 OUTSIDE_STUDY      FLASHCARD          TEST ...
        │
        ↓
 study_session_segments
   (úp / nhấc điện thoại)
        │
        └───────────────┬───────────────┘
                        ↓
                Daily aggregation
                        │
             ┌──────────┴──────────┐
             ↓                     ↓
            Main               Statistics
```

---

## 3. Phân biệt “Trong ứng dụng” và “Tự học ngoài app”

### 3.1. Tự học ngoài app

`OUTSIDE_STUDY` đại diện cho việc người dùng học bằng tài nguyên bên ngoài StudyY.

Ví dụ:
- đọc sách;
- nghe giảng;
- làm bài trên giấy;
- học giáo trình;
- học tại lớp;
- tự ôn tập mà không sử dụng chức năng học trực tiếp trong StudyY.

StudyY không biết chính xác người dùng đang học tài liệu gì. Ứng dụng chỉ xác nhận người dùng đang duy trì trạng thái tập trung thông qua việc **úp điện thoại xuống**.

### 3.2. Học trong ứng dụng

Các type như `FLASHCARD`, `TEST`, `GROUP_STUDY` là các hoạt động mà người dùng sử dụng trực tiếp tính năng và tài nguyên của StudyY.

### 3.3. Không cần thêm cột `in_app`

Không nên lưu đồng thời `activity_type` và `in_app` vì `activity_type` đã xác định bản chất hoạt động.

```text
OUTSIDE_STUDY
→ Outside App

FLASHCARD / TEST / GROUP_STUDY
→ In App
```

Việc thêm `in_app = true/false` dễ tạo dữ liệu mâu thuẫn.

---

## 4. Business Rule của tính năng Tự học ngoài app

Tính năng Tự học ngoài app không phải một timer thông thường.

Một session có thể tồn tại lâu hơn tổng thời gian thực sự được ghi nhận.

### 4.1. Quy tắc cốt lõi

**Chỉ tính thời gian khi điện thoại đang úp xuống.**

Ví dụ:

```text
12:00:00  Người dùng bấm "Bắt đầu học ngoài app"
12:00:15  Điện thoại được úp xuống
12:25:15  Người dùng nhấc điện thoại lên
12:30:00  Điện thoại được úp xuống lần nữa
13:00:00  Người dùng nhấc điện thoại lên
13:05:00  Người dùng kết thúc phiên
```

Thời gian được ghi nhận:

```text
12:00:15 → 12:25:15 = 25 phút
12:30:00 → 13:00:00 = 30 phút

Tổng OUTSIDE_STUDY = 55 phút
```

Các khoảng chờ / tạm dừng không được tính vào thời gian học.

---

## 5. State Machine của Outside Study

```text
START SESSION
      │
      ▼
WAITING_FOR_FACE_DOWN
      │
      │ phát hiện điện thoại úp xuống
      ▼
   STUDYING
      │
      │ nhấc điện thoại
      ▼
    PAUSED
      │
      │ úp lại
      ▼
   STUDYING
      │
      │ kết thúc phiên
      ▼
  COMPLETED
```

### WAITING_FOR_FACE_DOWN
- Session đã được tạo.
- Chưa tính thời gian.
- Chờ cảm biến phát hiện điện thoại úp xuống.

### STUDYING
- Điện thoại đang úp.
- Thời gian đang được ghi nhận.

### PAUSED
- Điện thoại không còn úp.
- Session vẫn tồn tại.
- Bộ đếm tạm dừng.

### COMPLETED
- Người dùng kết thúc phiên.
- Không thể tiếp tục ghi nhận thời gian vào session này.

---

## 6. Study Session và Study Session Segment

Đề xuất dùng hai bảng chính.

### 6.1. `study_sessions`

```text
study_sessions
────────────────────────────
id
user_id
activity_type
status
started_at
ended_at
total_active_seconds
created_at
updated_at
```

Ý nghĩa sơ bộ:
- `id`: định danh session.
- `user_id`: người sở hữu session.
- `activity_type`: loại hoạt động học.
- `status`: trạng thái hiện tại.
- `started_at`: thời điểm session được bắt đầu.
- `ended_at`: thời điểm session kết thúc.
- `total_active_seconds`: tổng thời gian học thực sự được ghi nhận.
- `created_at`: thời điểm record được tạo.
- `updated_at`: thời điểm record cập nhật gần nhất.

### 6.2. `study_session_segments`

```text
study_session_segments
────────────────────────────
id
session_id
started_at
ended_at
duration_seconds
trigger_type
```

Một segment đại diện cho một khoảng thời gian học liên tục.

Ví dụ:

```text
Session 81

Segment 1
12:00:15 → 12:25:15
1500 seconds

Segment 2
12:30:00 → 13:00:00
1800 seconds
```

Tổng:

```text
1500 + 1800 = 3300 seconds = 55 phút
```

Segment đặc biệt hữu ích cho `OUTSIDE_STUDY`, vì một session có thể bị pause/resume nhiều lần.

---

## 7. Cách tính thời gian

Không cập nhật database mỗi giây.

### Không nên

```text
00:00:01 → UPDATE DB
00:00:02 → UPDATE DB
00:00:03 → UPDATE DB
...
```

### Nên ghi event chuyển trạng thái

```text
START_SESSION
FACE_DOWN   12:00:15
PICK_UP     12:25:15
FACE_DOWN   12:30:00
PICK_UP     13:00:00
FINISH      13:05:00
```

Android có thể tự render timer realtime trên UI. Backend chỉ cần lưu các mốc thời gian có ý nghĩa nghiệp vụ.

---

## 8. Vai trò của Android Sensor

Backend không thể tự biết điện thoại đang úp hay không.

Android chịu trách nhiệm:

```text
Sensor
  ↓
FaceDownDetector
  ↓
FACE_DOWN / PICK_UP
  ↓
Study Session logic
  ↓
Backend
```

Không nên chỉ dùng điều kiện kiểu `if (z < 0)` vì sensor có thể dao động và khiến trạng thái bật/tắt liên tục.

Nên dùng:
- threshold;
- hysteresis;
- khoảng ổn định trước khi đổi trạng thái.

Ví dụ concept:

```text
z < -0.8g trong khoảng ổn định
→ FACE_DOWN

z > -0.6g
→ PICK_UP
```

Các ngưỡng cụ thể chưa được chốt và cần test trên thiết bị thật.

---

## 9. Android Architecture đề xuất

Không nên đặt toàn bộ timer/sensor trong Fragment.

```text
StudyOutFragment
        │
        ▼
StudyOutViewModel
        │
        ▼
OutsideStudyService
        │
        ├── SensorManager
        ├── FaceDownDetector
        ├── Local session state
        └── Repository
                 │
                 ▼
              Backend
```

Fragment chỉ chịu trách nhiệm hiển thị trạng thái.

Service chịu trách nhiệm:
- theo dõi sensor;
- duy trì session;
- xử lý app xuống background;
- đồng bộ state với backend.

Foreground Service và sensor behavior cần được test trên thiết bị Android thật.

---

## 10. Tổng thời gian trên Main

Main không hiển thị “phiên gần nhất”. Main hiển thị **tổng thời gian học hôm nay**.

Ví dụ trước phiên Outside Study:

```text
Trong app hôm nay = 00:30:00
```

Người dùng vừa kết thúc Outside Study:

```text
Phiên Outside Study vừa kết thúc = 01:12:30
```

Kết quả:

```text
Tổng học hôm nay
= 00:30:00 + 01:12:30
= 01:42:30
```

Ở mức backend tổng quát:

```text
TODAY_TOTAL_STUDY_TIME
=
SUM(total_active_seconds của tất cả activity_type trong ngày)
```

---

## 11. Summary sau khi kết thúc Outside Study

Màn tổng kết có thể hiển thị:

```text
Tổng thời gian
01:42:30

Học ngoài app
01:12:30

Trong ứng dụng
00:30:00
```

Ý nghĩa:
- `Học ngoài app`: tổng thời gian `OUTSIDE_STUDY`.
- `Trong ứng dụng`: tổng thời gian các activity type học trong StudyY.
- `Tổng thời gian`: tổng của hai nhóm trên.

---

## 12. Statistics

Statistics cần hỗ trợ hai lớp số liệu.

### 12.1. Tổng thời gian học

```text
TOTAL_STUDY_TIME
=
OUTSIDE_STUDY
+ FLASHCARD
+ TEST
+ GROUP_STUDY
+ ...
```

### 12.2. Thời gian sử dụng tính năng

Thống kê theo `activity_type`.

```text
Flashcard          53 phút
Luyện đề           38 phút
Học nhóm           32 phút
Tự học ngoài app   72 phút
```

Có thể tổng hợp bằng `GROUP BY activity_type`.

### 12.3. Trong ứng dụng

```text
IN_APP_STUDY_TIME
=
FLASHCARD
+ TEST
+ GROUP_STUDY
+ ...
```

### 12.4. Ngoài ứng dụng

```text
OUTSIDE_STUDY_TIME
=
OUTSIDE_STUDY
```

---

## 13. Không reset dữ liệu theo ngày

Không được xóa hoặc reset dữ liệu session vào 00:00.

Database phải giữ toàn bộ lịch sử.

Main chỉ query dữ liệu theo ngày hiện tại. Sang ngày mới, Main có thể hiển thị:

```text
HỌC TẬP HÔM NAY
00:00:00
```

nhưng dữ liệu hôm qua vẫn tồn tại để phục vụ:
- thống kê ngày;
- trung bình tháng;
- thống kê tuần;
- biểu đồ phân bổ;
- ranking;
- các báo cáo trong tương lai.

---

## 14. Luồng ghi thời gian cho các tính năng

### Flashcard

```text
Mở nội dung học
→ startSession(FLASHCARD)

Rời nội dung học
→ endSession()
```

### Test

```text
Bắt đầu làm bài
→ startSession(TEST)

Nộp bài / kết thúc
→ endSession()
```

### Group Study

```text
Bắt đầu tham gia hoạt động học nhóm
→ startSession(GROUP_STUDY)

Rời hoạt động học nhóm
→ endSession()
```

### Outside Study

```text
Bấm bắt đầu
→ startSession(OUTSIDE_STUDY)

Úp máy
→ startSegment()

Nhấc máy
→ endSegment()

Úp lại
→ startSegment()

Kết thúc
→ endSession()
```

Khác biệt chính:

```text
In-app feature
→ thời gian session thường chính là thời gian active

Outside Study
→ thời gian session không nhất thiết bằng thời gian active
→ chỉ tổng các segment FACE_DOWN mới được tính
```

---

## 15. API concept ban đầu

```text
POST /api/v1/study-sessions/start
POST /api/v1/study-sessions/{id}/pause
POST /api/v1/study-sessions/{id}/resume
POST /api/v1/study-sessions/{id}/end
GET  /api/v1/study-sessions/active
GET  /api/v1/study-sessions/today
```

Sau khi có JWT Authentication, backend nên lấy user hiện tại từ access token thay vì nhận `userId` tùy ý từ Android.

API chi tiết sẽ được chốt sau khi hoàn thành database design và business rules.

---

## 16. Nguyên tắc mở rộng

Kiến trúc không được gắn chặt với Outside Study.

Các activity mới chỉ cần bổ sung type:

```text
OUTSIDE_STUDY
FLASHCARD
TEST
GROUP_STUDY
VIDEO_LESSON
DOCUMENT_STUDY
QUIZ
```

Nhờ vậy:
- Main không cần biết chi tiết từng chức năng;
- Statistics có thể tổng hợp chung;
- không cần tạo hệ thống timer mới cho mỗi feature;
- dễ mở rộng khi StudyY có thêm chức năng học.

---

## 17. Mapping với FE hiện tại

Concept này bám theo các màn FE hiện có:

```text
s02_home_fragment
→ HỌC TẬP HÔM NAY
→ Học ngoài app
→ Thời gian học TB / ngày

s08_studyout_timing_fragment
→ giải thích cách ghi thời gian

s08_studyout_wait_fragment
→ chờ úp điện thoại

s08_studyout_studying_fragment
→ đang ghi nhận

s08_studyout_pause_fragment
→ nhấc điện thoại → tạm dừng

s08_studyout_summary_fragment
→ Tổng thời gian
→ Học ngoài app
→ Trong ứng dụng

s10_statistics_total_time_fragment
→ Tổng thời gian học
→ Thời gian sử dụng tính năng
→ Flashcard / Luyện đề / Học nhóm / Tự học ngoài app
```

Vì vậy không cần thay đổi concept UI lớn. Phần cần triển khai chủ yếu là business logic, sensor, backend session và dữ liệu thật.

---

## 18. Roadmap triển khai đề xuất

```text
1. Chốt business rule
2. Thiết kế study_sessions
3. Thiết kế study_session_segments
4. Cập nhật schema.sql
5. Entity
6. Repository
7. Service
8. Controller
9. Postman test
10. Android Sensor + FaceDownDetector
11. Foreground Service / session state
12. Kết nối API
13. Main daily total
14. Statistics
15. Mở rộng Flashcard / Test / Group Study tracking
```

Không nên bắt đầu từ Main hoặc Statistics trước khi Study Session hoạt động ổn định.

---

## 19. Các điểm chưa chốt

Các nội dung sau cần được quyết định hoặc test khi bắt đầu implementation:
- enum status chính thức của `study_sessions`;
- có lưu `total_active_seconds` hay tính hoàn toàn từ segment;
- trigger type của segment;
- xử lý session bị app crash / mất mạng;
- xử lý session chạy qua 00:00;
- policy khi cùng một user có nhiều thiết bị;
- sensor threshold chính xác;
- khoảng debounce / hysteresis;
- Foreground Service behavior trên Android thật;
- cách đồng bộ event khi offline;
- rule chống duplicate segment / duplicate event;
- API contract cuối cùng.

---

## 20. Kết luận

StudyY sẽ dùng **một hệ thống Study Session thống nhất** cho mọi loại hoạt động học.

`activity_type` là yếu tố chính để phân loại nguồn thời gian.

```text
OUTSIDE_STUDY
→ học bằng tài nguyên bên ngoài ứng dụng
→ chỉ ghi nhận khi điện thoại úp xuống

FLASHCARD / TEST / GROUP_STUDY / ...
→ học thông qua chức năng của StudyY
→ thời gian được tự động ghi nhận
```

Dữ liệu không reset theo ngày.

Main chỉ hiển thị tổng thời gian của ngày hiện tại.

Statistics tổng hợp lịch sử theo ngày, tuần, tháng và theo từng `activity_type`.

Thiết kế này tạo nền tảng chung cho toàn bộ hệ thống đo thời gian học của StudyY và cho phép thêm tính năng mới mà không phải thay đổi kiến trúc cốt lõi.

---

## 21. Backend Architecture Context

Study Time / Outside Study không được triển khai bên trong Authentication Service.

StudyY định hướng backend theo mô hình **nhiều Spring Boot application theo domain lớn (coarse-grained services)**.

Trong giai đoạn hiện tại:

```text
Authentication Service
    └── User / Auth / JWT / Session đăng nhập

Study Service
    └── StudySession / StudyAction / StudyGoal
        └── Outside Study
            ├── study_sessions
            └── study_session_segments
```

Hai service độc lập nhưng liên kết bằng JWT:

```text
Authentication
      │
      │ cấp JWT
      ▼
   Android
      │
      │ Bearer JWT
      ▼
Study Service
      │
      └── lấy userId từ claim sub
```

Study Session thuộc về `user_id`, không thuộc về `auth_session_id`.

Kiến trúc backend tổng thể, service boundaries, database ownership, routing, port convention và roadmap được ghi riêng tại:

```text
docs/STRUCTURE.md
```

Tài liệu Study Time này chỉ tập trung vào business/domain của hệ thống đo thời gian học; `STRUCTURE.md` là nguồn tham chiếu cho kiến trúc backend toàn project.

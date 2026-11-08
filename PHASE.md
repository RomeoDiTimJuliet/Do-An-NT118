# Kế hoạch triển khai dự án

Tài liệu này chuyển đặc tả chức năng hiện có thành các phase triển khai có thể theo dõi. Đây là roadmap đề xuất, không phải danh sách chức năng đã hoàn thành.

## Quy ước trạng thái

- `[x]` Chưa bắt đầu
- `[~]` Đang thực hiện hoặc mới có đặc tả
- `[ ]` Hoàn thành và đã được kiểm thử

## Tổng quan tiến độ

| Phase | Nội dung | Trạng thái |
| --- | --- | :---: |
| 0 | Chốt phạm vi, kiến trúc và tài liệu | `[~]` |
| 0.5 | Web prototype cho UX và luồng MVP | `[~]` |
| 1 | Nền tảng hệ thống, tài khoản và hồ sơ | `[~]` |
| 2 | Phiên học và trạng thái hoạt động | `[ ]` |
| 3 | Flashcard và bài kiểm tra từ flashcard | `[ ]` |
| 4 | Bộ kiểm tra do người dùng tự tạo | `[ ]` |
| 5 | Nhóm học tập và tin nhắn realtime | `[ ]` |
| 6 | Lịch, sự kiện và thông báo | `[ ]` |
| 7 | Cuộc gọi trực tiếp | `[ ]` |
| 8 | Bản đồ, địa điểm và đánh giá | `[ ]` |
| 9 | Thống kê và bảng tổng hợp | `[ ]` |
| 10 | Tích hợp, kiểm thử và phát hành | `[ ]` |

## Phase 0 — Chốt phạm vi, kiến trúc và tài liệu

**Mục tiêu:** biến file đặc tả thành một baseline thống nhất để nhóm có thể chia việc và triển khai.

**Đã có:**

- Danh sách 13 module/API: `UserAPI`, `StudySessionAPI`, `FlashCardAPI`, `TestAPI`, `GroupAPI`, `StudyActionAPI`, `ScheduleAPI`, `RoomCallingAPI`, `MessageAPI`, `MapAPI`, `PlaceReviewAPI`, `StatisticAPI`, `NotifyAPI`.
- Mô tả chức năng backend/frontend ở mức nghiệp vụ.
- README và roadmap triển khai ban đầu.

**Cần chốt thêm:**

- Tên chính thức của sản phẩm và phạm vi MVP.
- Cách cấp token và mô hình phân quyền
- Hợp đồng API: endpoint, request/response, mã lỗi, pagination và versioning.
- Mô hình dữ liệu cho user, group, session, flashcard, bài kiểm tra độc lập, message, event, review và notification.
- Dịch vụ bên ngoài, môi trường chạy và cách quản lý secret/API key.
- Tiêu chí demo cuối cùng của đồ án.

**Tiêu chí hoàn thành:** nhóm duyệt một tài liệu API/data model tối thiểu và chốt được danh sách chức năng bắt buộc của MVP.

## Phase 0.5 — Web prototype cho UX và luồng MVP

**Mục tiêu:** thử nghiệm giao diện và luồng học tập trước khi đầu tư vào Android app và backend.

**Đã có:**

- Web prototype React + TypeScript + Vite + Tailwind CSS trong thư mục `web/`.
- Dashboard minh họa phiên học, tiến độ flashcard, study circle và kế hoạch trong ngày.
- Timer có thể start/pause/reset; flashcard có thể xem đáp án và chuyển thẻ; navigation responsive cho desktop/mobile.
- Dữ liệu mock, không lưu dữ liệu thật và không gọi API.

**Chưa thuộc scope prototype:**

- Đăng nhập, phân quyền, database và access/refresh token.
- Đồng bộ realtime, chat, gọi WebRTC, push notification, bản đồ và import file.
- Triển khai production hoặc thay thế Android app.

**Tiêu chí hoàn thành:** nhóm review UI, chốt luồng MVP và chuyển các component/flow đã duyệt thành yêu cầu cho Android/frontend thật.

## Phase 1 — Nền tảng hệ thống, tài khoản và hồ sơ

**Phạm vi:** `UserAPI`.

**Backend:**

- Tạo tài khoản bằng Google hoặc số điện thoại.
- Đăng nhập và cấp access token/refresh token.
- Xác thực OTP hoặc xác thực qua Google cho các luồng cần thiết.
- Quên mật khẩu, đặt mật khẩu mới, đổi mật khẩu.
- Lấy/chỉnh sửa hồ sơ, lấy thông tin người dùng khác.
- Đăng xuất, thu hồi phiên/token và xóa tài khoản.

**Android:**

- Màn hình đăng ký, đăng nhập, quên mật khẩu và đổi mật khẩu.
- Màn hình hồ sơ cá nhân và hồ sơ người dùng khác.
- Chọn ngôn ngữ hoặc quốc gia hiển thị nếu vẫn nằm trong MVP.

**Tiêu chí hoàn thành:** người dùng mới có thể đăng ký, đăng nhập, duy trì phiên, chỉnh sửa hồ sơ và đăng xuất trên một môi trường backend được cấu hình.

**Phụ thuộc:** Phase 0.

**Tiến độ hiện tại:**

- Đã xong (backend): đăng ký bằng số điện thoại + Google Authenticator (TOTP), kích hoạt tài khoản, đăng nhập, refresh token, đăng xuất, quên mật khẩu bằng TOTP hoặc mã khôi phục, đổi mật khẩu, xem hồ sơ hiện tại, xóa tài khoản, đăng nhập bằng Google (Flow A — ID token) và trang quản trị web.
- Đã triển khai thật: `https://studxy-api.finnvnoi.top` (Spring Boot + PostgreSQL trên VPS, qua Cloudflare Tunnel), tài liệu API tiếng Việt tại [`docs/API.md`](docs/API.md).
- Còn lại: giao diện Android cho chỉnh sửa hồ sơ, tải ảnh đại diện, xóa tài khoản, xem hồ sơ người dùng khác; phần đăng nhập Google trên app đang được hoàn thiện song song.

## Phase 2 — Phiên học và trạng thái hoạt động

**Phạm vi:** `StudySessionAPI`, phần nền của `StudyActionAPI`.

**Backend:**

- Lưu phiên học và các mốc bắt đầu, tạm dừng, tiếp tục, kết thúc.
- Hỗ trợ khôi phục và đồng bộ phiên học.
- Cập nhật heartbeat và trạng thái `STUDYING`, `PAUSED`, `OFFLINE`.
- Cung cấp thời gian học trong ngày hoặc trong một khoảng thời gian.

**Android:**

- Màn hình điều khiển timer phiên học.
- Khôi phục phiên khi ứng dụng bị đóng/mở lại.
- Hiển thị trạng thái và thời gian hoạt động của người dùng.

**Tiêu chí hoàn thành:** phiên học không bị mất khi mất kết nối tạm thời, trạng thái được đồng bộ hợp lý và dữ liệu thời gian có thể dùng cho thống kê.

**Phụ thuộc:** Phase 1.

## Phase 3 — Flashcard và bài kiểm tra từ flashcard

**Phạm vi:** chỉ `FlashCardAPI`.

`FlashCardAPI` quản lý nội dung flashcard và các bài kiểm tra được tạo từ chính dữ liệu flashcard. Các bài kiểm tra này phục vụ việc ghi nhớ và ôn tập, không phải bộ kiểm tra độc lập do người dùng tự soạn trong `TestAPI`.

**Backend:**

- CRUD bộ flashcard, thẻ và thư mục bộ thẻ.
- Nhập `.txt`, `.md`, `.csv`, `.xlsx` theo quy tắc đã thống nhất.
- Tạo bài kiểm tra ôn tập từ một bộ flashcard hoặc một nhóm flashcard.
- Lưu bài kiểm tra flashcard dở dang và trả kết quả khi nộp.
- Cập nhật tiến độ hoàn thành và dữ liệu ôn tập.
- Tìm kiếm, lọc và sắp xếp theo tên hoặc thời gian tạo.

**Android:**

- Tạo/sửa/xóa bộ thẻ, thẻ và thư mục.
- Nhập nhiều thẻ hoặc nhập thủ công.
- Tạo và làm bài kiểm tra ôn tập từ bộ/nhóm flashcard.
- Làm tiếp hoặc nộp bài kiểm tra flashcard và xem kết quả.
- Xem tiến độ của từng bộ thẻ.

**Tiêu chí hoàn thành:** người dùng tạo hoặc nhập được một bộ flashcard, tạo bài kiểm tra từ dữ liệu flashcard, thoát giữa chừng, làm tiếp và nhận được tiến độ ôn tập cập nhật chính xác.

**Phụ thuộc:** Phase 1. Dữ liệu thống kê chi tiết sẽ được hoàn thiện ở Phase 9.

## Phase 4 — Bộ kiểm tra do người dùng tự tạo

**Phạm vi:** chỉ `TestAPI`.

`TestAPI` là chức năng tạo và làm bộ kiểm tra độc lập và chỉnh quyền riêng tư của bộ. Người dùng tự soạn nội dung kiểm tra và câu hỏi trắc nghiệm hoặc tự luận, Chia sẻ với các người dùng khác qua đường liên kết hoặc tìm kiếm dựa trên tên hoặc mã định danh.

**Backend:**

- Tạo bộ kiểm tra mới, sinh mã định danh và lưu thông tin bộ kiểm tra.
- Chỉnh sửa thông tin của bộ kiểm tra do người dùng tạo.
- Tạo, sửa và xóa câu hỏi trắc nghiệm hoặc câu hỏi tự luận.
- Nhận bài nộp và lưu đáp án của người làm bài.
- Chia sẻ bộ kiểm tra tới các người dùng khác.
- Chấm câu hỏi trắc nghiệm, tổng hợp số câu đúng/sai và lưu kết quả; câu tự luận cần có trạng thái chờ chấm hoặc kết quả do người tạo bài chấm.
- Trả dữ liệu để người dùng xem kết quả, xem lại bài đã làm hoặc làm lại bài.
- Cho phép lọc/xem riêng các câu đúng và các câu sai.

**Android:**

- Tạo và chỉnh sửa thông tin bộ kiểm tra độc lập.
- Thêm, sửa và xóa câu hỏi trắc nghiệm hoặc tự luận.
- Chia sẻ bộ kiểm tra
- Làm bài và nộp bài kiểm tra.
- Hiển thị số câu đúng/sai và kết quả chấm bài.
- Xem lại bài, làm lại bài và xem riêng các câu đúng hoặc sai.

**Tiêu chí hoàn thành:** người dùng có thể tự tạo một bộ kiểm tra độc lập với câu hỏi trắc nghiệm/tự luận, người khác có thể làm và nộp bài, hệ thống lưu kết quả và hỗ trợ xem lại hoặc làm lại bài.

**Phụ thuộc:** Phase 1. Thống kê kết quả bộ kiểm tra sẽ được hoàn thiện ở Phase 9.

## Phase 5 — Nhóm học tập và tin nhắn realtime

**Phạm vi:** `GroupAPI`, `StudyActionAPI`, `MessageAPI`.

**Backend:**

- Tạo nhóm thường hoặc nhóm có camera.
- Chỉnh sửa thông tin, phân quyền chủ nhóm/thành viên.
- Tìm kiếm, sắp xếp, tham gia, rời nhóm và chia sẻ liên kết.
- Xóa thành viên, quản lý blacklist và phát sự kiện cập nhật.
- Tạo conversation tương ứng với nhóm.
- Gửi/lấy lịch sử tin nhắn, trả lời, sửa, thu hồi/xóa mềm và đính kèm file/media.
- Đồng bộ trạng thái `SENT`, `DELIVERED`, `READ` và sự kiện realtime.

**Android:**

- Danh sách nhóm, màn hình chi tiết nhóm và danh sách thành viên.
- Danh sách conversation và màn hình chat.
- Hiển thị trạng thái thành viên, thông báo nhóm và cập nhật realtime.

**Tiêu chí hoàn thành:** hai thiết bị có thể tham gia cùng một nhóm, nhìn thấy trạng thái cập nhật, gửi tin nhắn và nhận các thay đổi mà không cần tải lại thủ công.

**Phụ thuộc:** Phase 1 và hạ tầng WebSocket/realtime được chốt ở Phase 0.

## Phase 6 — Lịch, sự kiện và thông báo

**Phạm vi:** `ScheduleAPI`, `NotifyAPI`.

**Backend:**

- Nhập lịch `.ics` do người dùng cung cấp và xuất lịch người dùng thành `.ics`.
- Tạo sự kiện có tên và thời gian; lặp theo các ngày được chọn hoặc tất cả các ngày tiếp theo tính từ ngày được chọn.
- Sửa và xóa sự kiện.
- Trả về lịch cơ bản cùng các sự kiện của người dùng.
- Tạo và gửi nhắc lịch, thông báo tin nhắn, cuộc gọi và thay đổi hoạt động.

**Android:**

- Hiển thị lịch hiện tại.
- Nhập, chia sẻ hoặc tải xuống lịch; tạo sự kiện có tên và thời gian; sửa/xóa sự kiện và cấu hình ngày lặp.
- Nhận và điều hướng từ push notification.

**Tiêu chí hoàn thành:** sự kiện có thể được tạo và hiển thị đúng thời gian, sự kiện lặp không bị nhân đôi ngoài ý muốn, và thông báo dẫn người dùng đến đúng nội dung.

**Phụ thuộc:** Phase 1; `NotifyAPI` phụ thuộc thêm vào các sự kiện từ Phase 5 và Phase 7.

## Phase 7 — Cuộc gọi trực tiếp

**Phạm vi:** `RoomCallingAPI`.

**Backend/realtime:**

- Signaling qua WebSocket.
- Kết nối WebRTC/LiveKit cho media thực tế.
- Đồng bộ trạng thái camera, micro, loa và chia sẻ màn hình.
- Phát `networkQuality`, `connectionState` và trạng thái người tham gia.

**Android:**

- Tham gia/rời cuộc gọi.
- Bật/tắt camera, micro, loa và chia sẻ màn hình.
- Hiển thị chất lượng mạng, trạng thái kết nối và danh sách người tham gia.
- Ghim người dùng/video hoặc nội dung chia sẻ; hỗ trợ nhãn dán nếu còn trong phạm vi MVP.

**Tiêu chí hoàn thành:** ít nhất hai thiết bị có thể tham gia và rời cùng một phòng, truyền được audio/video, thay đổi thiết bị được đồng bộ và xử lý được mất kết nối cơ bản.

**Phụ thuộc:** Phase 1 và Phase 5. Đây là phase có rủi ro kỹ thuật cao, nên làm prototype sớm.

## Phase 8 — Bản đồ, địa điểm và đánh giá

**Phạm vi:** `MapAPI`, `PlaceReviewAPI`.

**Backend/Android:**

- Hiển thị bản đồ, marker và khu vực bằng MapBox.
- Kiểm tra quyền GPS, lấy vị trí và tìm địa điểm trong bán kính/khu vực.
- Lưu, thích và xóa địa điểm.
- Mở Google Maps để xem chi tiết hoặc chỉ đường.
- Xem đánh giá nội bộ và deep link sang Google Maps để viết đánh giá.
- Tính điểm trung bình và phân loại địa điểm từ đánh giá nội bộ.

**Tiêu chí hoàn thành:** người dùng tìm được địa điểm gần vị trí hợp lệ, lưu/xóa được địa điểm và xem được đánh giá mà không làm lộ dữ liệu vị trí ngoài phạm vi cho phép.

**Phụ thuộc:** Phase 1 và API key/quyền truy cập MapBox, Google Map.

## Phase 9 — Thống kê và bảng tổng hợp

**Phạm vi:** `StatisticAPI`.

**Backend:**

- Tổng hợp mốc thời gian phiên học.
- So sánh hôm nay với các ngày trước.
- So sánh người dùng trong nhóm hoặc toàn hệ thống theo quyền được phép.
- Tổng hợp thời gian, số lần ôn tập và tiến trình từng bộ flashcard từ `FlashCardAPI`.
- Tổng hợp thời gian làm bài, số câu đúng, số câu sai và tỉ lệ đúng/sai của từng bộ kiểm tra độc lập từ `TestAPI`.

**Android:**

- Bảng thống kê học tập.
- So sánh thời gian học theo ngày.
- Thống kê thành viên và thống kê từng bộ flashcard.
- Xem riêng thống kê thời gian làm bài, số câu đúng/sai và tỉ lệ đúng/sai của từng bộ kiểm tra độc lập.

**Tiêu chí hoàn thành:** số liệu trên màn hình khớp với dữ liệu phiên học, ôn tập flashcard và kết quả bộ kiểm tra độc lập; thống kê của `FlashCardAPI` và `TestAPI` được trình bày, lưu trữ và tính toán tách biệt.

**Phụ thuộc:** Phase 2, Phase 3, Phase 4 và Phase 5.

## Phase 10 — Tích hợp, kiểm thử và phát hành

**Kiểm thử cần có:**

- Unit test cho xử lý phiên học, tiến độ flashcard, chấm bộ kiểm tra độc lập, quyền nhóm và tính thống kê.
- API/integration test cho xác thực, refresh token, WebSocket và notification event.
- UI test riêng cho luồng flashcard và luồng tạo/làm bộ kiểm tra độc lập trên Android.
- Kiểm thử import `.txt`, `.md`, `.csv` và `.xlsx` theo định dạng đã đặc tả.
- Kiểm thử mất mạng, khôi phục phiên, duplicate event và đăng nhập trên nhiều thiết bị.
- Kiểm tra quyền camera, micro, GPS, notification và file/media.
- Kiểm tra không commit API key, token, mật khẩu hoặc private URL.

**Đóng gói:**

- Bổ sung cấu hình build debug/release.
- Viết hướng dẫn setup backend, Android và dịch vụ bên ngoài.
- Tạo dữ liệu demo và tài khoản test.
- Ghi lại giới hạn còn tồn tại trong bản demo.

**Tiêu chí hoàn thành:** nhóm có một bản demo cài được, luồng MVP chạy xuyên suốt từ đăng nhập đến học nhóm/ôn tập, các lỗi nghiêm trọng đã được ghi nhận hoặc xử lý, và README có lệnh chạy đúng với source code thực tế.

**Phụ thuộc:** tất cả phase trước.

## Thứ tự ưu tiên MVP đề xuất

Nếu thời gian có hạn, nên ưu tiên một luồng có thể demo hoàn chỉnh:

1. Phase 0: chốt API, data model và môi trường.
2. Phase 1: đăng nhập và hồ sơ.
3. Phase 2: phiên học.
4. Phase 3: flashcard và bài kiểm tra ôn tập từ flashcard.
5. Phase 4: tạo và làm bộ kiểm tra độc lập.
6. Phase 5: nhóm và chat cơ bản.
7. Phase 10: kiểm thử và đóng gói demo.

`ScheduleAPI`, `NotifyAPI`, `RoomCallingAPI`, `MapAPI`, `PlaceReviewAPI` và `StatisticAPI` có thể làm tiếp sau MVP, trừ khi đề bài bắt buộc phải trình diễn các chức năng này.

## Checklist cập nhật phase

Khi chuyển một hạng mục sang `[x]`, cần kiểm tra đủ:

- Có source code tương ứng ở đúng module.
- Có API contract hoặc tài liệu cách sử dụng.
- Có test hoặc kịch bản kiểm thử thủ công đã chạy.
- Có xử lý lỗi và trạng thái mất mạng phù hợp.
- Có cập nhật README nếu cách setup/chạy đã thay đổi.
- Có ghi rõ giới hạn còn lại nếu chức năng chưa hoàn chỉnh toàn bộ.

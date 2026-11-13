# TÀI LIỆU ĐẶC TẢ TÍNH NĂNG: MỤC TIÊU HỌC TẬP (LEARNING GOALS)
> **Dự án:** StudyY  
> **Module:** Quản lý Mục tiêu Học tập (Goal Management)  
> **Thành phần giao diện:** Bottom Sheet / Mục tiêu học tập hàng ngày  

---

## 1. Tổng quan giao diện & Chức năng chính

### 1.1. Mục đích
Tài liệu này bổ sung và đặc tả chi tiết các chức năng cụ thể cho module **Mục tiêu học tập** trong dự án StudyY. Tính năng cho phép người dùng chủ động thiết lập số giờ học tập mà bản thân muốn đạt được trong một ngày, đồng thời quản lý các nhiệm vụ/sự kiện gắn liền với mục tiêu đó.

### 1.2. Giao diện trực quan (UI Wireframe & Mockup)
Giao diện được hiển thị dưới dạng **Bottom Sheet** bật lên từ Trang chủ StudyY khi người dùng thao tác vào mục tiêu học tập.

#### A. Bản vẽ giao diện dạng Text/Markdown (ASCII Wireframe)
```text
╭──────────────────────────────────────────────────────────────╮
│  9:41                                                  📶 🔋 │
│                                                              │
│  Trang chủ StudyY                                     [ĐN]   │
│  Chào buổi sáng, Nguyên!                                     │
│                                                              │
│  ┌────────────────────────────────────────────────────────┐  │
│  │ # Bottom Sheet / Mục tiêu học tập                      │  │
│╭─┴────────────────────────────────────────────────────────┴─╮│
││                            ════                            ││
││  Mục tiêu học tập hàng ngày                                ││
││  Điều chỉnh số giờ và mục tiêu bạn muốn thực hiện.         ││
││                                                            ││
││  ┌──────────────────────────────────────────────────────┐  ││
││  │             [ TUẦN 2 - THÁNG 10 / 2026 ]             │  ││
││  │                                                      │  ││
││  │     ┌───────────────────┬───────────────────┐        │  ││
││  │     │     Hàng ngày     │     Hàng tuần     │        │  ││
││  │     └───────────────────┴───────────────────┘        │  ││
││  │                                                      │  ││
││  │   [ T2 ]  [ T3 ]  [ T4 ]  [■ T5 ■]  [ T6 ]  ( T7 )  ( CN )││
││  │   (đã có) (đã có) (đã có) (chọn)   (đã có)  (trống) (trống)││
││  └──────────────────────────────────────────────────────┘  ││
││                                                            ││
││  Thời gian mục tiêu trong ngày                             ││
││  ┌──────────────────────────────────────────────────────┐  ││
││  │  ┌───┐                                        ┌───┐  │  ││
││  │  │ − │             02 giờ 00 phút             │ + │  │  ││
││  │  └───┘                                        └───┘  │  ││
││  └──────────────────────────────────────────────────────┘  ││
││                                                            ││
││  ( 1 giờ )  [■ 2 giờ ■]  ( 3 giờ )  ( 4 giờ )  ( 5 giờ )  ( 6 giờ ) ││
││                                                            ││
││  Cho phép lặp lại trong ngày  (?)                  [ ●══ ] ││
││                                                   (BẬT/ON) ││
││                                                            ││
││  Danh sách mục tiêu                                        ││
││  ┌──────────────────────────────────────────────────────┐  ││
││  │                                                      │  ││
││  │                         🎯                           │  ││
││  │        Hiện tại chưa có mục tiêu trong ngày          │  ││
││  │                                                      │  ││
││  └──────────────────────────────────────────────────────┘  ││
││                                                            ││
││                                        (( Lưu ))    (( + ))││
││                                        [Xanh lá]   [Xanh d]││
│╰────────────────────────────────────────────────────────────╯│
╰──────────────────────────────────────────────────────────────╯
```

---

## 2. Cơ chế Thông báo & Lặp lại mục tiêu trong ngày

### 2.1. Nút bật/tắt: "Cho phép lặp lại trong ngày"
Nằm ở phần cài đặt nâng cao với nút gạt (toggle switch) kèm biểu tượng trợ giúp `(?)`.

* **Lý do thiết kế:** Đáp ứng linh hoạt hai nhu cầu học tập thực tế của người dùng:
  1. Người dùng chỉ muốn hoàn thành một mục tiêu duy nhất trong ngày và nhận thông báo 1 lần khi đạt mốc.
  2. Người dùng muốn học nhiều phiên (chu kỳ) trong một ngày, cần thông báo chuông nhắc mỗi khi hoàn thành xong một chu kỳ mục tiêu đã đặt ra để tiếp tục chu kỳ mới.

### 2.2. Bảng cơ chế hoạt động chi tiết

| Trạng thái | Hành vi thông báo | Cơ chế lưu & Đặt lại thời gian còn lại (Reset) |
| :--- | :--- | :--- |
| **BẬT (ON)** | Phát thông báo kèm **âm thanh / chuông nhạc** mỗi khi người dùng tích lũy đủ thời gian mục tiêu đề ra. | • **Đã hoàn thành mục tiêu:** Khi người dùng thoát ứng dụng, số giờ mục tiêu còn lại sẽ được **tự động đặt lại (reset)** về đúng số thời gian mục tiêu ban đầu đã cấu hình (sẵn sàng cho đợt học tiếp theo trong ngày).<br>• **Chưa hoàn thành mục tiêu:** Nếu thoát ứng dụng giữa chừng, số giờ mục tiêu còn lại **vẫn được giữ nguyên** cho đến khi người dùng quay lại học tiếp. |
| **TẮT (OFF)**<br>*(Mặc định)* | Chỉ gửi **duy nhất 1 thông báo** khi số giờ tích lũy đạt đúng số giờ mục tiêu đề ra trong ngày hôm đó. | Số giờ mục tiêu còn lại luôn được **giữ nguyên không thay đổi**, không tự động đặt lại sau khi thoát ứng dụng. |

---

## 3. Đặc tả chi tiết các thành phần giao diện (UI Controls)

Các nhóm điều khiển được phân bổ từ trên xuống dưới theo thứ tự xuất hiện trên màn hình:

```
┌────────────────────────────────────────────────────────┐
│  [Nhóm 1] Điều hướng tuần & Chọn thứ (Nút #1, #2, #3)  │
├────────────────────────────────────────────────────────┤
│  [Nhóm 2] Cấu hình thời gian mục tiêu (Nút #4, #5)     │
├────────────────────────────────────────────────────────┤
│  [Nhóm 3] Cài đặt lặp lại trong ngày (Nút #6)          │
├────────────────────────────────────────────────────────┤
│  [Nhóm 4] Danh sách mục tiêu / Nhiệm vụ sự kiện        │
├────────────────────────────────────────────────────────┤
│  [Nhóm 5] Nhóm nút hành động chính (Lưu & Thêm mới)    │
└────────────────────────────────────────────────────────┘
```

---

### [Nhóm 1] Điều hướng & Lựa chọn thời gian học tập

#### Nút #1: Điều hướng tuần trong tháng (`TUẦN X - THÁNG Y / ZZZZ`)
* **Thao tác:** Cho phép chuyển đổi linh hoạt giữa các tuần bằng cử chỉ **vuốt (swipe) sang trái hoặc sang phải** trên toàn bộ vùng container chứa các nút `#1`, `#2` và `#3`.
* **Quy tắc chuyển tháng:**
  * Khi đang ở **Tuần 4** của một tháng, nếu tiếp tục vuốt sang phải, hệ thống sẽ tự động chuyển sang **Tuần 1 của tháng kế tiếp**.
* **Quy tắc chặn quá khứ:**
  * Khi đang ở **tuần hiện tại của tháng hiện tại**, người dùng **không thể vuốt sang trái** để xem các tuần trước.
  * Trong tuần hiện tại, tất cả các ngày nằm trước ngày hiện tại (các ngày trong quá khứ) sẽ **bị vô hiệu hóa, bôi xám và không thể nhấn chọn**.
  * *Lý do:* Ứng dụng không hỗ trợ thiết lập mục tiêu cho những ngày đã qua trong quá khứ.

#### Nút #2: Chế độ áp dụng mục tiêu (`Hàng ngày` | `Hàng tuần`)
Cho phép người dùng chọn phạm vi áp dụng của thời gian mục tiêu:
* **Hàng ngày:** Thời gian mục tiêu thiết lập sẽ được cố định vĩnh viễn cho tất cả các ngày mà không thay đổi.
* **Hàng tuần:** Thời gian mục tiêu của thứ/ngày được chọn sẽ được tự động lặp lại vào đúng thứ đó ở các tuần tiếp theo.

#### Nút #3: Bộ chọn ngày trong tuần (`T2` → `CN`)
Cho phép chọn một ngày bất kỳ trong tuần để cấu hình thời gian mục tiêu:
* **Quy tắc trạng thái hiển thị (Color States):**
  * **Trạng thái chưa có mục tiêu (Unset):** Ô hiển thị **màu xám** (chỉ xuất hiện khi ngày đó hoàn toàn chưa có bất kỳ điều chỉnh nào, ví dụ: chưa chỉnh số giờ mục tiêu hoặc chưa tạo/xóa sự kiện mục tiêu).
  * **Trạng thái đã có mục tiêu:** Ô hiển thị **nền xám trắng với chữ xanh đậm**.
  * **Trạng thái đang được chọn (Active/Focused):** Ô hiển thị nổi bật với **nền xanh đậm và chữ trắng** (ví dụ: ô `T5` trên giao diện mẫu).
* **Giá trị mặc định ban đầu:** Khi người dùng lần đầu nhấn vào một ngày chưa từng có thời gian mục tiêu trước đó, hệ thống sẽ tự động gán giá trị mặc định là **2 giờ**.

---

### [Nhóm 2] Cấu hình số giờ mục tiêu trong ngày

#### Nút #4: Bộ điều chỉnh thời gian mục tiêu
* **Hiển thị:** Định dạng trực quan `XX giờ YY phút` (mặc định khởi tạo: `02 giờ 00 phút`).
* **Nút trừ `[-]`:** Giảm thời gian mục tiêu.
* **Nút cộng `[+]`:** Mỗi lần bấm sẽ **cộng thêm 1 giờ**.
* **Tùy chỉnh linh hoạt:** Người dùng có thể **chạm trực tiếp vào đồng hồ số hiển thị** để tự nhập hoặc điều chỉnh chi tiết số giờ, số phút theo ý muốn.

#### Nút #5: Thanh gợi ý thời gian nhanh (Quick Chips)
* Cung cấp các mốc thời gian định sẵn: `1 giờ`, `2 giờ`, `3 giờ`, `4 giờ`, `5 giờ`, `6 giờ`.
* **Mục đích:** Hỗ trợ người dùng chọn nhanh chỉ với một chạm (không bắt buộc). Chip đang được kích hoạt sẽ hiển thị nền xanh đậm cùng chữ trắng.

---

### [Nhóm 3] Cài đặt nâng cao

#### Nút #6: Công tắc lặp lại trong ngày
* *Đã được đặc tả chi tiết tại [Mục 2](#2-cơ-chế-thông-báo--lặp-lại-mục-tiêu-trong-ngày).*
* Kiểm soát việc reset mục tiêu còn lại và phát chuông nhạc thông báo sau mỗi chu kỳ hoàn thành.
* Nhạc chuông sẽ được tùy chỉnh nằm trong màn hình của chức năng thông báo.

---

### [Nhóm 4] Danh sách mục tiêu (Task & Event Management)

* **Nguồn dữ liệu & Tích hợp:** Danh sách sẽ tự động lấy và hiển thị các sự kiện/nhiệm vụ mục tiêu đã được tạo từ phân hệ **Lịch (Calendar)** sang màn hình này.
* **Mục đích:** Giúp người dùng dễ dàng quản lý tập trung các công việc, nhiệm vụ cụ thể gắn liền với số giờ mục tiêu học tập đã đề ra trong ngày.
* **Trạng thái trống (Empty State):** Khi ngày được chọn chưa có sự kiện nào, giao diện hiển thị biểu tượng bia ngắm (Target icon) kèm thông báo: *"Hiện tại chưa có mục tiêu trong ngày"*.
* **Cơ chế đồng bộ hai chiều (Two-way Synchronization):**
  * Mọi thao tác **Thêm / Sửa / Xóa** nhiệm vụ, sự kiện thực hiện tại danh sách này sẽ được **đồng bộ tự động ngay lập tức** sang chức năng chính khác (chức năng Sự kiện/Lịch) và ngược lại.
* **Thao tác cử chỉ (Swipe Gestures trên từng mục nhiệm vụ):**
  * **Vuốt sang trái (Swipe Left):** Mở màn hình/hộp thoại để **chỉnh sửa** thông tin nhiệm vụ/sự kiện.
  * **Vuốt sang phải (Swipe Right):** Thực hiện **xóa** nhiệm vụ/sự kiện khỏi danh sách.

---

### [Nhóm 5] Nhóm nút hành động chính (Action Buttons)

* **Nút Lưu (Nút tròn màu xanh ngọc/xanh lá - "Lưu"):**
  * Lưu lại toàn bộ các cấu hình thời gian mục tiêu cùng các sự kiện/nhiệm vụ đã được thêm hoặc thay đổi trong ngày được chọn.
* **Nút Thêm mới `[+]` (Nút FAB tròn màu xanh dương):**
  * Mở giao diện tạo mới nhanh một nhiệm vụ/sự kiện mục tiêu cho ngày đang được chọn.

---

## 4. Tóm tắt quy tắc nghiệp vụ quan trọng (Business Rules Summary)

> [!IMPORTANT]
> 1. **Giá trị khởi tạo mặc định:** Luôn là **0 giờ** cho bất kỳ ngày nào mới được người dùng chọn lần đầu tiên mà chưa có mục tiêu trước đó.
> 2. **Ràng buộc quá khứ:** Tuyệt đối không cho phép vuốt về quá khứ hoặc chọn các ngày đã qua để thiết lập mục tiêu học tập.
> 3. **Quy tắc màu sắc ô ngày (Nút #3):** Chỉ hiển thị màu xám khi ngày đó hoàn toàn không có bất kỳ điều chỉnh nào từ người dùng (không có thời gian mục tiêu và không có sự kiện mục tiêu).
> 4. **Tính nhất quán dữ liệu:** Mọi cập nhật (Thêm/Sửa/Xóa) của danh sách mục tiêu đều phải đảm bảo tính toàn vẹn và đồng bộ hai chiều với module Sự kiện.

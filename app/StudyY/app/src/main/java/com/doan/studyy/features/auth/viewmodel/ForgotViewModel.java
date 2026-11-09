package com.doan.studyy.features.auth.viewmodel;



public class ForgotViewModel extends AuthViewModel {

    // Khởi tạo ForgotViewModel
    public ForgotViewModel() {
        super();
    }

    // Kiểm tra định dạng tài khoản (SĐT Việt Nam hoặc Gmail) và gửi mã nếu hợp lệ
    public void validateAccount(String input) {
        boolean isValid = validateUsername(input);
        if (isValid) {
            sendResetCodeWithRepository(input.trim());
        }
    }

    // Gọi xuống Repository để kiểm tra đúng gmail và số điện thoại hay ko
    private void sendResetCodeWithRepository(String account) {
        // TODO: Gọi xuống repository khi có file repository
    }
}

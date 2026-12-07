package com.doan.studyy.features.statistics.ui;

import android.os.Bundle;
import android.view.View;

import androidx.activity.OnBackPressedCallback;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.navigation.NavController;
import androidx.navigation.fragment.NavHostFragment;

import com.doan.studyy.R;
import com.doan.studyy.core.base.BaseScreenFragment;
import com.doan.studyy.core.navigation.NavRoutes;

/**
 * Cha chung của các màn thống kê. Từ bất kỳ tab thống kê nào, Back (nút hoặc cử chỉ) về thẳng
 * Trang chủ thay vì lần ngược qua từng tab đã bấm.
 */
public abstract class StatisticsFragment extends BaseScreenFragment {

    public StatisticsFragment() {
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        NavController controller = NavHostFragment.findNavController(this);

        // Đặt sau super: registry khai báo btn_back là "navigate" nên super gắn listener đẩy
        // thêm một màn lên back stack; ở đây thay bằng thoát thẳng về Trang chủ.
        View btnBack = view.findViewById(R.id.btn_back);
        if (btnBack != null) {
            btnBack.setOnClickListener(v -> backToHome(controller));
        }

        requireActivity().getOnBackPressedDispatcher().addCallback(
                getViewLifecycleOwner(),
                new OnBackPressedCallback(true) {
                    @Override
                    public void handleOnBackPressed() {
                        backToHome(controller);
                    }
                });
    }

    private static void backToHome(@NonNull NavController controller) {
        // Bỏ mọi màn đang nằm trên Trang chủ (các tab thống kê, "Xem tất cả"...). Nếu Trang chủ
        // không còn trong back stack (mở app thẳng vào đây) thì vào lại như bấm tab.
        if (!controller.popBackStack(R.id.cl_home_root, false)) {
            NavRoutes.navigateToTab(controller, R.id.cl_home_root);
        }
    }
}

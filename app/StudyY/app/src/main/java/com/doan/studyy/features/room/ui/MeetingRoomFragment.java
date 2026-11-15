package com.doan.studyy.features.room.ui;

import android.os.Bundle;
import android.view.View;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.doan.studyy.core.base.BaseScreenFragment;
import com.doan.studyy.databinding.S12MeetingRoomFragmentBinding;

/**
 * Màn hình "Phòng gọi" (module 12).
 *
 * <p>Chỉ hiển thị layout và nối route khai báo trong
 * {@code assets/screen_registry.json} — chưa có API backend nên dữ liệu là
 * mẫu tĩnh. Khi module được làm thật, thay phần thân bằng ViewModel và gọi
 * repository tương ứng.
 */
public final class MeetingRoomFragment extends BaseScreenFragment {

    private S12MeetingRoomFragmentBinding binding;

    public MeetingRoomFragment() {
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        binding = S12MeetingRoomFragmentBinding.bind(view);
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}

package com.doan.studyy.features.home.ui;

import android.os.Bundle;
import android.view.View;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.doan.studyy.core.base.BaseScreenFragment;
import com.doan.studyy.features.mission.ui.GoalsSheetFragment;

/**
 * Màn hình "Xem tất cả" — danh sách đầy đủ tiện ích học tập của Trang chủ.
 *
 * <h3>Vì sao không kế thừa {@link HomeFragment}</h3>
 * <p>Trước đây lớp này {@code extends HomeFragment}. Nhưng {@code HomeFragment}
 * gắn cứng layout của Trang chủ qua
 * {@code S02HomeFragmentBinding.bind(view)} trong {@code onViewCreated}. Lớp
 * con gọi {@code super.onViewCreated(...)} nên nó chạy binding đó trên layout
 * của **màn "Xem tất cả"** — layout không có {@code btn_home_avatar} — và ném:
 * <pre>
 * NullPointerException: Missing required view with ID:
 *     com.doan.studyy:id/btn_home_avatar
 *     at S02HomeFragmentBinding.bind(S02HomeFragmentBinding.java:283)
 *     at HomeFragment.onViewCreated(HomeFragment.java:27)
 *     at AllFragment.onViewCreated(AllFragment.java:23)
 * </pre>
 * <p>App chết ngay khi bấm "Xem tất cả".
 *
 * <p>Hai màn không chia sẻ hành vi nào: Home có timer/thống kê và thẻ "Sắp
 * diễn ra", còn màn này chỉ là danh sách tĩnh các lối tắt. Kế thừa chỉ mang
 * theo binding sai, nên lớp này kế thừa {@link BaseScreenFragment} trực tiếp —
 * nó tự inflate layout theo {@code screen_registry.json} và tự gắn route theo
 * danh sách nút trong layout.
 */
public final class AllFragment extends BaseScreenFragment {

    public AllFragment() {
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        // BaseScreenFragment đã inflate layout và gắn route; riêng "Mục tiêu" mở ngăn kéo.
        View goals = view.findViewById(com.doan.studyy.R.id.btn_home_goals);
        if (goals != null) {
            goals.setOnClickListener(v -> GoalsSheetFragment.show(this));
        }
    }
}
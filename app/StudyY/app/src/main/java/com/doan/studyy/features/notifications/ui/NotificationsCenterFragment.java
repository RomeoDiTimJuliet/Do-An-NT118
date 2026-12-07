package com.doan.studyy.features.notifications.ui;

import android.os.Bundle;
import android.view.View;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import androidx.navigation.fragment.NavHostFragment;

import com.doan.studyy.R;
import com.doan.studyy.core.base.BaseScreenFragment;
import com.doan.studyy.features.group.ui.GroupDeepLink;
import com.doan.studyy.features.notifications.data.NotificationHistory;
import com.doan.studyy.features.notifications.tracking.GroupNotificationHandler;
import com.doan.studyy.databinding.S13NotificationsCenterFragmentBinding;

/**
 * Màn hình "Trung tâm thông báo" (module 13): liệt kê thông báo nhóm (phòng họp đang có người,
 * tin nhắn mới) đã nhận trên máy này. Phòng hết người hoặc tin bị thu hồi thì biến mất khỏi
 * danh sách. Bấm vào một mục để mở thẳng chi tiết nhóm hoặc tin nhắn nhóm.
 */
public final class NotificationsCenterFragment extends BaseScreenFragment {

    private S13NotificationsCenterFragmentBinding binding;

    public NotificationsCenterFragment() {
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        binding = S13NotificationsCenterFragmentBinding.bind(view);
    }

    @Override
    public void onResume() {
        super.onResume();
        render();
    }

    private void render() {
        if (binding == null) {
            return;
        }
        android.widget.LinearLayout list = binding.llNotificationsList;
        list.removeAllViews();
        java.util.List<NotificationHistory.Entry> entries = NotificationHistory.all(requireContext());
        if (entries.isEmpty()) {
            list.addView(binding.tvNotificationsEmpty);
            binding.tvNotificationsEmpty.setVisibility(View.VISIBLE);
            return;
        }
        android.view.LayoutInflater inflater = android.view.LayoutInflater.from(requireContext());
        java.text.DateFormat time = android.text.format.DateFormat.getTimeFormat(requireContext());
        for (NotificationHistory.Entry entry : entries) {
            View row = inflater.inflate(R.layout.s13_notification_item, list, false);
            ((android.widget.TextView) row.findViewById(R.id.tv_notification_item_title)).setText(entry.title);
            ((android.widget.TextView) row.findViewById(R.id.tv_notification_item_body)).setText(entry.body);
            ((android.widget.TextView) row.findViewById(R.id.tv_notification_item_time))
                    .setText(time.format(new java.util.Date(entry.timeMillis)));
            row.setOnClickListener(v -> GroupDeepLink.open(
                    requireContext(),
                    NavHostFragment.findNavController(this),
                    entry.groupId,
                    isMessage(entry)));
            list.addView(row);
        }
    }

    private static boolean isMessage(@NonNull NotificationHistory.Entry entry) {
        return GroupNotificationHandler.KIND_MESSAGE.equals(entry.kind);
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}

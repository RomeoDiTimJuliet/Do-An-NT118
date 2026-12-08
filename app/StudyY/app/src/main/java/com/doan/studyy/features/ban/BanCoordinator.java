package com.doan.studyy.features.ban;

import android.os.Handler;
import android.os.Looper;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.navigation.NavController;
import androidx.navigation.NavOptions;

import com.doan.studyy.R;
import com.doan.studyy.core.navigation.NavRoutes;
import com.doan.studyy.core.network.ApiClient;
import com.doan.studyy.core.network.ApiException;
import com.doan.studyy.data.model.GroupRemote;
import com.doan.studyy.features.ban.ui.BannedFragment;
import com.doan.studyy.features.group.data.GroupState;
import com.doan.studyy.features.notifications.tracking.GroupPush;
import com.doan.studyy.features.room.data.MeetingClient;

/**
 * Điểm chung khi người dùng bị chặn: ba nguồn báo tin (tin đẩy, LiveKit đá khỏi phòng, màn chi
 * tiết nhóm hỏi lại server) đều dẫn về {@link #groupBanned}, nơi rời cuộc họp và đưa người dùng
 * tới màn hình bị chặn nếu họ đang ở trong nhóm đó.
 */
public final class BanCoordinator {

    /** MainActivity đăng ký để điều hướng; có thể null khi app không mở. */
    public interface Listener {
        void onGroupBanned(long groupId, @NonNull String groupName, boolean inCall, boolean viewing);
    }

    private static final long DEDUPE_MS = 5_000L;

    private static volatile Listener listener;
    private static final Handler MAIN = new Handler(Looper.getMainLooper());

    /** Chỉ đọc/ghi trên luồng chính: tin đẩy và sự kiện LiveKit có thể đến gần như cùng lúc. */
    private static long lastGroupId;
    private static long lastAt;

    private BanCoordinator() {
    }

    public static void setListener(@Nullable Listener value) {
        listener = value;
    }

    /** Báo đã bị chặn khỏi nhóm; an toàn khi gọi từ luồng nào. */
    public static void groupBanned(long groupId, @Nullable String groupName) {
        String name = groupName == null ? "" : groupName;
        MAIN.post(() -> {
            long now = android.os.SystemClock.elapsedRealtime();
            if (groupId == lastGroupId && now - lastAt < DEDUPE_MS) {
                return;
            }
            lastGroupId = groupId;
            lastAt = now;
            boolean inCall = ("group-" + groupId).equals(MeetingClient.currentRoom());
            GroupRemote current = GroupState.current();
            boolean viewing = current != null && current.getId() == groupId;

            Listener l = listener;
            if (l != null) {
                l.onGroupBanned(groupId, name, inCall, viewing);
            }
            if (viewing) {
                GroupState.set(null);
            }
            if (inCall) {
                GroupState.setCall(null);
                // Để màn phòng họp kịp trả renderer trước khi phòng bị giải phóng.
                MAIN.postDelayed(MeetingClient::leave, 400L);
            }
        });
    }

    /** Hỏi server xem mình có bị chặn khỏi nhóm không (khi chỉ thấy dấu hiệu gián tiếp). */
    public static void verify(long groupId) {
        new Thread(() -> {
            try {
                GroupRemote group = ApiClient.get().api().group(groupId).execute();
                if (group != null && group.isBlocked()) {
                    groupBanned(groupId, group.getName());
                }
            } catch (ApiException ignored) {
                // Mạng lỗi thì lần thăm dò sau sẽ thử lại.
            }
        }, "ban-verify").start();
    }

    /** LiveKit đá mình khỏi phòng: bị chặn thì hiện màn hình chặn, không thì chỉ dọn cuộc gọi. */
    public static void roomRemoved(@Nullable String roomName) {
        long groupId = GroupPush.groupIdOfRoom(roomName);
        if (groupId <= 0L) {
            return;
        }
        new Thread(() -> {
            try {
                GroupRemote group = ApiClient.get().api().group(groupId).execute();
                if (group != null && group.isBlocked()) {
                    groupBanned(groupId, group.getName());
                    return;
                }
            } catch (ApiException ignored) {
                // không xác minh được: coi như bị đá thường
            }
            MAIN.post(() -> {
                if (roomName != null && roomName.equals(MeetingClient.currentRoom())) {
                    MeetingClient.leave();
                }
            });
        }, "ban-room").start();
    }

    public static void openGroupBanned(@NonNull NavController controller, @NonNull String groupName) {
        NavOptions options = new NavOptions.Builder()
                .setPopUpTo(R.id.cl_group_rooms_root, false)
                .build();
        NavRoutes.navigate(controller, R.id.cl_banned_root, options, BannedFragment.groupArgs(groupName));
    }

    public static void openAccountLocked(@NonNull NavController controller, @Nullable String message) {
        NavRoutes.navigate(controller, R.id.cl_banned_root, NavRoutes.clearAll(),
                BannedFragment.accountArgs(message));
    }
}

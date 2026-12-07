package com.doan.studyy.features.notifications.tracking;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import java.util.Map;

/**
 * Giải mã tin đẩy của nhóm (thuần Java để test không cần Android). Tin gồm 4 loại do Group
 * service gửi: tin nhắn mới, huỷ tin nhắn (thu hồi), phòng họp có người, phòng họp hết người.
 */
public final class GroupPush {

    public static final String TYPE_MESSAGE = "group_message";
    public static final String TYPE_MESSAGE_CANCEL = "group_message_cancel";
    public static final String TYPE_CALL = "group_call";
    public static final String TYPE_CALL_CANCEL = "group_call_cancel";
    public static final String TYPE_BLOCKED = "group_blocked";

    /** Mã thông báo cố định theo (loại, nhóm[, tin]) để có thể thay thế / gỡ đúng cái cần gỡ. */
    private static final int ID_BASE_CALL = 1_000_000;
    private static final int ID_BASE_MESSAGE = 2_000_000;

    private GroupPush() {
    }

    public static boolean isGroupType(@Nullable String type) {
        return TYPE_MESSAGE.equals(type) || TYPE_MESSAGE_CANCEL.equals(type)
                || TYPE_CALL.equals(type) || TYPE_CALL_CANCEL.equals(type)
                || TYPE_BLOCKED.equals(type);
    }

    /** "group-12" thành 12; tên phòng khác thì 0. */
    public static long groupIdOfRoom(@Nullable String room) {
        if (room == null || !room.startsWith("group-")) {
            return 0L;
        }
        try {
            return Math.max(0L, Long.parseLong(room.substring(6)));
        } catch (NumberFormatException e) {
            return 0L;
        }
    }

    public static boolean isCancel(@Nullable String type) {
        return TYPE_MESSAGE_CANCEL.equals(type) || TYPE_CALL_CANCEL.equals(type);
    }

    public static long groupId(@Nullable Map<String, String> data) {
        return parse(data, "groupId");
    }

    public static long messageId(@Nullable Map<String, String> data) {
        return parse(data, "messageId");
    }

    /** Mã thông báo phòng họp: mỗi nhóm một cái, nên cập nhật số người thì thay thế chứ không chồng thêm. */
    public static int callNotificationId(long groupId) {
        return ID_BASE_CALL + (int) (groupId % 900_000L);
    }

    /** Mã thông báo tin nhắn: mỗi tin một cái để thu hồi gỡ đúng tin đó. */
    public static int messageNotificationId(long groupId, long messageId) {
        long mixed = (groupId * 31L + messageId) % 900_000L;
        return ID_BASE_MESSAGE + (int) mixed;
    }

    /** Tiêu đề thông báo phòng họp. */
    @NonNull
    public static String callTitle() {
        return "Phòng họp đang diễn ra";
    }

    /** "Nhóm {tên} đang có {x} người trong phòng. Tham gia ngay!" */
    @NonNull
    public static String callBody(@Nullable String groupName, int count) {
        String name = groupName == null || groupName.trim().isEmpty() ? "của bạn" : groupName.trim();
        if (count <= 1) {
            return "Có người đang chờ trong phòng họp của nhóm " + name + ". Tham gia ngay!";
        }
        return "Nhóm " + name + " đang có " + count + " người trong phòng. Tham gia ngay!";
    }

    /** "{Tên}: {nội dung}" */
    @NonNull
    public static String messageBody(@Nullable String sender, @Nullable String body) {
        String who = sender == null || sender.trim().isEmpty() ? "Thành viên" : sender.trim();
        String text = body == null ? "" : body.trim();
        return text.isEmpty() ? who : who + ": " + text;
    }

    public static int count(@Nullable Map<String, String> data) {
        return (int) Math.max(0, parse(data, "count"));
    }

    private static long parse(@Nullable Map<String, String> data, @NonNull String key) {
        if (data == null) {
            return 0L;
        }
        String raw = data.get(key);
        if (raw == null) {
            return 0L;
        }
        try {
            return Long.parseLong(raw.trim());
        } catch (NumberFormatException e) {
            return 0L;
        }
    }
}

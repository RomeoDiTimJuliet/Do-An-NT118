package com.studyy.group.push;

import com.studyy.group.client.MeetingKicker;
import com.studyy.group.entity.DeviceToken;
import com.studyy.group.entity.GroupMember;
import com.studyy.group.repository.DeviceTokenRepository;
import com.studyy.group.repository.GroupMemberRepository;
import com.studyy.group.repository.StudyGroupRepository;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.Executor;
import java.util.concurrent.Executors;

/**
 * Quyết định ai nhận thông báo nào (tin nhắn nhóm, phòng họp) rồi đẩy qua {@link PushSender}.
 * Chạy ở luồng riêng để request gửi tin không phải chờ FCM.
 */
@Component
public class GroupNotifier {

    public static final String TYPE_MESSAGE = "group_message";
    public static final String TYPE_MESSAGE_CANCEL = "group_message_cancel";
    public static final String TYPE_CALL = "group_call";
    public static final String TYPE_CALL_CANCEL = "group_call_cancel";
    public static final String TYPE_BLOCKED = "group_blocked";

    private static final int PREVIEW_MAX = 120;

    private final DeviceTokenRepository tokens;
    private final GroupMemberRepository members;
    private final StudyGroupRepository groups;
    private final PushSender sender;
    private final MeetingKicker kicker;
    private final Executor executor;

    /** Nhóm đang có người trong phòng họp (đã đẩy thông báo cho lần có người đầu tiên). */
    private final Set<Long> activeRooms = ConcurrentHashMap.newKeySet();

    public GroupNotifier(
            DeviceTokenRepository tokens,
            GroupMemberRepository members,
            StudyGroupRepository groups,
            PushSender sender,
            MeetingKicker kicker,
            @Value("${app.push.async:true}") boolean async
    ) {
        this.tokens = tokens;
        this.members = members;
        this.groups = groups;
        this.sender = sender;
        this.kicker = kicker;
        this.executor = async
                ? Executors.newFixedThreadPool(2, r -> {
                    Thread t = new Thread(r, "group-push");
                    t.setDaemon(true);
                    return t;
                })
                : Runnable::run;
    }

    /** Tin mới: báo cho mọi thành viên trừ người gửi. */
    public void messageSent(long groupId, String groupName, long messageId, long senderUserId,
                            String senderName, String preview) {
        Map<String, String> data = new LinkedHashMap<>();
        data.put("type", TYPE_MESSAGE);
        data.put("groupId", String.valueOf(groupId));
        data.put("groupName", groupName);
        data.put("messageId", String.valueOf(messageId));
        data.put("senderName", senderName);
        data.put("body", truncate(preview));
        pushToMembers(groupId, senderUserId, data);
    }

    /** Thu hồi: bảo máy các thành viên gỡ thông báo của tin đó (nếu còn). */
    public void messageRecalled(long groupId, long messageId, long senderUserId) {
        Map<String, String> data = new LinkedHashMap<>();
        data.put("type", TYPE_MESSAGE_CANCEL);
        data.put("groupId", String.valueOf(groupId));
        data.put("messageId", String.valueOf(messageId));
        pushToMembers(groupId, senderUserId, data);
    }

    /**
     * Người trong phòng họp của nhóm đã đổi. Chỉ đẩy thông báo "có người trong phòng" MỘT LẦN, khi
     * người đầu tiên vào (phòng từ trống thành có người); người vào sau không đẩy lại, chỉ gỡ
     * thông báo ở máy của chính họ. Hết người: gỡ thông báo ở mọi thành viên.
     */
    public void roomChanged(long groupId, Set<Long> inRoom) {
        executor.execute(() -> deliverRoom(groupId, inRoom));
    }

    void deliverRoom(long groupId, Set<Long> inRoom) {
        var group = groups.findByIdAndDeletedAtIsNull(groupId).orElse(null);
        if (group == null) {
            activeRooms.remove(groupId);
            return;
        }
        List<Long> outside = new ArrayList<>();
        List<Long> inside = new ArrayList<>();
        for (GroupMember m : members.findByGroupIdOrderByJoinedAtAsc(groupId)) {
            (inRoom.contains(m.getUserId()) ? inside : outside).add(m.getUserId());
        }

        Map<String, String> cancel = new LinkedHashMap<>();
        cancel.put("type", TYPE_CALL_CANCEL);
        cancel.put("groupId", String.valueOf(groupId));

        if (inRoom.isEmpty()) {
            activeRooms.remove(groupId);
            deliver(outside, cancel);
            deliver(inside, cancel);
            return;
        }
        deliver(inside, cancel);
        if (!activeRooms.add(groupId)) {
            return; // phòng đã có người từ trước: không đẩy lại cho những người còn lại
        }
        Map<String, String> call = new LinkedHashMap<>();
        call.put("type", TYPE_CALL);
        call.put("groupId", String.valueOf(groupId));
        call.put("groupName", group.getName());
        call.put("count", String.valueOf(inRoom.size()));
        deliver(outside, call);
    }

    /** Người bị chủ nhóm chặn: đá khỏi phòng họp và báo máy họ để hiện màn hình bị chặn. */
    public void memberBlocked(long groupId, String groupName, long blockedUserId, boolean wasMember) {
        executor.execute(() -> {
            kicker.kick(groupId, blockedUserId);
            if (!wasMember) {
                return;
            }
            Map<String, String> data = new LinkedHashMap<>();
            data.put("type", TYPE_BLOCKED);
            data.put("groupId", String.valueOf(groupId));
            data.put("groupName", groupName);
            deliver(List.of(blockedUserId), data);
        });
    }

    private void pushToMembers(long groupId, long excludeUserId, Map<String, String> data) {
        executor.execute(() -> {
            List<Long> targets = members.findByGroupIdOrderByJoinedAtAsc(groupId).stream()
                    .map(GroupMember::getUserId)
                    .filter(id -> id != excludeUserId)
                    .toList();
            deliver(targets, data);
        });
    }

    private void deliver(Collection<Long> userIds, Map<String, String> data) {
        if (userIds.isEmpty()) {
            return;
        }
        List<String> deviceTokens = tokens.findByUserIdIn(userIds).stream()
                .map(DeviceToken::getToken).toList();
        if (deviceTokens.isEmpty()) {
            return;
        }
        List<String> invalid = sender.send(deviceTokens, data);
        if (!invalid.isEmpty()) {
            tokens.deleteByTokenIn(invalid);
        }
    }

    static String truncate(String text) {
        if (text == null) {
            return "";
        }
        String t = text.strip();
        return t.length() > PREVIEW_MAX ? t.substring(0, PREVIEW_MAX - 1) + "…" : t;
    }
}

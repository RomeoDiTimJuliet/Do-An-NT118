package com.studyy.group.push;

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

    private static final int PREVIEW_MAX = 120;

    private final DeviceTokenRepository tokens;
    private final GroupMemberRepository members;
    private final StudyGroupRepository groups;
    private final PushSender sender;
    private final Executor executor;

    public GroupNotifier(
            DeviceTokenRepository tokens,
            GroupMemberRepository members,
            StudyGroupRepository groups,
            PushSender sender,
            @Value("${app.push.async:true}") boolean async
    ) {
        this.tokens = tokens;
        this.members = members;
        this.groups = groups;
        this.sender = sender;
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
     * Người trong phòng họp của nhóm đã đổi. Có người: báo các thành viên chưa vào phòng, và gỡ
     * thông báo ở máy những người đã vào. Hết người: gỡ thông báo ở mọi thành viên.
     */
    public void roomChanged(long groupId, Set<Long> inRoom) {
        executor.execute(() -> deliverRoom(groupId, inRoom));
    }

    void deliverRoom(long groupId, Set<Long> inRoom) {
        var group = groups.findByIdAndDeletedAtIsNull(groupId).orElse(null);
        if (group == null) {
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
            deliver(outside, cancel);
            deliver(inside, cancel);
            return;
        }
        Map<String, String> call = new LinkedHashMap<>();
        call.put("type", TYPE_CALL);
        call.put("groupId", String.valueOf(groupId));
        call.put("groupName", group.getName());
        call.put("count", String.valueOf(inRoom.size()));
        deliver(outside, call);
        deliver(inside, cancel);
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

package com.doan.studyy.features.group.data;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.doan.studyy.data.model.GroupRemote;
import com.doan.studyy.features.room.data.MeetingClient;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;

/** Nhóm đang mở (giữ giữa các màn) và lọc/sắp xếp danh sách nhóm phía máy. */
public final class GroupState {

    public enum Sort { AZ, ZA, NEWEST, OLDEST, MOST, LEAST }

    @Nullable
    private static GroupRemote current;

    private GroupState() {
    }

    /** Nhóm của cuộc gọi đang chạy; có thể khác {@link #current} khi người dùng xem nhóm khác. */
    @Nullable
    private static GroupRemote callGroup;
    /** Nhóm đang xem trước khi bấm banner quay lại cuộc gọi, để trả về khi rời phòng. */
    @Nullable
    private static GroupRemote returnTo;

    public static void set(@Nullable GroupRemote group) {
        current = group;
        // Chon nhom moi thi het ngu canh quay lai cua banner.
        returnTo = null;
    }

    /** Ghi nhớ nhóm của cuộc gọi vừa vào. */
    public static void setCall(@Nullable GroupRemote group) {
        callGroup = group;
    }

    /** Nhóm của cuộc gọi đang chạy, null nếu không còn cuộc gọi nào của nhóm đó. */
    @Nullable
    public static GroupRemote callGroup() {
        GroupRemote g = callGroup;
        if (g == null || !MeetingClient.isActive()
                || !("group-" + g.getId()).equals(MeetingClient.currentRoom())) {
            return null;
        }
        return g;
    }

    /** Quay lại phòng đang gọi: màn hình phòng đọc {@link #current}, nên đổi sang nhóm của cuộc gọi. */
    public static void enterCall(@NonNull GroupRemote group) {
        if (current == null || current.getId() != group.getId()) {
            returnTo = current;
        }
        current = group;
    }

    /** Rời phòng: trả lại nhóm đang xem trước khi vào bằng banner. */
    public static void exitCall() {
        if (returnTo != null) {
            current = returnTo;
            returnTo = null;
        }
    }

    @Nullable
    public static GroupRemote current() {
        return current;
    }

    /** Id nhóm đang mở, 0 nếu chưa chọn. */
    public static long currentId() {
        return current == null ? 0 : current.getId();
    }

    /** Lọc theo từ khóa trong tên và sắp xếp. */
    @NonNull
    public static List<GroupRemote> filter(
            @NonNull List<GroupRemote> source, @Nullable String query, @NonNull Sort sort) {
        String q = query == null ? "" : query.trim().toLowerCase(Locale.ROOT);
        List<GroupRemote> out = new ArrayList<>();
        for (GroupRemote g : source) {
            if (g.getName().toLowerCase(Locale.ROOT).contains(q)) {
                out.add(g);
            }
        }
        Comparator<GroupRemote> cmp;
        switch (sort) {
            case ZA:
                cmp = (a, b) -> b.getName().compareToIgnoreCase(a.getName());
                break;
            case NEWEST:
                cmp = (a, b) -> Long.compare(b.getId(), a.getId());
                break;
            case OLDEST:
                cmp = (a, b) -> Long.compare(a.getId(), b.getId());
                break;
            case MOST:
                cmp = (a, b) -> Long.compare(b.getMemberCount(), a.getMemberCount());
                break;
            case LEAST:
                cmp = (a, b) -> Long.compare(a.getMemberCount(), b.getMemberCount());
                break;
            case AZ:
            default:
                cmp = (a, b) -> a.getName().compareToIgnoreCase(b.getName());
                break;
        }
        Collections.sort(out, cmp);
        return out;
    }
}

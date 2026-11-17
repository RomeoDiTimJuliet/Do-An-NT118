package com.doan.studyy.features.group.data;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;

/**
 * Dữ liệu mẫu tĩnh cho module Nhóm. Chưa có API, nên danh sách nhóm, thành
 * viên và danh sách chặn đều giữ trong bộ nhớ (mất khi tắt app).
 */
public final class GroupSampleData {

    /** Mật khẩu của mọi nhóm có khóa, để thử luồng tham gia. */
    public static final String PASSWORD = "123456";

    public enum Sort { AZ, ZA, NEWEST, OLDEST, MOST, LEAST }

    public static final class Group {
        public final int id;
        public final String name;
        public final String description;
        public final int max;
        public final boolean hasPassword;
        private final String password;
        private int members;
        private boolean joined;

        Group(int id, String name, String description, int members, int max,
              String password, boolean joined) {
            this.id = id;
            this.name = name;
            this.description = description;
            this.members = members;
            this.max = max;
            this.password = password;
            this.hasPassword = password != null;
            this.joined = joined;
        }

        public boolean checkPassword(@Nullable String input) {
            return password == null || password.equals(input);
        }

        public boolean isFull() {
            return members >= max;
        }

        public int members() {
            return members;
        }

        public boolean isJoined() {
            return joined;
        }

        /** @return false nếu nhóm đã đầy. */
        public boolean join() {
            if (joined) {
                return true;
            }
            if (members >= max) {
                return false;
            }
            members++;
            joined = true;
            return true;
        }

        public void leave() {
            if (joined) {
                members = Math.max(0, members - 1);
                joined = false;
            }
        }
    }

    private static final List<Group> ALL = new ArrayList<>();
    private static final List<String> BLOCKED = new ArrayList<>();
    private static int currentId = 1;

    public static final List<String> MEMBER_POOL = Collections.unmodifiableList(Arrays.asList(
            "Đoàn", "Minh Thư", "Hoàng Nam", "Ngọc Anh", "Tuấn Kiệt",
            "Bảo Châu", "Quang Huy", "Lan Phương", "Gia Hân", "Đức Thịnh"));

    static {
        reset();
    }

    private GroupSampleData() {
    }

    /** Đưa dữ liệu về trạng thái ban đầu (dùng cho test). */
    public static void reset() {
        ALL.clear();
        ALL.add(new Group(1, "NT118 - Đồ án nhóm 15", "Bàn bạc và thực hiện đồ án NT118.", 5, 8, null, true));
        ALL.add(new Group(2, "Ôn thi Cơ sở dữ liệu", "Ôn tập SQL và chuẩn hóa dữ liệu.", 12, 30, null, true));
        ALL.add(new Group(3, "Luyện đề IELTS", "Phòng học IELTS mỗi tối.", 20, 50, PASSWORD, false));
        ALL.add(new Group(4, "Lập trình Java nâng cao", "Chia sẻ bài tập và code review.", 8, 15, null, false));
        ALL.add(new Group(5, "Phòng học đêm", "Học cùng nhau, giữ yên lặng.", 3, 10, PASSWORD, false));
        BLOCKED.clear();
        BLOCKED.add("Hoàng Nam");
        BLOCKED.add("Minh Thư");
        currentId = 1;
    }

    @NonNull
    public static List<String> blocked() {
        return BLOCKED;
    }

    /** Thành viên hiển thị của nhóm (người đầu tiên là nhóm trưởng), bỏ người đã chặn. */
    @NonNull
    public static List<String> members(@NonNull Group group) {
        List<String> out = new ArrayList<>();
        int n = Math.min(group.members(), MEMBER_POOL.size());
        for (int i = 0; i < n; i++) {
            String name = MEMBER_POOL.get(i);
            if (!BLOCKED.contains(name)) {
                out.add(name);
            }
        }
        return out;
    }

    public static void block(@NonNull String name) {
        if (!BLOCKED.contains(name)) {
            BLOCKED.add(name);
        }
    }

    public static void unblock(@NonNull String name) {
        BLOCKED.remove(name);
    }

    @NonNull
    public static Group byId(int id) {
        for (Group g : ALL) {
            if (g.id == id) {
                return g;
            }
        }
        return ALL.get(0);
    }

    @NonNull
    public static Group current() {
        return byId(currentId);
    }

    public static void setCurrent(int id) {
        currentId = id;
    }

    /** Tạo nhóm mới, người tạo tự là thành viên. */
    @NonNull
    public static Group create(@NonNull String name, @NonNull String description,
                               int max, @Nullable String password) {
        int id = ALL.get(ALL.size() - 1).id + 1;
        Group g = new Group(id, name, description, 1, max, password, true);
        ALL.add(g);
        return g;
    }

    /** Lọc theo tab (đã tham gia hay chưa), từ khóa và kiểu sắp xếp. */
    @NonNull
    public static List<Group> filter(boolean joined, @Nullable String query, @NonNull Sort sort) {
        String q = query == null ? "" : query.trim().toLowerCase(Locale.ROOT);
        List<Group> out = new ArrayList<>();
        for (Group g : ALL) {
            if (g.joined == joined && g.name.toLowerCase(Locale.ROOT).contains(q)) {
                out.add(g);
            }
        }
        Comparator<Group> cmp;
        switch (sort) {
            case ZA:
                cmp = (a, b) -> b.name.compareToIgnoreCase(a.name);
                break;
            case NEWEST:
                cmp = (a, b) -> b.id - a.id;
                break;
            case OLDEST:
                cmp = (a, b) -> a.id - b.id;
                break;
            case MOST:
                cmp = (a, b) -> b.members - a.members;
                break;
            case LEAST:
                cmp = (a, b) -> a.members - b.members;
                break;
            case AZ:
            default:
                cmp = (a, b) -> a.name.compareToIgnoreCase(b.name);
                break;
        }
        Collections.sort(out, cmp);
        return out;
    }
}

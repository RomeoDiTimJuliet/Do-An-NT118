package com.doan.studyy.features.group.ui;

import androidx.annotation.NonNull;

/** Chữ mô tả nhóm ở màn chi tiết (thuần Java để test). */
public final class GroupText {

    private GroupText() {
    }

    /**
     * "Mô tả (12/50 thành viên, 3 đang họp)". Số người đang họp chỉ hiện khi đã tham gia nhóm
     * và trong phòng có người.
     */
    @NonNull
    public static String members(@NonNull String description, long count, int max,
                                 boolean joined, int inRoom) {
        String desc = description.isEmpty() ? "" : description + " ";
        String room = joined && inRoom > 0 ? ", " + inRoom + " đang họp" : "";
        return desc + "(" + count + "/" + max + " thành viên" + room + ")";
    }
}

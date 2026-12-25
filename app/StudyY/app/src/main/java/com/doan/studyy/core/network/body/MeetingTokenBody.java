package com.doan.studyy.core.network.body;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.google.gson.annotations.SerializedName;

/** Body của {@code POST /meetings/token}: tên phòng (chữ, số, - hoặc _; tối đa 64 ký tự). */
public final class MeetingTokenBody {

    @SerializedName("room")
    @NonNull
    private final String room;

    @SerializedName("displayName")
    @Nullable
    private final String displayName;

    public MeetingTokenBody(@NonNull String room, @Nullable String displayName) {
        this.room = room;
        this.displayName = displayName;
    }
}

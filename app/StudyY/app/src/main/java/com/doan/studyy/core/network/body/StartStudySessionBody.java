package com.doan.studyy.core.network.body;

import androidx.annotation.NonNull;

import com.google.gson.annotations.SerializedName;
import com.doan.studyy.data.model.StudyActivityType;

/**
 * Body của {@code POST /study-sessions/start}.
 *
 * <p>{@code OUTSIDE_STUDY} tạo phiên {@code WAITING} (chưa tính giờ, chờ người
 * dùng úp điện thoại). Các loại còn lại tạo phiên {@code STUDYING} và mở
 * segment ngay.
 */
public final class StartStudySessionBody {

    @SerializedName("activityType")
    @NonNull
    private final String activityType;

    public StartStudySessionBody(@NonNull StudyActivityType activityType) {
        this.activityType = activityType.name();
    }
}

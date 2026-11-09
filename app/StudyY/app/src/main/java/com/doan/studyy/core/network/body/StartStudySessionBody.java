package com.doan.studyy.core.network.body;

import androidx.annotation.NonNull;

import com.google.gson.annotations.SerializedName;
import com.doan.studyy.data.model.StudyActivityType;

/**
 * Body cua {@code POST /study-sessions/start}.
 *
 * <p>{@code OUTSIDE_STUDY} tao phien {@code WAITING} (chua tinh gio, cho nguoi
 * dung up dien thoai). Cac loai con lai tao phien {@code STUDYING} va mo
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

package com.doan.studyy.core.network.body;

import com.google.gson.annotations.SerializedName;

/** Body của {@code PUT /study-goals/{id}}. Trường null thì server giữ nguyên. */
public final class UpdateStudyGoalBody {

    @SerializedName("targetSeconds")
    private final Long targetSeconds;

    @SerializedName("targetCount")
    private final Integer targetCount;

    @SerializedName("repeatInDay")
    private final Boolean repeatInDay;

    public UpdateStudyGoalBody(Long targetSeconds, Integer targetCount, Boolean repeatInDay) {
        this.targetSeconds = targetSeconds;
        this.targetCount = targetCount;
        this.repeatInDay = repeatInDay;
    }
}

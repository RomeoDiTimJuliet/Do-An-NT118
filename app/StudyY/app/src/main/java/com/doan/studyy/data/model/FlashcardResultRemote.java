package com.doan.studyy.data.model;

import com.google.gson.annotations.SerializedName;

/** Ket qua mot luot hoc vua ghi, khop {@code FlashcardResultResponse}. */
public final class FlashcardResultRemote {

    @SerializedName("id")
    private long id;

    @SerializedName("mastered")
    private int mastered;

    @SerializedName("review")
    private int review;

    @SerializedName("durationSeconds")
    private long durationSeconds;

    public long getId() {
        return id;
    }

    public int getMastered() {
        return mastered;
    }

    public int getReview() {
        return review;
    }

    public long getDurationSeconds() {
        return durationSeconds;
    }
}

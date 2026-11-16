package com.doan.studyy.data.model;

import com.google.gson.annotations.SerializedName;

/** Thong ke mot bo the cua nguoi dung, khop {@code FlashcardStatsResponse}. */
public final class FlashcardStats {

    @SerializedName("cardCount")
    private int cardCount;

    @SerializedName("attempts")
    private int attempts;

    @SerializedName("totalDurationSeconds")
    private long totalDurationSeconds;

    @SerializedName("masteredCards")
    private int masteredCards;

    @SerializedName("reviewCards")
    private int reviewCards;

    @SerializedName("lastMastered")
    private int lastMastered;

    @SerializedName("lastReview")
    private int lastReview;

    public int getCardCount() {
        return cardCount;
    }

    public int getAttempts() {
        return attempts;
    }

    public long getTotalDurationSeconds() {
        return totalDurationSeconds;
    }

    public int getMasteredCards() {
        return masteredCards;
    }

    public int getReviewCards() {
        return reviewCards;
    }

    public int getLastMastered() {
        return lastMastered;
    }

    public int getLastReview() {
        return lastReview;
    }
}

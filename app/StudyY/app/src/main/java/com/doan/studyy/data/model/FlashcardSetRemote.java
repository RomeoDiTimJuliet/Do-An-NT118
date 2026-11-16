package com.doan.studyy.data.model;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.google.gson.annotations.SerializedName;

import java.util.ArrayList;
import java.util.List;

/**
 * Bo the, khop {@code FlashcardSetResponse}. {@code cards} rong trong danh sach
 * thu vien, day du khi xem chi tiet. {@code owner} cho biet co duoc sua hay khong.
 */
public final class FlashcardSetRemote {

    public static final String PRIVATE = "PRIVATE";
    public static final String PUBLIC = "PUBLIC";

    @SerializedName("id")
    private long id;

    @SerializedName("name")
    @Nullable
    private String name;

    @SerializedName("description")
    @Nullable
    private String description;

    @SerializedName("visibility")
    @Nullable
    private String visibility;

    @SerializedName("owner")
    private boolean owner;

    @SerializedName("folderId")
    @Nullable
    private Long folderId;

    @SerializedName("cardCount")
    private int cardCount;

    @SerializedName("cards")
    @Nullable
    private List<FlashcardRemote> cards;

    public long getId() {
        return id;
    }

    @NonNull
    public String getName() {
        return name == null ? "" : name;
    }

    @Nullable
    public String getDescription() {
        return description;
    }

    @NonNull
    public String getVisibility() {
        return visibility == null ? PRIVATE : visibility;
    }

    public boolean isOwner() {
        return owner;
    }

    @Nullable
    public Long getFolderId() {
        return folderId;
    }

    public int getCardCount() {
        return cardCount;
    }

    @NonNull
    public List<FlashcardRemote> getCards() {
        return cards == null ? new ArrayList<>() : cards;
    }
}

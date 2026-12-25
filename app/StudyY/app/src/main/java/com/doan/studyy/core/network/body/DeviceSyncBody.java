package com.doan.studyy.core.network.body;

import androidx.annotation.NonNull;

import com.google.gson.annotations.SerializedName;

import java.util.ArrayList;
import java.util.List;

/** Body của {@code POST /schedule-events/sync}: sự kiện từ lịch thiết bị. */
public final class DeviceSyncBody {

    /** Một sự kiện của lịch thiết bị; {@code externalId} là id trong CalendarProvider. */
    public static final class Item {

        @SerializedName("externalId")
        @NonNull
        private final String externalId;

        @SerializedName("event")
        @NonNull
        private final ScheduleEventBody event;

        public Item(@NonNull String externalId, @NonNull ScheduleEventBody event) {
            this.externalId = externalId;
            this.event = event;
        }
    }

    @SerializedName("events")
    @NonNull
    private final List<Item> events;

    @SerializedName("deletedExternalIds")
    @NonNull
    private final List<String> deletedExternalIds;

    public DeviceSyncBody(@NonNull List<Item> events, @NonNull List<String> deletedExternalIds) {
        this.events = new ArrayList<>(events);
        this.deletedExternalIds = new ArrayList<>(deletedExternalIds);
    }
}

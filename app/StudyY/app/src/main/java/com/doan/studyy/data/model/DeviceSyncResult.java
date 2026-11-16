package com.doan.studyy.data.model;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.google.gson.annotations.SerializedName;

import java.util.ArrayList;
import java.util.List;

/** Ket qua {@code POST /schedule-events/sync}, khop {@code DeviceSyncResponse}. */
public final class DeviceSyncResult {

    /** Anh xa id lich thiet bi sang id su kien tren server. */
    public static final class Mapping {

        @SerializedName("externalId")
        @Nullable
        private String externalId;

        @SerializedName("id")
        @Nullable
        private String id;

        @Nullable
        public String getExternalId() {
            return externalId;
        }

        @Nullable
        public String getId() {
            return id;
        }
    }

    @SerializedName("mappings")
    @Nullable
    private List<Mapping> mappings;

    @SerializedName("deleted")
    private int deleted;

    @NonNull
    public List<Mapping> getMappings() {
        return mappings == null ? new ArrayList<>() : mappings;
    }

    public int getDeleted() {
        return deleted;
    }
}

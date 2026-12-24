package com.doan.studyy.data.model;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.google.gson.annotations.SerializedName;

import java.util.ArrayList;
import java.util.List;

/**
 * Câu hỏi dành cho chủ sở hữu đề thi (kèm đáp án đúng),
 * khop {@code QuestionResponse} + {@code OptionResponse}.
 */
public final class OwnerQuestionRemote {

    @SerializedName("id")
    private long id;

    @SerializedName("questionOrder")
    private int questionOrder;

    @SerializedName("content")
    @Nullable
    private String content;

    @SerializedName("options")
    @Nullable
    private List<Option> options;

    public long getId() {
        return id;
    }

    public int getQuestionOrder() {
        return questionOrder;
    }

    @NonNull
    public String getContent() {
        return content == null ? "" : content;
    }

    @NonNull
    public List<Option> getOptions() {
        return options == null ? new ArrayList<>() : options;
    }

    public static final class Option {

        @SerializedName("id")
        private long id;

        @SerializedName("optionOrder")
        private int optionOrder;

        @SerializedName("content")
        @Nullable
        private String content;

        @SerializedName("correct")
        @Nullable
        private Boolean correct;

        public long getId() {
            return id;
        }

        public int getOptionOrder() {
            return optionOrder;
        }

        @NonNull
        public String getContent() {
            return content == null ? "" : content;
        }

        @Nullable
        public Boolean getCorrect() {
            return correct;
        }

        public boolean isCorrect() {
            return Boolean.TRUE.equals(correct);
        }
    }
}

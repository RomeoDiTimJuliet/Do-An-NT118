package com.doan.studyy.core.network.body;

import androidx.annotation.NonNull;

import com.google.gson.annotations.SerializedName;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/** Body của {@code POST /tests/{id}/questions/bulk} ({@code BulkCreateQuestionsRequest}). */
public final class BulkQuestionsBody {

    @SerializedName("questions")
    @NonNull
    private final List<Question> questions = new ArrayList<>();

    @NonNull
    public BulkQuestionsBody add(
            @NonNull String content,
            @NonNull List<String> options,
            int correctIndex
    ) {
        if (content == null || content.trim().isEmpty()) {
            throw new IllegalArgumentException("Nội dung câu hỏi không được để trống.");
        }
        if (options == null || options.size() < 2) {
            throw new IllegalArgumentException("Mỗi câu hỏi cần ít nhất 2 đáp án.");
        }
        if (correctIndex < 0 || correctIndex >= options.size()) {
            throw new IllegalArgumentException("Chỉ số đáp án đúng không hợp lệ: " + correctIndex);
        }

        List<Option> builtOptions = new ArrayList<>(options.size());
        for (int i = 0; i < options.size(); i++) {
            String opt = options.get(i);
            if (opt == null || opt.trim().isEmpty()) {
                throw new IllegalArgumentException("Nội dung đáp án không được để trống.");
            }
            builtOptions.add(new Option(opt, i == correctIndex));
        }
        questions.add(new Question(content, builtOptions));
        return this;
    }

    public int size() {
        return questions.size();
    }

    public boolean isEmpty() {
        return questions.isEmpty();
    }

    public void validateNonEmpty() {
        if (questions.isEmpty()) {
            throw new IllegalStateException("Danh sách câu hỏi không được rỗng.");
        }
    }

    @NonNull
    public List<Question> getQuestions() {
        return Collections.unmodifiableList(questions);
    }

    public static final class Question {

        @SerializedName("content")
        @NonNull
        private final String content;

        @SerializedName("options")
        @NonNull
        private final List<Option> options;

        public Question(@NonNull String content, @NonNull List<Option> options) {
            this.content = content;
            this.options = Collections.unmodifiableList(new ArrayList<>(options));
        }

        @NonNull
        public String getContent() {
            return content;
        }

        @NonNull
        public List<Option> getOptions() {
            return options;
        }
    }

    public static final class Option {

        @SerializedName("content")
        @NonNull
        private final String content;

        @SerializedName("correct")
        private final boolean correct;

        public Option(@NonNull String content, boolean correct) {
            this.content = content;
            this.correct = correct;
        }

        @NonNull
        public String getContent() {
            return content;
        }

        public boolean isCorrect() {
            return correct;
        }
    }
}

package com.doan.studyy.features.test.ui.adapter;

import android.annotation.SuppressLint;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.doan.studyy.databinding.S04TestQuestionManualItemBinding;
import com.doan.studyy.features.test.data.model.TestEnterManual;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public class TestEnterManualAdapter extends RecyclerView.Adapter<TestEnterManualAdapter.ViewHolder> {

    private final List<TestEnterManual> questions = new ArrayList<>();

    public TestEnterManualAdapter() {
        // Khởi tạo danh sách với 1 câu hỏi trống mặc định
        questions.add(new TestEnterManual());
    }

    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        S04TestQuestionManualItemBinding binding = S04TestQuestionManualItemBinding.inflate(
                LayoutInflater.from(parent.getContext()), parent, false
        );
        return new ViewHolder(binding);
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
        holder.bind(questions.get(position), position);
    }

    @Override
    public int getItemCount() {
        return questions.size();
    }

    // Thêm câu hỏi mới
    public void addQuestion() {
        questions.add(new TestEnterManual());
        notifyItemInserted(questions.size() - 1);
    }

    // Xóa câu hỏi
    public void removeQuestion(int position) {
        if (questions.size() > 1 && position != RecyclerView.NO_POSITION && position < questions.size()) {
            questions.remove(position);
            notifyItemRemoved(position);
            notifyItemRangeChanged(position, questions.size() - position);
        }
    }

    // Lấy danh sách câu hỏi
    @NonNull
    public List<TestEnterManual> getQuestions() {
        return questions;
    }

    // Kiểm tra tính hợp lệ của tất cả các câu hỏi
    public boolean isValid() {
        if (questions.isEmpty()) {
            return false;
        }
        for (TestEnterManual q : questions) {
            if (q == null
                    || safeTrim(q.getQuestionTitle()).isEmpty()
                    || safeTrim(q.getChoiceA()).isEmpty()
                    || safeTrim(q.getChoiceB()).isEmpty()
                    || safeTrim(q.getChoiceC()).isEmpty()
                    || safeTrim(q.getChoiceD()).isEmpty()
                    || safeTrim(q.getCorrectAnswer()).isEmpty()) {
                return false;
            }
        }
        return true;
    }

    @NonNull
    private static String safeTrim(String text) {
        return text == null ? "" : text.trim();
    }

    class ViewHolder extends RecyclerView.ViewHolder {
        final S04TestQuestionManualItemBinding binding;

        private TextWatcher titleWatcher;
        private TextWatcher choiceAWatcher;
        private TextWatcher choiceBWatcher;
        private TextWatcher choiceCWatcher;
        private TextWatcher choiceDWatcher;
        private boolean bindingCheckboxes;

        ViewHolder(@NonNull S04TestQuestionManualItemBinding binding) {
            super(binding.getRoot());
            this.binding = binding;
        }

        // Liên kết dữ liệu với view
        void bind(TestEnterManual model, int position) {
            binding.tvTestIndex.setText(String.format(Locale.getDefault(), "Câu hỏi %02d", position + 1));

            // Xóa TextWatcher và listener cũ trước khi gán lại dữ liệu để tránh rò rỉ/nhân đôi listener khi tái sử dụng ViewHolder
            clearListeners();

            binding.etTestTitle.setText(model.getQuestionTitle());
            binding.etTestChoiceA.setText(model.getChoiceA());
            binding.etTestChoiceB.setText(model.getChoiceB());
            binding.etTestChoiceC.setText(model.getChoiceC());
            binding.etTestChoiceD.setText(model.getChoiceD());

            // Gán dữ liệu cho CheckBox
            updateCheckBoxes(model.getCorrectAnswer());

            // Thiết lập sự kiện nút xóa
            binding.btnTestDeleteQuestion.setOnClickListener(v -> removeQuestion(getBindingAdapterPosition()));

            // Gán TextWatcher mới và lưu tham chiếu để gỡ ở lần bind kế tiếp
            titleWatcher = new SimpleTextWatcher() {
                @Override
                public void onTextChanged(String text) {
                    model.setQuestionTitle(text);
                }
            };
            choiceAWatcher = new SimpleTextWatcher() {
                @Override
                public void onTextChanged(String text) {
                    model.setChoiceA(text);
                }
            };
            choiceBWatcher = new SimpleTextWatcher() {
                @Override
                public void onTextChanged(String text) {
                    model.setChoiceB(text);
                }
            };
            choiceCWatcher = new SimpleTextWatcher() {
                @Override
                public void onTextChanged(String text) {
                    model.setChoiceC(text);
                }
            };
            choiceDWatcher = new SimpleTextWatcher() {
                @Override
                public void onTextChanged(String text) {
                    model.setChoiceD(text);
                }
            };

            binding.etTestTitle.addTextChangedListener(titleWatcher);
            binding.etTestChoiceA.addTextChangedListener(choiceAWatcher);
            binding.etTestChoiceB.addTextChangedListener(choiceBWatcher);
            binding.etTestChoiceC.addTextChangedListener(choiceCWatcher);
            binding.etTestChoiceD.addTextChangedListener(choiceDWatcher);

            // Gán sự kiện chọn đáp án đúng
            binding.cbTestChoiceA.setOnCheckedChangeListener((btn, isChecked) -> {
                if (bindingCheckboxes) return;
                if (isChecked) {
                    setCorrectAnswer("A", model);
                } else if ("A".equals(model.getCorrectAnswer())) {
                    setCorrectAnswer("", model);
                }
            });
            binding.cbTestChoiceB.setOnCheckedChangeListener((btn, isChecked) -> {
                if (bindingCheckboxes) return;
                if (isChecked) {
                    setCorrectAnswer("B", model);
                } else if ("B".equals(model.getCorrectAnswer())) {
                    setCorrectAnswer("", model);
                }
            });
            binding.cbTestChoiceC.setOnCheckedChangeListener((btn, isChecked) -> {
                if (bindingCheckboxes) return;
                if (isChecked) {
                    setCorrectAnswer("C", model);
                } else if ("C".equals(model.getCorrectAnswer())) {
                    setCorrectAnswer("", model);
                }
            });
            binding.cbTestChoiceD.setOnCheckedChangeListener((btn, isChecked) -> {
                if (bindingCheckboxes) return;
                if (isChecked) {
                    setCorrectAnswer("D", model);
                } else if ("D".equals(model.getCorrectAnswer())) {
                    setCorrectAnswer("", model);
                }
            });
        }

        // Cập nhật giao diện khi chọn đáp án
        private void setCorrectAnswer(String answer, TestEnterManual model) {
            model.setCorrectAnswer(answer);
            updateCheckBoxes(answer);
        }

        // Logic chỉ cho chọn 1 đáp án và cập nhật ghi chú
        @SuppressLint("SetTextI18n")
        private void updateCheckBoxes(String answer) {
            bindingCheckboxes = true;
            try {
                binding.cbTestChoiceA.setChecked("A".equals(answer));
                binding.cbTestChoiceB.setChecked("B".equals(answer));
                binding.cbTestChoiceC.setChecked("C".equals(answer));
                binding.cbTestChoiceD.setChecked("D".equals(answer));
            } finally {
                bindingCheckboxes = false;
            }

            if (answer == null || answer.isEmpty()) {
                binding.tvTestCorrectAnswerNote.setVisibility(View.INVISIBLE);
            } else {
                binding.tvTestCorrectAnswerNote.setVisibility(View.VISIBLE);
                binding.tvTestCorrectAnswerNote.setText("Đáp án đúng: " + answer);
            }
        }

        // Xóa TextWatcher và listener cũ tránh vòng lặp vô tận và trùng lặp watcher
        private void clearListeners() {
            if (titleWatcher != null) {
                binding.etTestTitle.removeTextChangedListener(titleWatcher);
                titleWatcher = null;
            }
            if (choiceAWatcher != null) {
                binding.etTestChoiceA.removeTextChangedListener(choiceAWatcher);
                choiceAWatcher = null;
            }
            if (choiceBWatcher != null) {
                binding.etTestChoiceB.removeTextChangedListener(choiceBWatcher);
                choiceBWatcher = null;
            }
            if (choiceCWatcher != null) {
                binding.etTestChoiceC.removeTextChangedListener(choiceCWatcher);
                choiceCWatcher = null;
            }
            if (choiceDWatcher != null) {
                binding.etTestChoiceD.removeTextChangedListener(choiceDWatcher);
                choiceDWatcher = null;
            }
            binding.cbTestChoiceA.setOnCheckedChangeListener(null);
            binding.cbTestChoiceB.setOnCheckedChangeListener(null);
            binding.cbTestChoiceC.setOnCheckedChangeListener(null);
            binding.cbTestChoiceD.setOnCheckedChangeListener(null);
        }
    }

    // Lớp hỗ trợ TextWatcher
    abstract static class SimpleTextWatcher implements TextWatcher {
        @Override
        public void beforeTextChanged(CharSequence s, int start, int count, int after) {
        }

        @Override
        public void onTextChanged(CharSequence s, int start, int before, int count) {
            onTextChanged(s.toString());
        }

        @Override
        public void afterTextChanged(Editable s) {
        }

        public abstract void onTextChanged(String text);
    }
}

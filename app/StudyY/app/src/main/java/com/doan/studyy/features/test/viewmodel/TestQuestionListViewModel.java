package com.doan.studyy.features.test.viewmodel;

import android.app.Application;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;

import com.doan.studyy.features.test.data.model.QuestionItem;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.TreeSet;

public class TestQuestionListViewModel extends TestViewModel {

    // ==================== KHỞI TẠO BIẾN CLASS ====================
    // chuỗi hiển thị tiến độ tổng (ví dụ: Tiến độ: 12 / 50)
    private final MutableLiveData<String> progressText = new MutableLiveData<>();
    // chuỗi hiển thị số câu đã làm
    private final MutableLiveData<String> finishText = new MutableLiveData<>();
    // chuỗi hiển thị số câu chưa làm
    private final MutableLiveData<String> unfinishedText = new MutableLiveData<>();
    // chuỗi hiển thị số câu đã đánh dấu
    private final MutableLiveData<String> markText = new MutableLiveData<>();
    // danh sách các ô câu hỏi hiển thị trên lưới
    private final MutableLiveData<List<QuestionItem>> questionItems = new MutableLiveData<>();

    public TestQuestionListViewModel(@NonNull Application application) {
        super(application);
    }


    // ==================== QUẢN LÝ DỮ LIỆU DANH SÁCH CÂU HỎI ====================

    public LiveData<String> getProgressText() {
        return progressText;
    }

    public LiveData<String> getFinishText() {
        return finishText;
    }

    public LiveData<String> getUnfinishedText() {
        return unfinishedText;
    }

    public LiveData<String> getMarkText() {
        return markText;
    }

    public LiveData<List<QuestionItem>> getQuestionItems() {
        return questionItems;
    }

    // Xử lý dữ liệu nhận từ Bundle (finished, bookmark, not finished) để cập nhật UI
    public void loadFromBundle(
            @Nullable ArrayList<Integer> finished,
            @Nullable ArrayList<Integer> bookmark,
            @Nullable ArrayList<Integer> notFinished
    ) {
        ArrayList<Integer> finishedList = finished != null ? finished : new ArrayList<>();
        ArrayList<Integer> bookmarkList = bookmark != null ? bookmark : new ArrayList<>();
        ArrayList<Integer> notFinishedList = notFinished != null ? notFinished : new ArrayList<>();

        int finishedCount = finishedList.size();
        int notFinishedCount = notFinishedList.size();
        int bookmarkCount = bookmarkList.size();
        int total = finishedCount + notFinishedCount;

        progressText.setValue("Tiến độ: " + finishedCount + " / " + total);
        finishText.setValue("Đã làm: " + finishedCount);
        unfinishedText.setValue("Chưa làm: " + notFinishedCount);
        markText.setValue("Đánh dấu: " + bookmarkCount);

        Set<Integer> finishedSet = new HashSet<>(finishedList);
        Set<Integer> bookmarkSet = new HashSet<>(bookmarkList);
        Set<Integer> allIndexes = new TreeSet<>();
        allIndexes.addAll(finishedList);
        allIndexes.addAll(notFinishedList);
        allIndexes.addAll(bookmarkList);

        List<QuestionItem> items = new ArrayList<>();
        for (int index : allIndexes) {
            int answerState = finishedSet.contains(index) ? 1 : -1;
            boolean isFlagged = bookmarkSet.contains(index);
            items.add(new QuestionItem(index, answerState, isFlagged));
        }
        questionItems.setValue(items);
    }
}

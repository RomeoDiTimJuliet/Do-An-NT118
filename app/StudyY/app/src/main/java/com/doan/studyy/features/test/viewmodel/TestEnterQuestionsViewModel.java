package com.doan.studyy.features.test.viewmodel;

import android.app.Application;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;

import com.doan.studyy.core.network.Resource;
import com.doan.studyy.data.model.OwnerQuestionRemote;
import com.doan.studyy.features.test.data.TestEnterQuestionsRepository;
import com.doan.studyy.features.test.data.TestQuestionImportParser;
import com.doan.studyy.features.test.data.model.TestEnterManual;
import com.tom_roush.pdfbox.android.PDFBoxResourceLoader;

import java.io.IOException;
import java.util.Collections;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * ViewModel màn "Nhập câu hỏi".
 */
public class TestEnterQuestionsViewModel extends TestViewModel {

    // ==================== KHỞI TẠO BIẾN CLASS ====================

    private static final ExecutorService PARSE_EXECUTOR = Executors.newSingleThreadExecutor(r -> {
        Thread thread = new Thread(r, "studyy-test-import-parser");
        thread.setDaemon(true);
        return thread;
    });

    private final TestEnterQuestionsRepository repository;

    // đường dẫn / tên tệp câu hỏi được người dùng chọn
    private final MutableLiveData<String> selectedFilePath = new MutableLiveData<>("");
    private final MutableLiveData<List<TestEnterManual>> parsedQuestions = new MutableLiveData<>(Collections.emptyList());
    private final MutableLiveData<Integer> stagedQuestionCount = new MutableLiveData<>(0);
    private final MutableLiveData<String> importError = new MutableLiveData<>();
    private final MutableLiveData<Long> continueNavEvent = new MutableLiveData<>();
    private final MutableLiveData<Resource<List<OwnerQuestionRemote>>> bulkUploadState = new MutableLiveData<>();

    public TestEnterQuestionsViewModel(@NonNull Application application) {
        super(application);
        repository = new TestEnterQuestionsRepository(application);
    }


    // ==================== QUẢN LÝ TỆP CÂU HỎI ====================

    @NonNull
    public LiveData<String> getSelectedFilePath() {
        return selectedFilePath;
    }

    public void setSelectedFilePath(@Nullable String filePath) {
        selectedFilePath.setValue(filePath != null ? filePath : "");
    }

    @NonNull
    public LiveData<List<TestEnterManual>> getParsedQuestions() {
        return parsedQuestions;
    }

    @NonNull
    public LiveData<Integer> getStagedQuestionCount() {
        return stagedQuestionCount;
    }

    @NonNull
    public LiveData<String> getImportError() {
        return importError;
    }

    public void clearImportError() {
        importError.setValue(null);
    }

    @NonNull
    public LiveData<Long> getContinueNavEvent() {
        return continueNavEvent;
    }

    public void clearContinueNavEvent() {
        continueNavEvent.setValue(null);
    }

    /**
     * Phân tích tệp câu hỏi đã chọn trên luồng nền.
     */
    public void parseImportedBytes(@NonNull byte[] bytes, @NonNull String fileName) {
        PARSE_EXECUTOR.execute(() -> {
            try {
                try {
                    PDFBoxResourceLoader.init(application);
                } catch (Throwable ignored) {
                    // Bỏ qua nếu chạy trong môi trường unit test không có Android assets.
                }
                TestQuestionImportParser.ParseResult result =
                        TestQuestionImportParser.parse(bytes, fileName);
                if (result.isEmpty()) {
                    importError.postValue("Không tìm thấy câu hỏi hợp lệ trong tệp \"" + fileName + "\"");
                    return;
                }
                selectedFilePath.postValue(fileName);
                parsedQuestions.postValue(result.getQuestions());
            } catch (IOException | RuntimeException e) {
                importError.postValue("Không đọc được tệp câu hỏi: " + fileName);
            }
        });
    }


    // ==================== LẤY & LƯU DỮ LIỆU (ROOMDB & SERVER) ====================

    public void loadStagedQuestionCount(long testId) {
        repository.loadStagedQuestionCount(testId, stagedQuestionCount::setValue);
    }

    public void saveImportedQuestions() {
        continueToSettings(0L);
    }

    /**
     * Lưu câu hỏi đã import (nếu có) ở trạng thái DRAFT rồi phát sự kiện chuyển sang TestSettings.
     */
    public void continueToSettings(long testId) {
        List<TestEnterManual> imported = parsedQuestions.getValue();
        if (imported != null && !imported.isEmpty()) {
            if (testId > 0L) {
                execute(
                        repository.addQuestionsBulkDraft(testId, imported)
                                .andThen(ignored -> {
                                    parsedQuestions.postValue(Collections.emptyList());
                                    continueNavEvent.postValue(testId);
                                }),
                        bulkUploadState
                );
            } else {
                repository.stageLocalDraftQuestions(imported, true, totalCount -> {
                    parsedQuestions.setValue(Collections.emptyList());
                    stagedQuestionCount.setValue(totalCount);
                    continueNavEvent.setValue(0L);
                });
            }
            return;
        }
        continueNavEvent.setValue(testId);
    }
}

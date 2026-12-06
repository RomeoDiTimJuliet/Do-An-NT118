package com.doan.studyy.features.flashcard.viewmodel;

import android.app.Application;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;

import com.doan.studyy.core.network.Resource;
import com.doan.studyy.data.model.FlashcardStats;
import com.doan.studyy.features.flashcard.data.FlashcardResultsRepository;

import java.util.Locale;

/** Trạng thái màn kết quả flashcard: số thẻ đã thuộc, cần ôn lại, phần trăm và thời gian. */
public class FlashcardResultsViewModel extends FlashcardViewModel {

    // ==================== KHỞI TẠO BIẾN CLASS ====================
    private final FlashcardResultsRepository repository;

    private final MutableLiveData<String> scorePercentage = new MutableLiveData<>("0%");
    private final MutableLiveData<String> masteredCountText = new MutableLiveData<>("0");
    private final MutableLiveData<String> reviewCountText = new MutableLiveData<>("0");
    private final MutableLiveData<String> runDurationSecondsText = new MutableLiveData<>("00:00");
    private final MutableLiveData<Long> totalDurationSeconds = new MutableLiveData<>(0L);
    private final MutableLiveData<Resource<FlashcardStats>> remoteStatsState = new MutableLiveData<>();

    private long[] reviewIds = new long[0];

    public FlashcardResultsViewModel(@NonNull Application application) {
        super(application);
        repository = new FlashcardResultsRepository(application);
    }


    // ==================== QUẢN LÝ THỐNG KÊ KẾT QUẢ ====================

    @NonNull
    public LiveData<String> getScorePercentage() {
        return scorePercentage;
    }

    @NonNull
    public LiveData<String> getMasteredCountText() {
        return masteredCountText;
    }

    @NonNull
    public LiveData<String> getReviewCountText() {
        return reviewCountText;
    }

    @NonNull
    public LiveData<String> getRunDurationText() {
        return runDurationSecondsText;
    }

    @NonNull
    public LiveData<Long> getTotalDurationSeconds() {
        return totalDurationSeconds;
    }

    @NonNull
    public long[] getReviewIds() {
        return reviewIds;
    }

    private void applyCounts(int known, int again, long runSeconds) {
        int rated = known + again;
        masteredCountText.setValue(String.valueOf(known));
        reviewCountText.setValue(String.valueOf(again));
        runDurationSecondsText.setValue(formatDuration(runSeconds));
        scorePercentage.setValue(String.format(
                Locale.getDefault(), "%d%%", rated == 0 ? 0 : Math.round(100f * known / rated)
        ));
    }

    @NonNull
    public static String formatDuration(long seconds) {
        long total = Math.max(0L, seconds);
        if (total >= 3600L) {
            return String.format(Locale.getDefault(), "%d:%02d:%02d",
                    total / 3600, (total % 3600) / 60, total % 60);
        }
        return String.format(Locale.getDefault(), "%02d:%02d", total / 60, total % 60);
    }


    // ==================== LẤY & LƯU DỮ LIỆU (ROOMDB & SERVER) ====================

    public void loadResults(
            long setId,
            @Nullable long[] masteredArg,
            @Nullable long[] reviewArg,
            long secondsArg
    ) {
        boolean hasBundleCounts = masteredArg != null || reviewArg != null;
        if (hasBundleCounts) {
            int known = masteredArg == null ? 0 : masteredArg.length;
            int again = reviewArg == null ? 0 : reviewArg.length;
            if (reviewArg != null) {
                reviewIds = reviewArg;
            }
            applyCounts(known, again, secondsArg);
        }

        if (setId == 0L) {
            return;
        }

        // lấy thống kê cục bộ từ RoomDB
        repository.loadCachedSummary(setId, summary -> {
            if (!hasBundleCounts) {
                applyCounts(summary.masteredCount, summary.reviewCount, summary.runSeconds);
            } else if ((reviewIds == null || reviewIds.length == 0)
                    && summary.reviewCardIds.length > 0) {
                reviewIds = summary.reviewCardIds;
            }
            totalDurationSeconds.setValue(summary.totalSeconds);
        });

        // lấy tổng thời gian học bộ thẻ từ server API
        execute(
                repository.stats(setId).andThen(stats -> {
                    if (stats != null) {
                        totalDurationSeconds.postValue(stats.getTotalDurationSeconds());
                    }
                }),
                remoteStatsState
        );
    }

    public void prepareRetake(long setId) {
        if (setId != 0L) {
            repository.clearActiveProgress(setId);
        }
    }
}

package com.doan.studyy.features.flashcard.viewmodel;

import android.app.Application;
import android.os.CountDownTimer;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;

import com.doan.studyy.core.network.Resource;
import com.doan.studyy.core.network.body.FlashcardResultBody;
import com.doan.studyy.data.local.db.StudyYDb;
import com.doan.studyy.data.model.FlashcardResultRemote;
import com.doan.studyy.data.model.FlashcardSetRemote;
import com.doan.studyy.features.flashcard.data.FlashcardCardRepository;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/** Trạng thái màn học thẻ: bộ thẻ đang học, chỉ số hiện tại, bộ đếm thời gian và kết quả. */
public class FlashcardCardViewModel extends FlashcardViewModel {

    // ==================== KHỞI TẠO BIẾN CLASS ====================
    private final FlashcardCardRepository repository;

    private final MutableLiveData<StudyYDb.FlashcardItem> currentCard = new MutableLiveData<>();
    private final MutableLiveData<String> progressText = new MutableLiveData<>();
    private final MutableLiveData<Boolean> emptyDeck = new MutableLiveData<>(false);
    private final MutableLiveData<Boolean> finishedEvent = new MutableLiveData<>(false);
    private final MutableLiveData<Resource<FlashcardSetRemote>> remoteSetState = new MutableLiveData<>();
    private final MutableLiveData<Resource<FlashcardResultRemote>> resultState = new MutableLiveData<>();

    private final List<StudyYDb.FlashcardItem> deck = new ArrayList<>();
    private final List<Long> mastered = new ArrayList<>();
    private final List<Long> review = new ArrayList<>();

    private long setId;
    @Nullable
    private long[] onlyIds;
    private boolean reviewOnly;
    private boolean initialized;
    private boolean finishing;

    private int currentIndex;
    private int restoredMasteredOffset;
    private int restoredReviewOffset;

    // mốc thời gian bắt đầu tính giờ (ms) để đếm tiếp qua CountDownTimer và recordedAt
    private long startAnchorMs;
    private long elapsedSeconds;
    private CountDownTimer countDownTimer;

    public FlashcardCardViewModel(@NonNull Application application) {
        super(application);
        repository = new FlashcardCardRepository(application);
    }


    // ==================== QUẢN LÝ THẺ, INDEX & ĐIỀU HƯỚNG ====================

    @NonNull
    public LiveData<StudyYDb.FlashcardItem> getCurrentCard() {
        return currentCard;
    }

    @NonNull
    public LiveData<String> getProgressText() {
        return progressText;
    }

    @NonNull
    public LiveData<Boolean> getEmptyDeck() {
        return emptyDeck;
    }

    @NonNull
    public LiveData<Boolean> getFinishedEvent() {
        return finishedEvent;
    }

    @NonNull
    public LiveData<Resource<FlashcardResultRemote>> getResultState() {
        return resultState;
    }

    public boolean isDeckEmpty() {
        return deck.isEmpty();
    }

    /** Số thẻ chưa học xong (tính cả thẻ đang hiện); 0 nếu chưa có bộ thẻ hoặc đã kết thúc. */
    public int getRemainingCount() {
        if (deck.isEmpty() || finishing) {
            return 0;
        }
        return Math.max(0, deck.size() - currentIndex);
    }

    public boolean isFinishing() {
        return finishing;
    }

    public int getTotalMasteredCount() {
        return restoredMasteredOffset + mastered.size();
    }

    public int getTotalReviewCount() {
        return restoredReviewOffset + review.size();
    }

    @NonNull
    public long[] getMasteredIdsArray() {
        return toArray(mastered);
    }

    @NonNull
    public long[] getReviewIdsArray() {
        return toArray(review);
    }

    /** Tối đa {@code count} thẻ ngay sau thẻ hiện tại, để tải trước ảnh. */
    public List<StudyYDb.FlashcardItem> getUpcomingCards(int count) {
        List<StudyYDb.FlashcardItem> out = new ArrayList<>();
        for (int i = currentIndex + 1; i < deck.size() && out.size() < count; i++) {
            out.add(deck.get(i));
        }
        return out;
    }

    public long getElapsedSeconds() {
        return elapsedSeconds;
    }

    /** Khởi tạo phiên học: ưu tiên nạp từ RoomDB (kể cả tiến độ đang học dở) rồi đồng bộ server. */
    public void initSession(long setId, @Nullable long[] onlyIds, boolean reviewOnly) {
        if (initialized) {
            if (!deck.isEmpty() && currentIndex < deck.size()) {
                publishCurrentCard();
            }
            return;
        }
        initialized = true;
        this.setId = setId;
        this.onlyIds = onlyIds;
        this.reviewOnly = reviewOnly;

        // lấy dữ liệu từ RoomDB trước
        repository.loadStudySessionFromDb(setId, onlyIds, reviewOnly, (cards, activeProgress) -> {
            if (cards != null && !cards.isEmpty() && deck.isEmpty()) {
                startDeck(cards, activeProgress);
            }
            refreshFromServer(cards == null || cards.isEmpty());
        });
    }

    /**
     * thiết lập và bắt đầu học
     * nếu có tiến độ cũ thì khôi phục tiến độ
     */
    private void startDeck(
            @NonNull List<StudyYDb.FlashcardItem> cards,
            @Nullable StudyYDb.FlashcardResultEntity activeProgress
    ) {
        deck.clear();
        deck.addAll(cards);
        mastered.clear();
        review.clear();

        if (activeProgress != null
                && activeProgress.currentIndex >= 0
                && activeProgress.currentIndex < deck.size()) {
            currentIndex = activeProgress.currentIndex;
            restoredMasteredOffset = Math.max(0, activeProgress.masteredCount);
            restoredReviewOffset = Math.max(0, activeProgress.reviewCount);
            elapsedSeconds = Math.max(0L, activeProgress.recordedAt);
        } else {
            currentIndex = 0;
            restoredMasteredOffset = 0;
            restoredReviewOffset = 0;
            elapsedSeconds = 0L;
            if (!reviewOnly && onlyIds == null) {
                repository.resetReviewFlags(setId);
            }
        }

        publishCurrentCard();
        startTimer(elapsedSeconds);
    }

    /**
     * cập nhậtt thẻ hiện tại và chữ tiến trình
     * và gửi lên ui
     */
    private void publishCurrentCard() {
        if (deck.isEmpty() || currentIndex < 0 || currentIndex >= deck.size()) {
            return;
        }
        progressText.setValue(String.format(
                Locale.getDefault(), "THẺ %02d / %02d", currentIndex + 1, deck.size()
        ));
        currentCard.setValue(deck.get(currentIndex));
    }

    /**
     * chuyển sang thẻ kế tiếp hoặc kết thúc lượt học.
     */
    public void advance(@Nullable Long studySessionId) {
        if (deck.isEmpty() || finishing) {
            return;
        }
        if (currentIndex + 1 >= deck.size()) {
            finishRunWithSession(studySessionId);
            return;
        }
        currentIndex++;
        saveActiveProgress();
        publishCurrentCard();
    }

    /**
     * Đánh dấu thẻ hiện tại đã thuộc (true) hoặc
     * cần ôn lại (false).
     */
    public void rate(boolean known, @Nullable Long studySessionId) {
        if (deck.isEmpty() || finishing) {
            return;
        }
        long cardId = deck.get(currentIndex).cardId;
        mastered.remove(cardId);
        review.remove(cardId);
        (known ? mastered : review).add(cardId);
        repository.updateCardReviewState(cardId, !known);
        advance(studySessionId);
    }

    /**
     * Quay lại thẻ trước đó và xóa đánh giá của thẻ đó
     * trong lượt hiện tại.
     */
    public void previous() {
        if (deck.isEmpty() || finishing || currentIndex == 0) {
            return;
        }
        currentIndex--;
        long cardId = deck.get(currentIndex).cardId;
        mastered.remove(cardId);
        review.remove(cardId);
        saveActiveProgress();
        publishCurrentCard();
    }


    // ==================== THỜI GIAN ====================

    /** Bắt đầu đếm thời gian học bằng CountDownTimer, giữ tiếp từ recordedAt khi quay lại. */
    private void startTimer(long initialSeconds) {
        if (countDownTimer != null) {
            countDownTimer.cancel();
        }
        elapsedSeconds = Math.max(0L, initialSeconds);
        startAnchorMs = System.currentTimeMillis() - elapsedSeconds * 1000L;

        countDownTimer = new CountDownTimer(Long.MAX_VALUE, 1000L) {
            @Override
            public void onTick(long millisUntilFinished) {
                elapsedSeconds = Math.max(0L, (System.currentTimeMillis() - startAnchorMs) / 1000L);
            }

            @Override
            public void onFinish() {
                elapsedSeconds = Math.max(0L, (System.currentTimeMillis() - startAnchorMs) / 1000L);
            }
        };
        countDownTimer.start();
    }

    public void resumeTimerIfNeeded() {
        if (!deck.isEmpty() && !finishing && countDownTimer == null) {
            startTimer(elapsedSeconds);
        }
    }

    public void pauseTimerAndSaveProgress() {
        if (countDownTimer != null) {
            elapsedSeconds = Math.max(0L, (System.currentTimeMillis() - startAnchorMs) / 1000L);
            countDownTimer.cancel();
            countDownTimer = null;
        }
        saveActiveProgress();
    }

    @Override
    protected void onCleared() {
        if (countDownTimer != null) {
            countDownTimer.cancel();
            countDownTimer = null;
        }
        super.onCleared();
    }


    // ==================== LẤY & LƯU DỮ LIỆU (ROOMDB & SERVER) ====================

    private void refreshFromServer(boolean wasEmptyLocally) {
        execute(
                repository.getSet(setId).andThen(remote -> {
                    if (remote == null) {
                        return;
                    }
                    repository.loadStudySessionFromDb(setId, onlyIds, reviewOnly, (cards, active) -> {
                        if (cards == null || cards.isEmpty()) {
                            if (deck.isEmpty()) {
                                emptyDeck.setValue(true);
                            }
                            return;
                        }
                        if (wasEmptyLocally && deck.isEmpty()) {
                            startDeck(cards, active);
                        }
                    });
                }),
                remoteSetState
        );
    }

    public void saveActiveProgress() {
        if (deck.isEmpty() || finishing || reviewOnly || onlyIds != null) {
            return;
        }
        if (countDownTimer != null) {
            elapsedSeconds = Math.max(0L, (System.currentTimeMillis() - startAnchorMs) / 1000L);
        }
        repository.saveActiveProgress(
                setId,
                getTotalMasteredCount(),
                getTotalReviewCount(),
                currentIndex,
                elapsedSeconds
        );
    }

    public void finishRun() {
        finishRunWithSession(null);
    }

    public void finishRunWithSession(@Nullable Long studySessionId) {
        if (finishing) {
            return;
        }
        finishing = true;
        if (countDownTimer != null) {
            elapsedSeconds = Math.max(0L, (System.currentTimeMillis() - startAnchorMs) / 1000L);
            countDownTimer.cancel();
            countDownTimer = null;
        }

        // lưu kết quả hoàn thành vào RoomDB
        repository.saveCompletedResult(
                setId,
                getTotalMasteredCount(),
                getTotalReviewCount(),
                elapsedSeconds
        );

        // gửi kết quả lên server
        execute(
                repository.recordResult(
                        setId,
                        new FlashcardResultBody(mastered, review, elapsedSeconds, studySessionId)
                ).andThenAlways(() -> finishedEvent.postValue(true)),
                resultState
        );
    }

    @NonNull
    private static long[] toArray(@NonNull List<Long> values) {
        long[] result = new long[values.size()];
        for (int i = 0; i < result.length; i++) {
            result[i] = values.get(i);
        }
        return result;
    }
}

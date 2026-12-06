package com.doan.studyy.features.flashcard.viewmodel;

import android.app.Application;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;

import com.doan.studyy.core.network.ApiException;
import com.doan.studyy.core.network.Resource;
import com.doan.studyy.core.network.body.FlashcardInputBody;
import com.doan.studyy.core.network.body.FlashcardSetBody;
import com.doan.studyy.core.network.body.FlashcardSetUpdateBody;
import com.doan.studyy.data.local.db.StudyYDb;
import com.doan.studyy.data.model.FlashcardRemote;
import com.doan.studyy.data.model.FlashcardSetRemote;
import com.doan.studyy.features.flashcard.data.FlashcardCreateRepository;
import com.doan.studyy.features.flashcard.data.FlashcardImageLoader;

import java.util.ArrayList;
import java.util.List;

/** Trạng thái màn tạo / sửa bộ thẻ. */
public class FlashcardCreateViewModel extends FlashcardViewModel {

    // ==================== KHỞI TẠO BIẾN CLASS ====================
    public static final int MAX_CARDS = 500;

    /** Dữ liệu nháp của một thẻ đang soạn trong RecyclerView. */
    public static final class CardDraft {
        @Nullable
        public Long cardId;
        @NonNull
        public String term = "";
        @NonNull
        public String definition = "";
        @Nullable
        public String frontImagePath;
        @Nullable
        public String backImagePath;
        @Nullable
        public byte[] frontData;
        @Nullable
        public byte[] backData;
        public boolean hadFront;
        public boolean hadBack;
        public boolean deleteFront;
        public boolean deleteBack;

        public boolean hasImage(boolean front) {
            return front
                    ? frontData != null
                            || (frontImagePath != null && !frontImagePath.isEmpty() && !deleteFront)
                            || (hadFront && !deleteFront)
                    : backData != null
                            || (backImagePath != null && !backImagePath.isEmpty() && !deleteBack)
                            || (hadBack && !deleteBack);
        }
    }

    /** Một ảnh cần gửi sau khi bộ đã được tạo. */
    public static final class PendingImage {
        public final int cardIndex;
        public final boolean front;
        @NonNull
        public final byte[] data;

        public PendingImage(int cardIndex, boolean front, @NonNull byte[] data) {
            this.cardIndex = cardIndex;
            this.front = front;
            this.data = data;
        }
    }

    /** Một thẻ khi sửa bộ: {@code cardId == null} là thẻ mới thêm. */
    public static final class EditCard {
        @Nullable
        public final Long cardId;
        @NonNull
        public final String term;
        @NonNull
        public final String definition;
        @Nullable
        public final byte[] frontImage;
        @Nullable
        public final byte[] backImage;
        public final boolean deleteFront;
        public final boolean deleteBack;

        public EditCard(
                @Nullable Long cardId,
                @NonNull String term,
                @NonNull String definition,
                @Nullable byte[] frontImage,
                @Nullable byte[] backImage,
                boolean deleteFront,
                boolean deleteBack
        ) {
            this.cardId = cardId;
            this.term = term;
            this.definition = definition;
            this.frontImage = frontImage;
            this.backImage = backImage;
            this.deleteFront = deleteFront;
            this.deleteBack = deleteBack;
        }
    }

    /** Kết quả sửa bộ: {@code errorMessage == null} là thành công. */
    public static final class EditOutcome {
        @Nullable
        public final String errorMessage;
        public final int failedImages;

        EditOutcome(@Nullable String errorMessage, int failedImages) {
            this.errorMessage = errorMessage;
            this.failedImages = failedImages;
        }
    }

    private final FlashcardCreateRepository repository;

    private final MutableLiveData<List<CardDraft>> draftsLiveData = new MutableLiveData<>(new ArrayList<>());
    private final MutableLiveData<String> setNameLiveData = new MutableLiveData<>("");
    private final MutableLiveData<String> setDescriptionLiveData = new MutableLiveData<>("");
    private final MutableLiveData<Boolean> publicSetLiveData = new MutableLiveData<>();
    private final MutableLiveData<Resource<FlashcardSetRemote>> editSetState = new MutableLiveData<>();
    private final MutableLiveData<Resource<FlashcardSetRemote>> saveState = new MutableLiveData<>();
    private final MutableLiveData<Integer> imageFailures = new MutableLiveData<>();
    private final MutableLiveData<EditOutcome> editOutcome = new MutableLiveData<>();

    private final List<CardDraft> drafts = new ArrayList<>();
    private final List<Long> removedCardIds = new ArrayList<>();

    public FlashcardCreateViewModel(@NonNull Application application) {
        super(application);
        repository = new FlashcardCreateRepository(application);
        drafts.add(new CardDraft());
        draftsLiveData.setValue(drafts);
    }


    // ==================== QUẢN LÝ DANH SÁCH THẺ NHÁP ====================

    @NonNull
    public LiveData<List<CardDraft>> getDrafts() {
        return draftsLiveData;
    }

    @NonNull
    public List<CardDraft> getCurrentDrafts() {
        return drafts;
    }

    @NonNull
    public LiveData<String> getSetName() {
        return setNameLiveData;
    }

    /** Bộ đang sửa có công khai không (để đặt công tắc). */
    @NonNull
    public LiveData<Boolean> getPublicSet() {
        return publicSetLiveData;
    }

    @NonNull
    public LiveData<String> getSetDescription() {
        return setDescriptionLiveData;
    }

    @NonNull
    public LiveData<Resource<FlashcardSetRemote>> getSaveState() {
        return saveState;
    }

    @NonNull
    public LiveData<Integer> getImageFailures() {
        return imageFailures;
    }

    @NonNull
    public LiveData<EditOutcome> getEditOutcome() {
        return editOutcome;
    }

    public void clearImageResult() {
        imageFailures.setValue(null);
    }

    public void clearEditOutcome() {
        editOutcome.setValue(null);
    }

    public boolean addCardDraft() {
        if (drafts.size() >= MAX_CARDS) {
            return false;
        }
        drafts.add(new CardDraft());
        draftsLiveData.setValue(drafts);
        return true;
    }

    public void removeCardDraft(int position) {
        if (position < 0 || position >= drafts.size() || drafts.size() <= 1) {
            return;
        }
        CardDraft removed = drafts.remove(position);
        if (removed.cardId != null) {
            removedCardIds.add(removed.cardId);
        }
        draftsLiveData.setValue(drafts);
    }

    public void setCardImage(int position, boolean front, @Nullable byte[] data) {
        if (position < 0 || position >= drafts.size()) {
            return;
        }
        CardDraft draft = drafts.get(position);
        if (front) {
            draft.frontData = data;
            if (data != null) {
                draft.deleteFront = false;
            }
        } else {
            draft.backData = data;
            if (data != null) {
                draft.deleteBack = false;
            }
        }
        draftsLiveData.setValue(drafts);
    }

    public boolean clearCardImage(int position, boolean front) {
        if (position < 0 || position >= drafts.size()) {
            return false;
        }
        CardDraft draft = drafts.get(position);
        if (!draft.hasImage(front)) {
            return false;
        }
        if (front) {
            draft.deleteFront = draft.hadFront || draft.frontImagePath != null;
            draft.frontData = null;
            draft.frontImagePath = null;
        } else {
            draft.deleteBack = draft.hadBack || draft.backImagePath != null;
            draft.backData = null;
            draft.backImagePath = null;
        }
        draftsLiveData.setValue(drafts);
        return true;
    }

    @NonNull
    public List<Long> getRemovedCardIds() {
        return new ArrayList<>(removedCardIds);
    }


    // ==================== LẤY & LƯU DỮ LIỆU (ROOMDB & SERVER) ====================

    /** Nạp bộ thẻ khi ở chế độ sửa: đọc cache RoomDB trước rồi đồng bộ server API. */
    public void loadForEdit(long setId) {
        // lấy dữ liệu từ RoomDB trước
        repository.loadCachedSet(setId, (set, cards) -> {
            if (set != null) {
                setNameLiveData.setValue(set.name != null ? set.name : "");
                setDescriptionLiveData.setValue(set.description != null ? set.description : "");
                publicSetLiveData.setValue(FlashcardSetRemote.PUBLIC.equals(set.visibility));
            }
            if (cards != null && !cards.isEmpty()) {
                applyCachedItems(cards);
            }
        });

        // lấy dữ liệu từ server API rồi cập nhật lại RoomDB và giao diện
        execute(
                repository.getSet(setId).andThen(remote -> {
                    if (remote != null) {
                        setNameLiveData.postValue(remote.getName());
                        setDescriptionLiveData.postValue(
                                remote.getDescription() != null ? remote.getDescription() : ""
                        );
                        publicSetLiveData.postValue(
                                FlashcardSetRemote.PUBLIC.equals(remote.getVisibility()));
                        repository.loadCachedSet(setId, (set, cards) -> {
                            if (cards != null && !cards.isEmpty()) {
                                applyCachedItems(cards);
                            } else {
                                applyRemoteSet(remote);
                            }
                        });
                    }
                }),
                editSetState
        );
    }

    private void applyCachedItems(@NonNull List<StudyYDb.FlashcardItem> items) {
        drafts.clear();
        removedCardIds.clear();
        for (StudyYDb.FlashcardItem item : items) {
            CardDraft draft = new CardDraft();
            draft.cardId = item.cardId;
            draft.term = item.term != null ? item.term : "";
            draft.definition = item.definition != null ? item.definition : "";
            draft.frontImagePath = item.frontImage;
            draft.backImagePath = item.backImage;
            draft.hadFront = item.frontImage != null && !item.frontImage.isEmpty();
            draft.hadBack = item.backImage != null && !item.backImage.isEmpty();
            drafts.add(draft);
        }
        if (drafts.isEmpty()) {
            drafts.add(new CardDraft());
        }
        draftsLiveData.setValue(drafts);
    }

    private void applyRemoteSet(@NonNull FlashcardSetRemote remote) {
        drafts.clear();
        removedCardIds.clear();
        for (FlashcardRemote card : remote.getCards()) {
            CardDraft draft = new CardDraft();
            draft.cardId = card.getId();
            draft.term = card.getTerm();
            draft.definition = card.getDefinition();
            draft.hadFront = card.hasFrontImage();
            draft.hadBack = card.hasBackImage();
            drafts.add(draft);
        }
        if (drafts.isEmpty()) {
            drafts.add(new CardDraft());
        }
        draftsLiveData.setValue(drafts);
    }

    /** Tạo bộ thẻ mới lên server và lưu cache vào RoomDB. */
    public void create(
            @NonNull String name,
            @Nullable String description,
            @Nullable String visibility,
            @NonNull List<FlashcardInputBody> cards
    ) {
        execute(
                repository.create(new FlashcardSetBody(name, description, visibility, null, cards)),
                saveState
        );
    }

    /** Lưu thay đổi bộ thẻ lên server và cập nhật RoomDB (chạy tuần tự trên luồng nền). */
    public void update(
            long setId,
            @NonNull String name,
            @NonNull String description,
            @Nullable String visibility,
            @NonNull List<EditCard> cards,
            @NonNull List<Long> removedIds
    ) {
        new Thread(() -> {
            int failedImages = 0;
            try {
                repository.updateSet(setId,
                        new FlashcardSetUpdateBody(name, description, visibility, null)).execute();

                for (Long id : removedIds) {
                    try {
                        repository.deleteCard(id).execute();
                    } catch (ApiException e) {
                        // Thẻ có thể đã bị xóa ở lần lưu trước.
                    }
                    repository.cacheDeletedCard(id);
                }

                for (EditCard card : cards) {
                    FlashcardInputBody body = new FlashcardInputBody(card.term, card.definition);
                    long cardId;
                    if (card.cardId == null) {
                        cardId = repository.addCard(setId, body).execute().getId();
                    } else {
                        repository.updateCard(card.cardId, body).execute();
                        cardId = card.cardId;
                    }
                    repository.cacheUpsertedCard(cardId, setId, card.term, card.definition);
                    failedImages += syncImage(cardId, "front", card.frontImage, card.deleteFront);
                    failedImages += syncImage(cardId, "back", card.backImage, card.deleteBack);
                }
                repository.cacheUpdatedSet(setId, name, description, visibility, cards.size());
                editOutcome.postValue(new EditOutcome(null, failedImages));
            } catch (ApiException e) {
                editOutcome.postValue(new EditOutcome(e.getUserMessage(), failedImages));
            } catch (RuntimeException e) {
                editOutcome.postValue(new EditOutcome("Không lưu được thay đổi", failedImages));
            }
        }, "flashcard-edit").start();
    }

    /** @return 1 nếu thất bại, 0 nếu thành công hoặc không có thay đổi. */
    private int syncImage(long cardId, @NonNull String side, @Nullable byte[] data, boolean delete) {
        if (data == null && !delete) {
            return 0;
        }
        try {
            if (data != null) {
                repository.putImage(cardId, side, data).execute();
                repository.cacheUploadedImage(cardId, side, data);
            } else {
                repository.deleteImage(cardId, side).execute();
                repository.cacheDeletedImage(cardId, side);
            }
            FlashcardImageLoader.evict(cardId, side);
            return 0;
        } catch (ApiException | RuntimeException e) {
            return 1;
        }
    }

    /** Gửi lần lượt các ảnh lên server và lưu đường dẫn cục bộ vào RoomDB. */
    public void uploadImages(
            @NonNull List<FlashcardRemote> cards,
            @NonNull List<PendingImage> images
    ) {
        new Thread(() -> {
            int failed = 0;
            for (PendingImage image : images) {
                if (image.cardIndex < 0 || image.cardIndex >= cards.size()) {
                    failed++;
                    continue;
                }
                long cardId = cards.get(image.cardIndex).getId();
                String side = image.front ? "front" : "back";
                try {
                    repository.putImage(cardId, side, image.data).execute();
                    repository.cacheUploadedImage(cardId, side, image.data);
                } catch (ApiException | RuntimeException e) {
                    failed++;
                }
            }
            imageFailures.postValue(failed);
        }, "flashcard-image-upload").start();
    }
}

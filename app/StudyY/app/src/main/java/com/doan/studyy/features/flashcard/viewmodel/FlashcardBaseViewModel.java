package com.doan.studyy.features.flashcard.viewmodel;

import android.app.Application;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;

import com.doan.studyy.core.network.Resource;
import com.doan.studyy.data.local.db.StudyYDb;
import com.doan.studyy.data.model.FlashcardPage;
import com.doan.studyy.features.flashcard.data.FlashcardBaseRepository;

import java.util.List;

/** Trạng thái màn thư viện: từ khóa, phạm vi (all/mine), cách sắp xếp và danh sách bộ thẻ. */
public class FlashcardBaseViewModel extends FlashcardViewModel {

    // ==================== KHỞI TẠO BIẾN CLASS ====================
    public static final String SCOPE_ALL = "all";
    public static final String SCOPE_MINE = "mine";

    public static final String SORT_NAME_ASC = "name_asc";
    public static final String SORT_NAME_DESC = "name_desc";
    public static final String SORT_NEWEST = "newest";
    public static final String SORT_OLDEST = "oldest";

    //Số thẻ tối đa được lấy về trong 1 lần gọi API
    private static final int PAGE_SIZE = 20;

    private final FlashcardBaseRepository repository;

    private final MutableLiveData<List<StudyYDb.FlashcardSetEntity>> sets = new MutableLiveData<>();
    private final MutableLiveData<Resource<FlashcardPage>> remoteSetsState = new MutableLiveData<>();
    private final MutableLiveData<Resource<Void>> deleteState = new MutableLiveData<>();

    private String query;
    private String scope = SCOPE_ALL;
    private String sort = SORT_NEWEST;

    public FlashcardBaseViewModel(@NonNull Application application) {
        super(application);
        repository = new FlashcardBaseRepository(application);
    }


    // ==================== QUẢN LÝ BỘ LỌC & TRẠNG THÁI ====================

    @NonNull
    public LiveData<List<StudyYDb.FlashcardSetEntity>> getSets() {
        return sets;
    }

    @NonNull
    public LiveData<Resource<Void>> getDeleteState() {
        return deleteState;
    }

    public void setQuery(@Nullable String value) {
        query = value;
    }

    public void setScope(@NonNull String value) {
        scope = value;
    }

    @NonNull
    public String getScope() {
        return scope;
    }

    public void setSort(@NonNull String value) {
        sort = value;
    }

    @NonNull
    public String getSort() {
        return sort;
    }

    /** Bỏ kết quả xóa đã xử lý để không chạy lại khi Fragment tạo lại view. */
    public void clearDeleteState() {
        deleteState.setValue(null);
    }


    // ==================== LẤY & LƯU DỮ LIỆU (ROOMDB & SERVER) ====================

    /** Tải dữ liệu từ RoomDB trước, đồng thời gọi server API để đồng bộ cache mới nhất. */
    public void load() {
        final String currentQuery = query;
        final boolean ownerOnly = SCOPE_MINE.equals(scope);
        final String currentSort = sort;

        // lấy dữ liệu từ RoomDB để hiển thị nhanh
        repository.loadCachedSets(currentQuery, ownerOnly, currentSort, sets::setValue);

        // đồng bộ lại từ server API rồi cập nhật lại từ RoomDB
        execute(
                repository.sets(currentQuery, scope, currentSort, 0, PAGE_SIZE)
                        .andThen(ignored -> repository.loadCachedSets(
                                currentQuery,
                                ownerOnly,
                                currentSort,
                                sets::postValue
                        )),
                remoteSetsState
        );
    }

    /** Xóa bộ thẻ trên server và cập nhật lại RoomDB. */
    public void delete(long id) {
        execute(repository.delete(id), deleteState);
    }
}

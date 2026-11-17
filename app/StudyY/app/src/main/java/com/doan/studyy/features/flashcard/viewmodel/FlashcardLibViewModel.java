package com.doan.studyy.features.flashcard.viewmodel;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;

import com.doan.studyy.core.network.Resource;
import com.doan.studyy.data.model.FlashcardPage;
import com.doan.studyy.features.flashcard.data.FlashcardLibRepository;

/** Trang thai man thu vien: tu khoa, pham vi (all/mine), cach sap xep va trang ket qua. */
public class FlashcardLibViewModel extends FlashcardViewModel {

    public static final String SCOPE_ALL = "all";
    public static final String SCOPE_MINE = "mine";

    public static final String SORT_NAME_ASC = "name_asc";
    public static final String SORT_NAME_DESC = "name_desc";
    public static final String SORT_NEWEST = "newest";
    public static final String SORT_OLDEST = "oldest";

    private static final int PAGE_SIZE = 20;

    private final FlashcardLibRepository repository = new FlashcardLibRepository();

    private final MutableLiveData<Resource<FlashcardPage>> sets = new MutableLiveData<>();

    private final MutableLiveData<Resource<Void>> deleteState = new MutableLiveData<>();

    private String query;
    private String scope = SCOPE_ALL;
    private String sort = SORT_NEWEST;

    public FlashcardLibViewModel() {
        super();
    }

    @NonNull
    public LiveData<Resource<FlashcardPage>> getSets() {
        return sets;
    }

    public void setQuery(@Nullable String value) {
        query = value;
    }

    public void setScope(@NonNull String value) {
        scope = value;
    }

    public void setSort(@NonNull String value) {
        sort = value;
    }

    @NonNull
    public String getSort() {
        return sort;
    }

    @NonNull
    public LiveData<Resource<Void>> getDeleteState() {
        return deleteState;
    }

    public void delete(long id) {
        execute(repository.delete(id), deleteState);
    }

    /** Bo ket qua xoa da xu ly de khong chay lai khi Fragment tao lai view. */
    public void clearDeleteState() {
        deleteState.setValue(null);
    }

    /** Tai lai trang dau theo bo loc hien tai. */
    public void load() {
        execute(repository.sets(query, scope, sort, 0, PAGE_SIZE), sets);
    }
}

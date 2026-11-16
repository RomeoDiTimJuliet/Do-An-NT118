package com.doan.studyy.features.flashcard.ui;

import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.lifecycle.ViewModelProvider;
import androidx.navigation.NavController;
import androidx.navigation.fragment.NavHostFragment;

import com.doan.studyy.R;
import com.doan.studyy.core.base.BaseScreenFragment;
import com.doan.studyy.core.navigation.NavRoutes;
import com.doan.studyy.core.network.Resource;
import com.doan.studyy.data.model.FlashcardPage;
import com.doan.studyy.data.model.FlashcardSetRemote;
import com.doan.studyy.databinding.S03FlashcardBaseFragmentBinding;
import com.doan.studyy.databinding.S03FlashcardSetItemBinding;
import com.doan.studyy.features.flashcard.viewmodel.FlashcardLibViewModel;

import java.util.Locale;

/**
 * Man hinh "Thu vien the" (module 3), ban so luoc.
 *
 * <p>Gan view theo ID trong {@code docs/functions_spec.md} voi
 * {@link FlashcardLibViewModel}: tim kiem, loc tat ca/cua toi, sap xep va danh
 * sach bo the. Moi bo duoc dung tu {@code s03_flashcard_set_item} vao danh sach
 * cua phan "tat ca"; dong mau trong layout bi thay the. Giao dien chi tiet de
 * nguoi lam giao dien hoan thien.
 */
public final class FlashcardLibFragment extends BaseScreenFragment {

    /** Key Bundle chua id bo the khi chuyen sang man hoc. */
    public static final String ARG_SET_ID = "flashcard_set_id";

    private static final long SEARCH_DELAY_MILLIS = 400L;

    private S03FlashcardBaseFragmentBinding binding;
    private FlashcardLibViewModel viewModel;

    private final Runnable searchTask = new Runnable() {
        @Override
        public void run() {
            if (viewModel != null && binding != null) {
                viewModel.setQuery(binding.etFlashcardSearch.getText().toString());
                viewModel.load();
            }
        }
    };

    public FlashcardLibFragment() {
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        binding = S03FlashcardBaseFragmentBinding.bind(view);
        viewModel = new ViewModelProvider(this).get(FlashcardLibViewModel.class);

        // Danh sach that nam trong khung "tat ca"; khung "cua toi" chi la mau.
        binding.incFlashcardMineItem.getRoot().setVisibility(View.GONE);
        binding.incFlashcardAllItem.getRoot().setVisibility(View.VISIBLE);
        binding.llFlashcardSortMenu.setVisibility(View.GONE);

        binding.etFlashcardSearch.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {
            }

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
            }

            @Override
            public void afterTextChanged(Editable s) {
                binding.etFlashcardSearch.removeCallbacks(searchTask);
                binding.etFlashcardSearch.postDelayed(searchTask, SEARCH_DELAY_MILLIS);
            }
        });

        binding.btnFlashcardFilterAll.setOnClickListener(v -> {
            viewModel.setScope(FlashcardLibViewModel.SCOPE_ALL);
            viewModel.load();
        });
        binding.btnFlashcardFilterMine.setOnClickListener(v -> {
            viewModel.setScope(FlashcardLibViewModel.SCOPE_MINE);
            viewModel.load();
        });

        binding.btnFlashcardSort.setOnClickListener(v -> {
            boolean open = binding.llFlashcardSortMenu.getVisibility() == View.VISIBLE;
            binding.llFlashcardSortMenu.setVisibility(open ? View.GONE : View.VISIBLE);
        });
        binding.cbFlashcardSortAz.setOnClickListener(
                v -> sortBy(FlashcardLibViewModel.SORT_NAME_ASC));
        binding.cbFlashcardSortZa.setOnClickListener(
                v -> sortBy(FlashcardLibViewModel.SORT_NAME_DESC));
        binding.cbFlashcardSortNewest.setOnClickListener(
                v -> sortBy(FlashcardLibViewModel.SORT_NEWEST));
        binding.cbFlashcardSortOldest.setOnClickListener(
                v -> sortBy(FlashcardLibViewModel.SORT_OLDEST));

        viewModel.getSets().observe(getViewLifecycleOwner(), this::showSets);
        viewModel.getError().observe(getViewLifecycleOwner(), error -> {
            if (error != null) {
                Toast.makeText(requireContext(), error.getUserMessage(), Toast.LENGTH_LONG).show();
                viewModel.clearError();
            }
        });

        viewModel.load();
    }

    @Override
    public void onDestroyView() {
        if (binding != null) {
            binding.etFlashcardSearch.removeCallbacks(searchTask);
        }
        binding = null;
        super.onDestroyView();
    }

    private void sortBy(@NonNull String sort) {
        binding.llFlashcardSortMenu.setVisibility(View.GONE);
        viewModel.setSort(sort);
        viewModel.load();
    }

    private void showSets(@Nullable Resource<FlashcardPage> resource) {
        if (resource == null || !resource.isSuccess() || resource.getData() == null) {
            return;
        }

        ViewGroup list = binding.incFlashcardAllItem.llFlashcardSetListAll;
        list.removeAllViews();

        for (FlashcardSetRemote set : resource.getData().getItems()) {
            S03FlashcardSetItemBinding row =
                    S03FlashcardSetItemBinding.inflate(getLayoutInflater(), list, false);
            row.tvFlashcardSetTitle.setText(set.getName());
            row.tvFlashcardSetCount.setText(String.format(
                    Locale.getDefault(), "%d thẻ", set.getCardCount()));
            row.btnFlashcardSetRoot.setOnClickListener(v -> openSet(set.getId()));
            list.addView(row.getRoot());
        }
    }

    private void openSet(long id) {
        NavController controller = NavHostFragment.findNavController(this);
        Bundle args = new Bundle();
        args.putLong(ARG_SET_ID, id);
        NavRoutes.navigate(controller, R.id.cl_flashcard_card_base_root, null, args);
    }
}

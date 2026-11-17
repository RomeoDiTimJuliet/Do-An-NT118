package com.doan.studyy.features.flashcard.ui;

import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AlertDialog;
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
            if (open) {
                binding.llFlashcardSortMenu.setVisibility(View.GONE);
            } else {
                showSortMenu();
            }
        });
        // Cham ra ngoai menu thi dong menu, van de danh sach tiep tuc cuon.
        binding.nsvFlashcardBaseContent.setOnTouchListener((v, event) -> {
            if (event.getActionMasked() == MotionEvent.ACTION_DOWN
                    && binding.llFlashcardSortMenu.getVisibility() == View.VISIBLE) {
                binding.llFlashcardSortMenu.setVisibility(View.GONE);
            }
            return false;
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
        viewModel.getDeleteState().observe(getViewLifecycleOwner(), state -> {
            if (state == null || !state.isSuccess()) {
                return;
            }
            viewModel.clearDeleteState();
            Toast.makeText(requireContext(), R.string.toast_flashcard_deleted,
                    Toast.LENGTH_SHORT).show();
            viewModel.load();
        });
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
        syncSortChecks();
        viewModel.load();
    }

    /** Tick dung cach sap xep dang ap dung; luon dung mot lua chon. */
    private void syncSortChecks() {
        String sort = viewModel.getSort();
        binding.cbFlashcardSortAz.setChecked(FlashcardLibViewModel.SORT_NAME_ASC.equals(sort));
        binding.cbFlashcardSortZa.setChecked(FlashcardLibViewModel.SORT_NAME_DESC.equals(sort));
        binding.cbFlashcardSortNewest.setChecked(FlashcardLibViewModel.SORT_NEWEST.equals(sort));
        binding.cbFlashcardSortOldest.setChecked(FlashcardLibViewModel.SORT_OLDEST.equals(sort));
    }

    /** Dat menu ngay duoi nut "Sap xep" (vi tri nut doi theo man hinh nen khong dung margin co dinh). */
    private void showSortMenu() {
        syncSortChecks();

        int[] button = new int[2];
        int[] root = new int[2];
        binding.btnFlashcardSort.getLocationInWindow(button);
        binding.getRoot().getLocationInWindow(root);

        ViewGroup.MarginLayoutParams params =
                (ViewGroup.MarginLayoutParams) binding.llFlashcardSortMenu.getLayoutParams();
        params.topMargin = button[1] - root[1] + binding.btnFlashcardSort.getHeight()
                + dp(4);
        binding.llFlashcardSortMenu.setLayoutParams(params);
        binding.llFlashcardSortMenu.setVisibility(View.VISIBLE);
        binding.llFlashcardSortMenu.bringToFront();
    }

    private void confirmDelete(@NonNull FlashcardSetRemote set) {
        new AlertDialog.Builder(requireContext())
                .setTitle(R.string.dlg_flashcard_delete_title)
                .setMessage(getString(R.string.dlg_flashcard_delete_message, set.getName()))
                .setPositiveButton(R.string.dlg_flashcard_delete_confirm,
                        (dialog, which) -> viewModel.delete(set.getId()))
                .setNegativeButton(R.string.dlg_flashcard_delete_cancel, null)
                .show();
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

            SwipeToDeleteLayout swipe = new SwipeToDeleteLayout(requireContext(), row.getRoot(),
                    getString(R.string.flashcard_action_delete),
                    getString(R.string.flashcard_action_edit));
            swipe.setSwipeEnabled(set.isOwner());
            swipe.setOnSwipeListener(() -> confirmDelete(set));
            swipe.setOnEditListener(() -> openEdit(set.getId()));
            LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            params.bottomMargin = dp(10);
            list.addView(swipe, params);
        }
    }

    private int dp(int value) {
        return Math.round(android.util.TypedValue.applyDimension(
                android.util.TypedValue.COMPLEX_UNIT_DIP, value,
                getResources().getDisplayMetrics()));
    }

    private void openEdit(long id) {
        NavController controller = NavHostFragment.findNavController(this);
        Bundle args = new Bundle();
        args.putLong(ARG_SET_ID, id);
        NavRoutes.navigate(controller, R.id.cl_flashcard_create_root, null, args);
    }

    private void openSet(long id) {
        NavController controller = NavHostFragment.findNavController(this);
        Bundle args = new Bundle();
        args.putLong(ARG_SET_ID, id);
        NavRoutes.navigate(controller, R.id.cl_flashcard_card_base_root, null, args);
    }
}

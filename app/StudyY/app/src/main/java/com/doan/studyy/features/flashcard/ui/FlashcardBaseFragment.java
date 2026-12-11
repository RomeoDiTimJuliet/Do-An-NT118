package com.doan.studyy.features.flashcard.ui;

import android.graphics.Color;
import android.graphics.Typeface;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AlertDialog;
import androidx.core.content.ContextCompat;
import androidx.lifecycle.ViewModelProvider;
import androidx.navigation.NavController;
import androidx.navigation.fragment.NavHostFragment;

import com.doan.studyy.R;
import com.doan.studyy.core.base.BaseScreenFragment;
import com.doan.studyy.core.navigation.NavRoutes;
import com.doan.studyy.data.local.db.StudyYDb;
import com.doan.studyy.databinding.S03FlashcardBaseFragmentBinding;
import com.doan.studyy.features.flashcard.ui.adapter.FlashcardSetAdapter;
import com.doan.studyy.features.flashcard.viewmodel.FlashcardBaseViewModel;
import com.doan.studyy.features.flashcard.viewmodel.FlashcardViewModel;

import java.util.List;

/**
 * Màn hình "Thư viện thẻ" (module 3).
 */
public final class FlashcardBaseFragment extends BaseScreenFragment {

    // ==================== KHỞI TẠO BIẾN CLASS ====================
    /** Key Bundle chứa id bộ thẻ khi chuyển sang màn học hoặc sửa. */
    public static final String ARG_SET_ID = "flashcard_set_id";
    private static final long SEARCH_DELAY_MILLIS = 400L;

    private S03FlashcardBaseFragmentBinding binding;
    private FlashcardBaseViewModel viewModel;

    // adapter của từng tab danh sách bộ thẻ
    private FlashcardSetAdapter allAdapter;
    private FlashcardSetAdapter mineAdapter;

    private final Runnable searchTask = new Runnable() {
        @Override
        public void run() {
            if (viewModel != null && binding != null) {
                viewModel.setQuery(binding.etFlashcardSearch.getText().toString());
                viewModel.load();
            }
        }
    };

    public FlashcardBaseFragment() {
    }


    // ==================== VÒNG ĐỜI (LIFECYCLE) ====================
    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        binding = S03FlashcardBaseFragmentBinding.bind(view);

        viewModel = new ViewModelProvider(
                this,
                new FlashcardViewModel.Factory(requireActivity().getApplication())
        ).get(FlashcardBaseViewModel.class);

        // ================= Gọi các hàm setup ban đầu =================
        setupRecyclerViews();
        displayFlashcardSets();
        setupSearch();
        setupTabs();
        setupSortMenu();

        binding.srlFlashcardBaseContent.setOnRefreshListener(() -> viewModel.load());
        viewModel.getLoading().observe(getViewLifecycleOwner(), loading ->
                binding.srlFlashcardBaseContent.setRefreshing(Boolean.TRUE.equals(loading)));

        viewModel.load();
    }

    @Override
    public void onResume() {
        super.onResume();
        if (viewModel != null) {
            viewModel.load();
        }
    }

    @Override
    public void onDestroyView() {
        if (binding != null) {
            binding.etFlashcardSearch.removeCallbacks(searchTask);
        }
        // giải phóng adapter và view khi fragment bị hủy giao diện để tránh rò rỉ bộ nhớ
        allAdapter = null;
        mineAdapter = null;
        binding = null;
        super.onDestroyView();
    }


    // ==================== HIỂN THỊ DỮ LIỆU (DISPLAY DATA) ====================

    // Khởi tạo RecyclerView và adapter cho cả hai tab "Tất cả" và "Của tôi"
    private void setupRecyclerViews() {
        if (binding == null) return;
        allAdapter = createAdapter();
        mineAdapter = createAdapter();

        binding.incFlashcardAllItem.rvFlashcardSetListAll.setAdapter(allAdapter);
        binding.incFlashcardMineItem.rvFlashcardSetListMine.setAdapter(mineAdapter);
        binding.llFlashcardSortMenu.setVisibility(View.GONE);
    }

    private FlashcardSetAdapter createAdapter() {
        return new FlashcardSetAdapter(new FlashcardSetAdapter.OnSetActionListener() {
            @Override
            public void onOpenSet(@NonNull StudyYDb.FlashcardSetEntity set) {
                openSet(set.setId);
            }

            @Override
            public void onEditSet(@NonNull StudyYDb.FlashcardSetEntity set) {
                openEdit(set.setId);
            }

            @Override
            public void onDeleteSet(@NonNull StudyYDb.FlashcardSetEntity set) {
                confirmDelete(set);
            }
        });
    }

    // Lắng nghe dữ liệu bộ thẻ, trạng thái xóa và thông báo lỗi
    private void displayFlashcardSets() {
        viewModel.getSets().observe(getViewLifecycleOwner(), this::showSets);

        viewModel.getDeleteState().observe(getViewLifecycleOwner(), state -> {
            if (state == null || !state.isSuccess()) {
                return;
            }
            viewModel.clearDeleteState();
            Toast.makeText(requireContext(), R.string.toast_flashcard_deleted, Toast.LENGTH_SHORT).show();
            viewModel.load();
        });

        viewModel.getError().observe(getViewLifecycleOwner(), error -> {
            if (error != null) {
                Toast.makeText(requireContext(), error.getUserMessage(), Toast.LENGTH_LONG).show();
                viewModel.clearError();
            }
        });
    }

    private void showSets(@Nullable List<StudyYDb.FlashcardSetEntity> list) {
        if (binding == null) return;
        boolean empty = list == null || list.isEmpty();
        if (FlashcardBaseViewModel.SCOPE_MINE.equals(viewModel.getScope())) {
            mineAdapter.submitList(list);
            binding.incFlashcardMineItem.tvFlashcardEmptyMine.setVisibility(empty ? View.VISIBLE : View.GONE);
        } else {
            allAdapter.submitList(list);
            binding.incFlashcardAllItem.tvFlashcardEmptyAll.setVisibility(empty ? View.VISIBLE : View.GONE);
        }
    }


    // ==================== TƯƠNG TÁC NGƯỜI DÙNG (USER INTERACTION) ====================

    // Thiết lập tìm kiếm có độ trễ 400ms
    private void setupSearch() {
        binding.etFlashcardSearch.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {
            }

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
            }

            @Override
            public void afterTextChanged(Editable s) {
                if (binding == null) return;
                binding.etFlashcardSearch.removeCallbacks(searchTask);
                binding.etFlashcardSearch.postDelayed(searchTask, SEARCH_DELAY_MILLIS);
            }
        });
    }

    // Thiết lập chuyển đổi giữa tab "Tất cả" và "Của tôi"
    private void setupTabs() {
        binding.btnFlashcardFilterAll.setOnClickListener(v -> {
            selectTab(false);
            viewModel.setScope(FlashcardBaseViewModel.SCOPE_ALL);
            viewModel.load();
        });
        binding.btnFlashcardFilterMine.setOnClickListener(v -> {
            selectTab(true);
            viewModel.setScope(FlashcardBaseViewModel.SCOPE_MINE);
            viewModel.load();
        });

        selectTab(FlashcardBaseViewModel.SCOPE_MINE.equals(viewModel.getScope()));
    }

    private void selectTab(boolean mine) {
        if (binding == null) return;
        binding.incFlashcardAllItem.getRoot().setVisibility(mine ? View.GONE : View.VISIBLE);
        binding.incFlashcardMineItem.getRoot().setVisibility(mine ? View.VISIBLE : View.GONE);

        updateTabStyle(binding.btnFlashcardFilterAll, !mine);
        updateTabStyle(binding.btnFlashcardFilterMine, mine);
    }

    private void updateTabStyle(@NonNull TextView tab, boolean isSelected) {
        if (isSelected) {
            tab.setBackgroundResource(R.drawable.bg_rectangle_13radius_blue_light);
            tab.setTextColor(ContextCompat.getColor(requireContext(), R.color.study_blue));
            tab.setTypeface(null, Typeface.BOLD);
        } else {
            tab.setBackgroundResource(R.drawable.bg_rectangle_13radius_white);
            tab.setTextColor(Color.parseColor("#ff5f6b84"));
            tab.setTypeface(null, Typeface.NORMAL);
        }
    }

    // Thiết lập menu sắp xếp
    private void setupSortMenu() {
        binding.btnFlashcardSort.setOnClickListener(v -> {
            boolean open = binding.llFlashcardSortMenu.getVisibility() == View.VISIBLE;
            if (open) {
                binding.llFlashcardSortMenu.setVisibility(View.GONE);
            } else {
                showSortMenu();
            }
        });

        // Chạm ra ngoài menu thì đóng menu, vẫn để danh sách tiếp tục cuộn
        binding.nsvFlashcardBaseContent.setOnTouchListener((v, event) -> {
            if (event.getActionMasked() == MotionEvent.ACTION_DOWN
                    && binding != null
                    && binding.llFlashcardSortMenu.getVisibility() == View.VISIBLE) {
                binding.llFlashcardSortMenu.setVisibility(View.GONE);
            }
            return false;
        });

        binding.cbFlashcardSortAz.setOnClickListener(v -> sortBy(FlashcardBaseViewModel.SORT_NAME_ASC));
        binding.cbFlashcardSortZa.setOnClickListener(v -> sortBy(FlashcardBaseViewModel.SORT_NAME_DESC));
        binding.cbFlashcardSortNewest.setOnClickListener(v -> sortBy(FlashcardBaseViewModel.SORT_NEWEST));
        binding.cbFlashcardSortOldest.setOnClickListener(v -> sortBy(FlashcardBaseViewModel.SORT_OLDEST));
    }

    private void sortBy(@NonNull String sort) {
        binding.llFlashcardSortMenu.setVisibility(View.GONE);
        viewModel.setSort(sort);
        syncSortChecks();
        viewModel.load();
    }

    /** Tick đúng cách sắp xếp đang áp dụng; luôn đúng một lựa chọn. */
    private void syncSortChecks() {
        String sort = viewModel.getSort();
        binding.cbFlashcardSortAz.setChecked(FlashcardBaseViewModel.SORT_NAME_ASC.equals(sort));
        binding.cbFlashcardSortZa.setChecked(FlashcardBaseViewModel.SORT_NAME_DESC.equals(sort));
        binding.cbFlashcardSortNewest.setChecked(FlashcardBaseViewModel.SORT_NEWEST.equals(sort));
        binding.cbFlashcardSortOldest.setChecked(FlashcardBaseViewModel.SORT_OLDEST.equals(sort));
    }

    /** Đặt menu ngay dưới nút "Sắp xếp". */
    private void showSortMenu() {
        syncSortChecks();

        int[] button = new int[2];
        int[] root = new int[2];
        binding.btnFlashcardSort.getLocationInWindow(button);
        binding.getRoot().getLocationInWindow(root);

        ViewGroup.MarginLayoutParams params =
                (ViewGroup.MarginLayoutParams) binding.llFlashcardSortMenu.getLayoutParams();
        params.topMargin = button[1] - root[1] + binding.btnFlashcardSort.getHeight() + dp(4);
        binding.llFlashcardSortMenu.setLayoutParams(params);
        binding.llFlashcardSortMenu.setVisibility(View.VISIBLE);
        binding.llFlashcardSortMenu.bringToFront();
    }

    private int dp(int value) {
        return Math.round(android.util.TypedValue.applyDimension(
                android.util.TypedValue.COMPLEX_UNIT_DIP, value,
                getResources().getDisplayMetrics()
        ));
    }


    // ==================== ĐIỀU HƯỚNG & HÀNH ĐỘNG (NAVIGATION & ACTIONS) ====================

    private void confirmDelete(@NonNull StudyYDb.FlashcardSetEntity set) {
        new AlertDialog.Builder(requireContext())
                .setTitle(R.string.dlg_flashcard_delete_title)
                .setMessage(getString(R.string.dlg_flashcard_delete_message, set.name))
                .setPositiveButton(R.string.dlg_flashcard_delete_confirm,
                        (dialog, which) -> viewModel.delete(set.setId))
                .setNegativeButton(R.string.dlg_flashcard_delete_cancel, null)
                .show();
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

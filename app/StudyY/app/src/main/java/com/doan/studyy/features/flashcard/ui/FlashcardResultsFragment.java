package com.doan.studyy.features.flashcard.ui;

import android.os.Bundle;
import android.view.View;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.lifecycle.ViewModelProvider;
import androidx.navigation.NavController;
import androidx.navigation.NavOptions;
import androidx.navigation.fragment.NavHostFragment;

import com.doan.studyy.R;
import com.doan.studyy.core.base.BaseScreenFragment;
import com.doan.studyy.core.navigation.NavRoutes;
import com.doan.studyy.databinding.S03FlashcardResultsFragmentBinding;
import com.doan.studyy.features.flashcard.viewmodel.FlashcardResultsViewModel;
import com.doan.studyy.features.flashcard.viewmodel.FlashcardViewModel;

/**
 * Màn hình "Kết quả flashcard" (module 3).
 */
public final class FlashcardResultsFragment extends BaseScreenFragment {

    // ==================== KHỞI TẠO BIẾN CLASS ====================
    public static final String ARG_MASTERED = "flashcard_mastered_ids";
    public static final String ARG_REVIEW = "flashcard_review_ids";
    public static final String ARG_SECONDS = "flashcard_seconds";

    private S03FlashcardResultsFragmentBinding binding;
    private FlashcardResultsViewModel viewModel;
    private long setId;

    public FlashcardResultsFragment() {
    }


    // ==================== VÒNG ĐỜI (LIFECYCLE) ====================
    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        binding = S03FlashcardResultsFragmentBinding.bind(view);

        viewModel = new ViewModelProvider(
                this,
                new FlashcardViewModel.Factory(requireActivity().getApplication())
        ).get(FlashcardResultsViewModel.class);

        Bundle args = getArguments() == null ? new Bundle() : getArguments();
        setId = args.getLong(FlashcardBaseFragment.ARG_SET_ID, 0L);
        long[] mastered = args.getLongArray(ARG_MASTERED);
        long[] review = args.getLongArray(ARG_REVIEW);
        long seconds = args.getLong(ARG_SECONDS, 0L);

        // ================= Gọi các hàm setup ban đầu =================
        displayResultsData();
        setupStudyActions();

        viewModel.loadResults(setId, mastered, review, seconds);
    }

    @Override
    public void onDestroyView() {
        binding = null;
        super.onDestroyView();
    }


    // ==================== HIỂN THỊ DỮ LIỆU (DISPLAY DATA) ====================

    private void displayResultsData() {
        viewModel.getScorePercentage().observe(getViewLifecycleOwner(), value -> {
            if (binding != null && value != null) {
                binding.tvFlashcardScorePercentage.setText(value);
            }
        });

        viewModel.getMasteredCountText().observe(getViewLifecycleOwner(), value -> {
            if (binding != null && value != null) {
                binding.tvFlashcardMasteredCountValue.setText(value);
            }
        });

        viewModel.getReviewCountText().observe(getViewLifecycleOwner(), value -> {
            if (binding != null && value != null) {
                binding.tvFlashcardReviewCountValue.setText(value);
            }
        });

        viewModel.getRunDurationText().observe(getViewLifecycleOwner(), value -> {
            if (binding != null && value != null) {
                binding.tvFlashcardDurationValue.setText(value);
            }
        });

        viewModel.getTotalDurationSeconds().observe(getViewLifecycleOwner(), totalSeconds -> {
            if (binding != null && totalSeconds != null && totalSeconds > 0L) {
                binding.tvFlashcardDuration.setText(getString(
                        R.string.tv_flashcard_duration_with_total,
                        formatDuration(totalSeconds)
                ));
            }
        });
    }

    /** {@code mm:ss}, hoặc {@code h:mm:ss} khi từ một giờ trở lên. */
    @NonNull
    static String formatDuration(long seconds) {
        return FlashcardResultsViewModel.formatDuration(seconds);
    }


    // ==================== ĐIỀU HƯỚNG & HÀNH ĐỘNG (NAVIGATION & ACTIONS) ====================

    private void setupStudyActions() {
        binding.btnFlashcardRetake.setOnClickListener(v -> {
            viewModel.prepareRetake(setId);
            study(setId, null, false);
        });

        binding.btnFlashcardReviewWrong.setOnClickListener(v -> {
            long[] reviewIds = viewModel.getReviewIds();
            if (reviewIds == null || reviewIds.length == 0) {
                viewModel.prepareRetake(setId);
                study(setId, null, false);
            } else {
                study(setId, reviewIds, true);
            }
        });
    }

    private void study(long targetSetId, @Nullable long[] onlyIds, boolean reviewOnly) {
        Bundle args = new Bundle();
        args.putLong(FlashcardBaseFragment.ARG_SET_ID, targetSetId);
        if (onlyIds != null) {
            args.putLongArray(FlashcardCardFragment.ARG_ONLY_CARD_IDS, onlyIds);
        }
        args.putBoolean(FlashcardCardFragment.ARG_REVIEW_ONLY, reviewOnly);

        NavOptions options = new NavOptions.Builder()
                .setPopUpTo(R.id.cl_flashcard_results_root, true)
                .build();
        NavController controller = NavHostFragment.findNavController(this);
        NavRoutes.navigate(controller, R.id.cl_flashcard_card_base_root, options, args);
    }
}

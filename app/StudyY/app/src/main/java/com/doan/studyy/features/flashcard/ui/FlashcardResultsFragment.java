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
import com.doan.studyy.features.flashcard.viewmodel.FlashcardSetViewModel;

import java.util.Locale;

/**
 * Man hinh "Ket qua flashcard" (module 3), ban so luoc.
 *
 * <p>Hien so the da thuoc, can on lai, thoi gian va ti le tu cac argument do
 * {@link FlashcardCardFragment} dat. Hai nut cuoi quay lai man hoc: hoc lai
 * ca bo, hoac chi cac the can on lai.
 */
public final class FlashcardResultsFragment extends BaseScreenFragment {

    public static final String ARG_MASTERED = "flashcard_mastered_ids";
    public static final String ARG_REVIEW = "flashcard_review_ids";
    public static final String ARG_SECONDS = "flashcard_seconds";

    private S03FlashcardResultsFragmentBinding binding;

    public FlashcardResultsFragment() {
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        binding = S03FlashcardResultsFragmentBinding.bind(view);

        Bundle args = getArguments() == null ? new Bundle() : getArguments();
        long setId = args.getLong(FlashcardLibFragment.ARG_SET_ID, 0L);
        long[] mastered = args.getLongArray(ARG_MASTERED);
        long[] review = args.getLongArray(ARG_REVIEW);
        long seconds = args.getLong(ARG_SECONDS, 0L);

        int known = mastered == null ? 0 : mastered.length;
        int again = review == null ? 0 : review.length;
        int rated = known + again;

        binding.tvFlashcardMasteredCountValue.setText(String.valueOf(known));
        binding.tvFlashcardReviewCountValue.setText(String.valueOf(again));
        binding.tvFlashcardDurationValue.setText(formatDuration(seconds));

        // Tong thoi gian hoc bo nay lay tu server (da gom luot vua ghi).
        if (setId != 0L) {
            FlashcardSetViewModel stats = new ViewModelProvider(this).get(FlashcardSetViewModel.class);
            stats.getStats().observe(getViewLifecycleOwner(), resource -> {
                if (binding == null || resource == null || !resource.isSuccess()
                        || resource.getData() == null) {
                    return;
                }
                binding.tvFlashcardDuration.setText(getString(
                        R.string.tv_flashcard_duration_with_total,
                        formatDuration(resource.getData().getTotalDurationSeconds())));
            });
            stats.loadStats(setId);
        }
        binding.tvFlashcardScorePercentage.setText(String.format(
                Locale.getDefault(), "%d%%", rated == 0 ? 0 : Math.round(100f * known / rated)));

        // Route trong screen_registry.json khong mang argument, nen dat lai o day.
        binding.btnFlashcardRetake.setOnClickListener(v -> study(setId, null));
        binding.btnFlashcardReviewWrong.setOnClickListener(v -> {
            if (review == null || review.length == 0) {
                study(setId, null);
            } else {
                study(setId, review);
            }
        });
    }

    @Override
    public void onDestroyView() {
        binding = null;
        super.onDestroyView();
    }

    /** {@code mm:ss}, hoac {@code h:mm:ss} khi tu mot gio tro len. */
    @NonNull
    static String formatDuration(long seconds) {
        long total = Math.max(0L, seconds);
        if (total >= 3600L) {
            return String.format(Locale.getDefault(), "%d:%02d:%02d",
                    total / 3600, (total % 3600) / 60, total % 60);
        }
        return String.format(Locale.getDefault(), "%02d:%02d", total / 60, total % 60);
    }

    private void study(long setId, @Nullable long[] onlyIds) {
        Bundle args = new Bundle();
        args.putLong(FlashcardLibFragment.ARG_SET_ID, setId);
        if (onlyIds != null) {
            args.putLongArray(FlashcardCardFragment.ARG_ONLY_CARD_IDS, onlyIds);
        }
        // Thay man ket qua bang luot hoc moi: Back khong chong len nhieu man ket qua.
        NavOptions options = new NavOptions.Builder()
                .setPopUpTo(R.id.cl_flashcard_results_root, true)
                .build();
        NavController controller = NavHostFragment.findNavController(this);
        NavRoutes.navigate(controller, R.id.cl_flashcard_card_base_root, options, args);
    }
}

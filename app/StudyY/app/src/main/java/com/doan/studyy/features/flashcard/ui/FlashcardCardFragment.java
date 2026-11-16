package com.doan.studyy.features.flashcard.ui;

import android.os.Bundle;
import android.os.SystemClock;
import android.view.View;
import android.widget.ImageView;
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
import com.doan.studyy.data.model.FlashcardRemote;
import com.doan.studyy.data.model.FlashcardResultRemote;
import com.doan.studyy.data.model.FlashcardSetRemote;
import com.doan.studyy.databinding.S03FlashcardCardBaseFragmentBinding;
import com.doan.studyy.features.flashcard.data.FlashcardImageLoader;
import com.doan.studyy.features.flashcard.viewmodel.FlashcardSetViewModel;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * Man hinh "Hoc the" (module 3), ban so luoc.
 *
 * <p>Nhan id bo the qua {@link FlashcardLibFragment#ARG_SET_ID}. Hien mat
 * truoc, lat de xem mat sau, danh dau "da thuoc" hoac "on lai"; het the thi
 * gui ket qua len server roi chuyen sang man ket qua. Hieu ung lat 3D va giao
 * dien chi tiet de nguoi lam giao dien hoan thien.
 */
public final class FlashcardCardFragment extends BaseScreenFragment {

    /** Tuy chon: mang id the, chi hoc cac the nay (dung cho "on lai the sai"). */
    public static final String ARG_ONLY_CARD_IDS = "flashcard_only_card_ids";

    private S03FlashcardCardBaseFragmentBinding binding;
    private FlashcardSetViewModel viewModel;

    private long setId;
    private long[] onlyIds;

    private final List<FlashcardRemote> deck = new ArrayList<>();
    private final List<Long> mastered = new ArrayList<>();
    private final List<Long> review = new ArrayList<>();
    private int index;
    private long startedAt;
    private boolean finishing;

    public FlashcardCardFragment() {
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        binding = S03FlashcardCardBaseFragmentBinding.bind(view);
        viewModel = new ViewModelProvider(this).get(FlashcardSetViewModel.class);

        Bundle args = getArguments();
        setId = args == null ? 0L : args.getLong(FlashcardLibFragment.ARG_SET_ID, 0L);
        onlyIds = args == null ? null : args.getLongArray(ARG_ONLY_CARD_IDS);

        if (setId == 0L) {
            Toast.makeText(requireContext(), "Chưa chọn bộ thẻ", Toast.LENGTH_SHORT).show();
            NavHostFragment.findNavController(this).popBackStack();
            return;
        }

        binding.layoutCardFront.btnFlashcardFlip.setOnClickListener(v -> showSide(true));
        binding.layoutCardFront.btnFlashcardNext.setOnClickListener(v -> advance());
        binding.layoutCardBack.btnFlashcardRateAgain.setOnClickListener(v -> rate(false));
        binding.layoutCardBack.btnFlashcardRateGood.setOnClickListener(v -> rate(true));
        binding.btnFlashcardPreviousCard.setOnClickListener(v -> previous());

        viewModel.getSet().observe(getViewLifecycleOwner(), this::onSetLoaded);
        viewModel.getResult().observe(getViewLifecycleOwner(), this::onResultSaved);
        viewModel.getError().observe(getViewLifecycleOwner(), error -> {
            if (error != null) {
                Toast.makeText(requireContext(), error.getUserMessage(), Toast.LENGTH_LONG).show();
                viewModel.clearError();
            }
        });

        showSide(false);
        if (!deck.isEmpty() && index < deck.size()) {
            // View duoc tao lai giua luot hoc (xoay man hinh...): ve lai the dang hoc.
            showCard();
        }
        viewModel.load(setId);
    }

    @Override
    public void onDestroyView() {
        binding = null;
        super.onDestroyView();
    }

    private void onSetLoaded(@Nullable Resource<FlashcardSetRemote> resource) {
        if (resource == null || !resource.isSuccess() || resource.getData() == null
                || !deck.isEmpty()) {
            return;
        }

        for (FlashcardRemote card : resource.getData().getCards()) {
            if (onlyIds == null || contains(onlyIds, card.getId())) {
                deck.add(card);
            }
        }

        if (deck.isEmpty()) {
            Toast.makeText(requireContext(), "Bộ thẻ chưa có thẻ nào", Toast.LENGTH_SHORT).show();
            NavHostFragment.findNavController(this).popBackStack();
            return;
        }

        startedAt = SystemClock.elapsedRealtime();
        showCard();
    }

    private static boolean contains(long[] ids, long id) {
        for (long value : ids) {
            if (value == id) {
                return true;
            }
        }
        return false;
    }

    private void showCard() {
        FlashcardRemote card = deck.get(index);

        binding.tvFlashcardProgressBadge.setText(String.format(
                Locale.getDefault(), "THẺ %02d / %02d", index + 1, deck.size()));
        binding.layoutCardFront.tvFlashcardTermText.setText(card.getTerm());
        binding.layoutCardBack.tvFlashcardTermText.setText(card.getTerm());
        binding.layoutCardBack.tvFlashcardDefinitionText.setText(card.getDefinition());
        showImage(binding.layoutCardFront.ivFlashcardIllustration, card.getId(), "front",
                card.hasFrontImage());
        showImage(binding.layoutCardBack.ivFlashcardImage, card.getId(), "back",
                card.hasBackImage());
        showSide(false);
    }

    /** Hien anh cua mot mat the; the khong co anh thi an khung anh. */
    private void showImage(
            @NonNull ImageView target,
            long cardId,
            @NonNull String side,
            boolean hasImage
    ) {
        target.setImageDrawable(null);
        target.setTag(cardId + "/" + side);

        if (!hasImage) {
            target.setVisibility(View.GONE);
            return;
        }

        target.setVisibility(View.VISIBLE);
        FlashcardImageLoader.load(cardId, side, bitmap -> {
            // Bo ket qua cu khi nguoi dung da sang the khac hoac roi man hinh.
            if (binding == null || !(cardId + "/" + side).equals(target.getTag())) {
                return;
            }
            if (bitmap == null) {
                target.setVisibility(View.GONE);
            } else {
                target.setImageBitmap(bitmap);
            }
        });
    }

    private void showSide(boolean back) {
        binding.layoutCardFront.getRoot().setVisibility(back ? View.GONE : View.VISIBLE);
        binding.layoutCardBack.getRoot().setVisibility(back ? View.VISIBLE : View.GONE);
    }

    /** Bo qua the nay, khong ghi nhan thuoc hay chua. */
    private void advance() {
        if (deck.isEmpty() || finishing) {
            return;
        }
        if (index + 1 >= deck.size()) {
            finish();
            return;
        }
        index++;
        showCard();
    }

    private void rate(boolean known) {
        if (deck.isEmpty() || finishing) {
            return;
        }
        Long id = deck.get(index).getId();
        mastered.remove(id);
        review.remove(id);
        (known ? mastered : review).add(id);
        advance();
    }

    private void previous() {
        if (deck.isEmpty() || finishing || index == 0) {
            return;
        }
        index--;
        Long id = deck.get(index).getId();
        mastered.remove(id);
        review.remove(id);
        showCard();
    }

    private void finish() {
        finishing = true;
        long seconds = Math.max(0L, (SystemClock.elapsedRealtime() - startedAt) / 1000L);
        viewModel.finishRun(setId, mastered, review, seconds, null);
    }

    /** Server luu xong thi sang man ket qua; loi mang van cho xem ket qua cuc bo. */
    private void onResultSaved(@Nullable Resource<FlashcardResultRemote> resource) {
        if (resource == null || resource.isLoading() || !finishing) {
            return;
        }
        finishing = false;

        long seconds = Math.max(0L, (SystemClock.elapsedRealtime() - startedAt) / 1000L);
        Bundle args = new Bundle();
        args.putLong(FlashcardLibFragment.ARG_SET_ID, setId);
        args.putLongArray(FlashcardResultsFragment.ARG_MASTERED, toArray(mastered));
        args.putLongArray(FlashcardResultsFragment.ARG_REVIEW, toArray(review));
        args.putLong(FlashcardResultsFragment.ARG_SECONDS, seconds);

        // Quay lai tu man ket qua thi bat dau luot moi, khong gui ket qua lan hai.
        deck.clear();
        mastered.clear();
        review.clear();
        index = 0;

        NavController controller = NavHostFragment.findNavController(this);
        NavRoutes.navigate(controller, R.id.cl_flashcard_results_root, null, args);
    }

    @NonNull
    static long[] toArray(@NonNull List<Long> values) {
        long[] result = new long[values.size()];
        for (int i = 0; i < result.length; i++) {
            result[i] = values.get(i);
        }
        return result;
    }
}

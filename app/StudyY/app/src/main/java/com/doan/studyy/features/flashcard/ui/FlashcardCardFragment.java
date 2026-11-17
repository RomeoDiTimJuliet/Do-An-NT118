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
import androidx.navigation.NavOptions;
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
    /** Thoi gian da hoc (ms), chi tinh luc man hinh dang mo; {@code resumedAt == 0} la dang tam dung. */
    private long studiedMillis;
    private long resumedAt;
    private long finalSeconds;
    private boolean finishing;
    private boolean flipping;
    private final FlashcardSessionTracker sessionTracker = new FlashcardSessionTracker();

    private static final long FLIP_HALF_MILLIS = 150L;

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

        flipping = false;
        float cameraDistance = 8000f * getResources().getDisplayMetrics().density;
        binding.layoutCardFront.clFlashcardCardContainer.setCameraDistance(cameraDistance);
        binding.layoutCardBack.clFlashcardCardContainer.setCameraDistance(cameraDistance);
        bindCardGestures(binding.layoutCardFront.clFlashcardCardContainer, true);
        bindCardGestures(binding.layoutCardBack.clFlashcardCardContainer, false);

        binding.layoutCardFront.btnFlashcardFlip.setOnClickListener(v -> flipTo(true));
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
    public void onResume() {
        super.onResume();
        if (!deck.isEmpty() && !finishing && resumedAt == 0L) {
            resumedAt = SystemClock.elapsedRealtime();
            sessionTracker.start();
        }
    }

    @Override
    public void onPause() {
        pauseTimer();
        sessionTracker.stop();
        super.onPause();
    }

    @Override
    public void onDestroyView() {
        binding = null;
        super.onDestroyView();
    }

    private void pauseTimer() {
        if (resumedAt != 0L) {
            studiedMillis += SystemClock.elapsedRealtime() - resumedAt;
            resumedAt = 0L;
        }
    }

    private long elapsedSeconds() {
        long total = studiedMillis;
        if (resumedAt != 0L) {
            total += SystemClock.elapsedRealtime() - resumedAt;
        }
        return Math.max(0L, total / 1000L);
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

        studiedMillis = 0L;
        resumedAt = isResumed() ? SystemClock.elapsedRealtime() : 0L;
        if (isResumed()) {
            sessionTracker.start();
        }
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
        binding.layoutCardFront.clFlashcardCardContainer.setRotationY(0f);
        binding.layoutCardBack.clFlashcardCardContainer.setRotationY(0f);
    }

    /** Cham the = lat; keo phai = da thuoc, keo trai = chua thuoc (ca hai mat). */
    private void bindCardGestures(@NonNull View card, boolean frontSide) {
        card.setOnClickListener(v -> flipTo(frontSide));
        card.setOnTouchListener(new CardSwipeListener(
                requireContext(), () -> flipping || finishing, this::rate, this::showSwipeHint));
    }

    /**
     * Icon hien dan khi keo the: {@code progress} tu -1 (chua thuoc, ben phai man hinh)
     * den 1 (da thuoc, ben trai); icon truot nhe tu duoi len khi dam dan.
     */
    private void showSwipeHint(float progress) {
        if (binding == null) {
            return;
        }
        float slide = 44f * getResources().getDisplayMetrics().density;
        float known = Math.max(0f, progress);
        float again = Math.max(0f, -progress);
        // Icon truot ngang tu mep man hinh vao vi tri, tu mo sang dam va phong to dan.
        binding.ivFlashcardSwipeKnown.setAlpha(known);
        binding.ivFlashcardSwipeKnown.setTranslationX(-(1f - known) * slide);
        binding.ivFlashcardSwipeKnown.setScaleX(0.7f + 0.3f * known);
        binding.ivFlashcardSwipeKnown.setScaleY(0.7f + 0.3f * known);
        binding.ivFlashcardSwipeReview.setAlpha(again);
        binding.ivFlashcardSwipeReview.setTranslationX((1f - again) * slide);
        binding.ivFlashcardSwipeReview.setScaleX(0.7f + 0.3f * again);
        binding.ivFlashcardSwipeReview.setScaleY(0.7f + 0.3f * again);
    }

    /** Lat the quanh truc doc: mat dang hien xoay den 90 do, doi mat, mat moi xoay ve 0. */
    private void flipTo(boolean back) {
        if (binding == null || flipping || deck.isEmpty() || finishing) {
            return;
        }
        flipping = true;

        View out = back ? binding.layoutCardFront.clFlashcardCardContainer
                : binding.layoutCardBack.clFlashcardCardContainer;
        View in = back ? binding.layoutCardBack.clFlashcardCardContainer
                : binding.layoutCardFront.clFlashcardCardContainer;

        out.animate().rotationY(90f).setDuration(FLIP_HALF_MILLIS).withEndAction(() -> {
            if (binding == null) {
                flipping = false;
                return;
            }
            showSide(back);
            in.setRotationY(-90f);
            in.animate().rotationY(0f).setDuration(FLIP_HALF_MILLIS)
                    .withEndAction(() -> flipping = false).start();
        }).start();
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
        pauseTimer();
        finalSeconds = elapsedSeconds();
        sessionTracker.stop();
        viewModel.finishRun(setId, mastered, review, finalSeconds, sessionTracker.lastSessionId());
    }

    /** Server luu xong thi sang man ket qua; loi mang van cho xem ket qua cuc bo. */
    private void onResultSaved(@Nullable Resource<FlashcardResultRemote> resource) {
        if (resource == null || resource.isLoading() || !finishing) {
            return;
        }
        finishing = false;

        long seconds = finalSeconds;
        Bundle args = new Bundle();
        args.putLong(FlashcardLibFragment.ARG_SET_ID, setId);
        args.putLongArray(FlashcardResultsFragment.ARG_MASTERED, toArray(mastered));
        args.putLongArray(FlashcardResultsFragment.ARG_REVIEW, toArray(review));
        args.putLong(FlashcardResultsFragment.ARG_SECONDS, seconds);

        deck.clear();
        mastered.clear();
        review.clear();
        index = 0;

        // Bo man hoc khoi back stack: Back tu man ket qua ve thu vien, khong mo luot hoc moi.
        NavOptions options = new NavOptions.Builder()
                .setPopUpTo(R.id.cl_flashcard_card_base_root, true)
                .build();
        NavController controller = NavHostFragment.findNavController(this);
        NavRoutes.navigate(controller, R.id.cl_flashcard_results_root, options, args);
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

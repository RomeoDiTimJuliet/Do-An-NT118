package com.doan.studyy.features.study.ui;

import android.os.Bundle;
import android.view.View;
import android.widget.Toast;

import androidx.activity.OnBackPressedCallback;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.lifecycle.ViewModelProvider;

import com.doan.studyy.R;
import com.doan.studyy.core.utils.DurationFormat;
import com.doan.studyy.data.model.StudySessionStatus;
import com.doan.studyy.databinding.S08StudyoutStudyingFragmentBinding;
import com.doan.studyy.features.study.viewmodel.StudyingViewModel;

/**
 * Man hinh 3/5: dong ho dang chay, phan tren dien thoai dang bi che.
 *
 * <p>Dong ho chi hien so giay do server tinh cong phan troi qua ke tu
 * {@code serverTime} — xem {@code StudySession#projectSecondsAt(long)}.
 *
 * <p>Nguoi dung nhac may len thi server chot gio ({@code pick-up}) va app sang
 * man hinh tam dung. Camera nhac may do {@code StudyTrackingService} phat
 * hien; man hinh nay chi doi khi server tra status {@code PAUSED}.
 */
public final class StudyingFragment extends StudyFragment {

    private S08StudyoutStudyingFragmentBinding binding;
    private StudyingViewModel viewModel;
    private boolean navigating;

    public StudyingFragment() {
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        binding = S08StudyoutStudyingFragmentBinding.bind(view);
        viewModel = new ViewModelProvider(this).get(StudyingViewModel.class);

        binding.btnStudyoutStudyingTimer.setText(DurationFormat.clock(0L));

        viewModel.getDisplaySeconds().observe(getViewLifecycleOwner(), seconds ->
                binding.btnStudyoutStudyingTimer.setText(
                        DurationFormat.clock(seconds == null ? 0L : seconds)));

        observeSession();

        // Back = nhac may len: dung dong ho truoc khi roi man hinh, neu khong
        // server van tinh gio trong khi nguoi dung da thoat.
        onClick(binding.btnStudyoutBack, this::pauseNow);

        requireActivity().getOnBackPressedDispatcher().addCallback(
                getViewLifecycleOwner(),
                new OnBackPressedCallback(true) {
                    @Override
                    public void handleOnBackPressed() {
                        pauseNow();
                    }
                }
        );

        viewModel.getError().observe(getViewLifecycleOwner(), error -> {
            if (error == null) {
                return;
            }
            Toast.makeText(requireContext(), error.getUserMessage(), Toast.LENGTH_LONG).show();
            viewModel.clearError();
            // 401/404: phien khong con ton tai o server, khong the dem tiep.
            if (error.getKind() == com.doan.studyy.core.network.ApiException.Kind.UNAUTHORIZED
                    || error.getKind() == com.doan.studyy.core.network.ApiException.Kind.NOT_FOUND) {
                exitToHome();
            }
        });
    }

    /** Nhac may len theo y nguoi dung (nut Back): server chot gio truoc. */
    private void pauseNow() {
        if (navigating) {
            return;
        }
        navigating = true;
        viewModel.pickUp();
        // Khong doi server: dong ho dung ngay, va man hinh tam dung se duoc
        // mo khi response ve ({@link #destinationForStatus}).
    }

    @Override
    protected int destinationForStatus(@NonNull StudySessionStatus status) {
        if (status == StudySessionStatus.PAUSED) {
            return R.id.cl_studyout_pause_root;
        }
        if (status == StudySessionStatus.COMPLETED
                || status == StudySessionStatus.CANCELLED) {
            return R.id.cl_studyout_summary_root;
        }
        return 0;
    }

    @Override
    public void onResume() {
        super.onResume();
        navigating = false;

        // Man hinh co the duoc mo lai sau khi app bi kill: doc lai so giay
        // server da tinh thay vi hien 00:00:00. Ham tu bo qua khi phien dang
        // chay hoac dang tao (tranh xoa mat phien vua tao).
        if (viewModel != null) {
            viewModel.refreshActiveIfIdle();
        }
    }
}

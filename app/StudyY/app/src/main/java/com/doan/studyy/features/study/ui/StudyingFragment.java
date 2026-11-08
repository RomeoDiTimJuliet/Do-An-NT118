package com.doan.studyy.features.study.ui;

import com.doan.studyy.R;
import com.doan.studyy.core.base.BaseScreenFragment;
import com.doan.studyy.databinding.S08StudyoutStudyingFragmentBinding;

import android.os.Bundle;
import android.view.View;
import android.content.Intent;

import androidx.navigation.NavOptions;
import androidx.navigation.fragment.NavHostFragment;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

public final class StudyingFragment extends BaseScreenFragment {

    private S08StudyoutStudyingFragmentBinding binding;

    public StudyingFragment() {
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        binding = S08StudyoutStudyingFragmentBinding.bind(view);

        // Load dynamic timer data onto UI
        getData();
    }

    // Template method to bind dynamic data to views (to be connected with ViewModel)
    private void getData() {
        String timerValue = getStudyingTimer();
        binding.btnStudyoutStudyingTimer.setText(timerValue);
    }

    // Helper method to get current studying timer string from ViewModel (currently demo/template)
    private String getStudyingTimer() {
        // TODO: Get studying timer value from ViewModel
        return "";
    }
}

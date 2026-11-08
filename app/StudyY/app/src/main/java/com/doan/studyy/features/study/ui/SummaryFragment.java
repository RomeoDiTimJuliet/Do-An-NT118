package com.doan.studyy.features.study.ui;

import com.doan.studyy.R;
import com.doan.studyy.core.base.BaseScreenFragment;
import com.doan.studyy.databinding.S08StudyoutSummaryFragmentBinding;

import android.os.Bundle;
import android.view.View;
import android.content.Intent;

import androidx.navigation.NavController;
import androidx.navigation.NavOptions;
import androidx.navigation.fragment.NavHostFragment;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

public final class SummaryFragment extends BaseScreenFragment {

    private S08StudyoutSummaryFragmentBinding binding;

    public SummaryFragment() {
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        binding = S08StudyoutSummaryFragmentBinding.bind(view);
        NavController navController = NavHostFragment.findNavController(this);

        // Both btn_studyout_complete ("Hoàn tất") and btn_studyout_back popBackStack then navigate to home screen
        View.OnClickListener finishToHomeListener = v -> {
            navController.popBackStack();
            NavOptions options = new NavOptions.Builder()
                    .setPopUpTo(R.id.studyout_nav, true)
                    .setLaunchSingleTop(true)
                    .build();

            navController.navigate(R.id.home_nav, null, options);
        };
        binding.btnStudyoutComplete.setOnClickListener(finishToHomeListener);
        binding.btnStudyoutBack.setOnClickListener(finishToHomeListener);

        // Load dynamic summary data onto UI
        getData();
    }

    // Template method to bind dynamic summary data to views (to be connected with ViewModel)
    private void getData() {
        String totalTime = getTotalTime();
        String outsideDuration = getOutsideDuration();
        String inAppDuration = getInAppDuration();

        binding.tvStudyoutTotalTimeValue.setText(totalTime);
        binding.tvStudyoutOutsideDuration.setText(outsideDuration);
        binding.tvStudyoutInAppDuration.setText(inAppDuration);
    }

    // Helper method to get total study duration string from ViewModel (currently demo/template)
    private String getTotalTime() {
        // TODO: Get total study time from ViewModel
        return "";
    }

    // Helper method to get study outside duration string from ViewModel (currently demo/template)
    private String getOutsideDuration() {
        // TODO: Get study outside duration from ViewModel
        return "";
    }

    // Helper method to get in-app study duration string from ViewModel (currently demo/template)
    private String getInAppDuration() {
        // TODO: Get in-app study duration from ViewModel
        return "";
    }
}

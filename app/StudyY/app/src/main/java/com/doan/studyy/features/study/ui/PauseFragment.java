package com.doan.studyy.features.study.ui;

import com.doan.studyy.R;
import com.doan.studyy.core.base.BaseScreenFragment;
import com.doan.studyy.databinding.S08StudyoutPauseFragmentBinding;

import android.os.Bundle;
import android.view.View;
import android.content.Intent;

import androidx.navigation.NavController;
import androidx.navigation.NavOptions;
import androidx.navigation.fragment.NavHostFragment;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

public final class PauseFragment extends BaseScreenFragment {

    private S08StudyoutPauseFragmentBinding binding;

    public PauseFragment() {
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        binding = S08StudyoutPauseFragmentBinding.bind(view);
        NavController navController = NavHostFragment.findNavController(this);

        // Handle finish button: pop back stack then navigate to home screen
        binding.btnStudyoutFinish.setOnClickListener(v -> {
            navController.popBackStack();
            NavOptions options = new NavOptions.Builder()
                    .setPopUpTo(R.id.studyout_nav, true)
                    .setLaunchSingleTop(true)
                    .build();

            navController.navigate(R.id.home_nav, null, options);
        });

        // Load dynamic pause timer data onto UI
        getData();
    }

    // Template method to bind dynamic data to views (to be connected with ViewModel)
    private void getData() {
        String pauseTimerValue = getPauseTimer();
        binding.tvStudyoutPauseTimer.setText(pauseTimerValue);
    }

    // Helper method to get paused timer string from ViewModel (currently demo/template)
    private String getPauseTimer() {
        // TODO: Get pause timer value from ViewModel
        return "";
    }
}

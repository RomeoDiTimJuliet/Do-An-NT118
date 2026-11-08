package com.doan.studyy.features.study.ui;

import com.doan.studyy.R;
import com.doan.studyy.core.base.BaseScreenFragment;
import com.doan.studyy.databinding.S08StudyoutWaitFragmentBinding;

import android.os.Bundle;
import android.view.View;
import android.content.Intent;

import androidx.navigation.NavController;
import androidx.navigation.NavOptions;
import androidx.navigation.fragment.NavHostFragment;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

public final class WaitFragment extends BaseScreenFragment {

    private S08StudyoutWaitFragmentBinding binding;

    public WaitFragment() {
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        binding = S08StudyoutWaitFragmentBinding.bind(view);
        NavController navController = NavHostFragment.findNavController(this);

        // Handle back button to return to previous screen
        binding.btnStudyoutBack.setOnClickListener(v -> {
            navController.popBackStack();
        });

        // Handle exit button: pop back stack then navigate to home screen
        binding.btnStudyoutExit.setOnClickListener(v -> {
            navController.popBackStack();
            NavOptions options = new NavOptions.Builder()
                    .setPopUpTo(R.id.studyout_nav, true)
                    .setLaunchSingleTop(true)
                    .build();

            navController.navigate(R.id.home_nav, null, options);
        });
    }
}

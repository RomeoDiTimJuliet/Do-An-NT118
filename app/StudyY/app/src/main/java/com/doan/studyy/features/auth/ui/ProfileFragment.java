package com.doan.studyy.features.auth.ui;

import com.doan.studyy.R;
import com.doan.studyy.core.base.BaseScreenFragment;
import com.doan.studyy.databinding.S01AuthProfileFragmentBinding;

import android.os.Bundle;
import android.view.View;
import android.content.Intent;

import androidx.navigation.NavOptions;
import androidx.navigation.fragment.NavHostFragment;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

public final class ProfileFragment extends BaseScreenFragment {

    private S01AuthProfileFragmentBinding binding;

    public ProfileFragment() {
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        binding = S01AuthProfileFragmentBinding.bind(view);

        //load dynamic user profile data from ViewModel (template method)
        getData();

        //handle when user clicks "Sửa hồ sơ" button
        //set visibility of the edit avatar pen icon and the name input container to VISIBLE
        //set initial text of the name input field to the current user name
        binding.btnAuthEditProfile.setOnClickListener( v -> {
            binding.btnAuthEditAvatar.setVisibility(View.VISIBLE);
            binding.llAuthNameInputContainer.setVisibility(View.VISIBLE);
            binding.etAuthUsername.setVisibility(View.VISIBLE);

            String currentName = binding.tvAuthUserNameDisplay.getText().toString();
            binding.tvAuthUserNameDisplay.setVisibility(View.GONE);
            binding.etAuthUsername.setText(currentName);
            binding.etAuthUsername.setSelection(currentName.length());
        });
    }

    //template method to load dynamic profile data into UI
    //this state is not taking from the viewmodel yet, just demo
    private void getData() {
        String currentName = getUserName();
        String currentEmail = getUserEmail();
        String currentInitials = getUserInitials();

        binding.tvAuthUserNameDisplay.setText(currentName);
        //initial text of name input is the current name of the user
        binding.etAuthUsername.setText(currentName);
        binding.tvAuthUserEmail.setText(currentEmail);
        binding.tvAuthAvatarInitials.setText(currentInitials);
    }

    //helper method to get current user name from ViewModel
    //TODO: replace demo value with actual user name from ViewModel
    private String getUserName() {
        return "Đoàn Đăng Nguyên";
    }

    //helper method to get current user email from ViewModel
    //TODO: replace demo value with actual user email from ViewModel
    private String getUserEmail() {
        return "nguyendoandang123@gmail.com";
    }

    //helper method to get user avatar initials from ViewModel
    //TODO: replace demo value with actual initials from ViewModel
    private String getUserInitials() {
        return "ĐN";
    }
}

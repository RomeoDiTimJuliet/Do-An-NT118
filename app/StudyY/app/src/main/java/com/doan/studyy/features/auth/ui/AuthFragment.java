package com.doan.studyy.features.auth.ui;

import com.doan.studyy.R;
import com.doan.studyy.core.base.BaseScreenFragment;
import com.doan.studyy.databinding.S01AuthLoginFragmentBinding;

import android.os.Bundle;
import android.text.InputType;
import android.view.View;
import android.content.Intent;

import androidx.navigation.NavOptions;
import androidx.navigation.fragment.NavHostFragment;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

public final class AuthFragment extends BaseScreenFragment {

    private S01AuthLoginFragmentBinding binding;
    private boolean isPasswordVisible = false;

    public AuthFragment() {
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        binding = S01AuthLoginFragmentBinding.bind(view);

        //load initial data from ViewModel (template method)
        getData();

        //handle toggle password visibility when clicking the eye icon
        //change the src of the eye icon and the inputType of the password field
        binding.btnAuthTogglePassword.setOnClickListener( v -> {
            isPasswordVisible = !isPasswordVisible;
            // Save the current typeface to prevent font reset after changing inputType
            android.graphics.Typeface currentTypeface = binding.etAuthPassword.getTypeface();
            if(isPasswordVisible) {
                binding.btnAuthTogglePassword.setImageResource(R.drawable.ic_eye_toggle_open);
                binding.etAuthPassword.setInputType(
                        InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_VISIBLE_PASSWORD
                );
            }
            else {
                binding.btnAuthTogglePassword.setImageResource(R.drawable.ic_eye_toggle_closed);
                binding.etAuthPassword.setInputType(
                        InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_PASSWORD
                );
            }
            // Restore the typeface
            binding.etAuthPassword.setTypeface(currentTypeface);
            //keep cursor at the end of the password input after changing inputType
            binding.etAuthPassword.setSelection(binding.etAuthPassword.getText().length());
        });

        //handle if the username and password is true
        //get the boolean value checking the authentication is true or not from the Viewmodel
        //this state is not taking from the viewmodel yet, just demo
        binding.btnAuthLogin.setOnClickListener( v -> {
            boolean isLoggedIn = checkLoginStatus();
            String username = binding.etAuthEmailPhone.getText().toString().trim();
            String password = binding.etAuthPassword.getText().toString().trim();
            if(isLoggedIn) {
                NavOptions options = new NavOptions.Builder()
                        .setPopUpTo(R.id.auth_nav, true)
                        .setLaunchSingleTop(true)
                        .build();

                NavHostFragment.findNavController(this).navigate(R.id.home_nav, null, options);
            }
            else if(username.isEmpty()) {
                binding.etAuthEmailPhone.setError("Vui lòng nhập số điện thoại hoặc địa chỉ gmail");
            }
            else if(password.isEmpty()) {
                binding.etAuthPassword.setError("Vui lòng nhập mật khẩu");
            }
            else {
                binding.tvAuthFalseCase.setText("Thông tin đăng nhập không chính xác");
            }
        });
    }

    //template method to get dynamic data from ViewModel
    //TODO: connect to ViewModel to observe or fetch saved login state/credentials
    private void getData() {
        //this state is not taking from the viewmodel yet, just demo
    }

    //helper method to check authentication result from ViewModel
    //TODO: replace demo value with actual login check from ViewModel
    private boolean checkLoginStatus() {
        return true;
    }
}

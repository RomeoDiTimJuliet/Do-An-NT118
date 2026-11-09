package com.doan.studyy.features.auth.ui;

import android.os.Bundle;
import android.view.View;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.lifecycle.ViewModelProvider;
import androidx.navigation.fragment.NavHostFragment;

import com.doan.studyy.core.base.BaseScreenFragment;
import com.doan.studyy.databinding.S01AuthForgotPassFragmentBinding;
import com.doan.studyy.features.auth.viewmodel.ForgotViewModel;

public final class ForgotFragment extends AuthFragment {

    private S01AuthForgotPassFragmentBinding binding;
    private ForgotViewModel forgotViewModel;

    public ForgotFragment() {
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        binding = S01AuthForgotPassFragmentBinding.bind(view);
        forgotViewModel = new ViewModelProvider(this).get(ForgotViewModel.class);

        forgotViewModel.getUsernameFormatValid().observe(getViewLifecycleOwner(), isValid ->
                binding.etAuthEmailPhone.setError(Boolean.FALSE.equals(isValid) ? "Sai định dạng" : null)
        );

        binding.btnAuthSendCode.setOnClickListener(v -> {
            String input = getText(binding.etAuthEmailPhone);
            forgotViewModel.validateAccount(input);
        });
    }

    // Giải phóng binding khi view bị hủy
    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}

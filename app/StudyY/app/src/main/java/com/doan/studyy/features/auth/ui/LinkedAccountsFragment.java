package com.doan.studyy.features.auth.ui;

import android.os.Bundle;
import android.view.View;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.lifecycle.ViewModelProvider;
import androidx.navigation.fragment.NavHostFragment;

import com.doan.studyy.R;
import com.doan.studyy.core.navigation.NavRoutes;
import com.doan.studyy.core.network.Resource;
import com.doan.studyy.data.model.User;
import com.doan.studyy.databinding.S01AuthLinkedAccountsFragmentBinding;
import com.doan.studyy.features.auth.data.GoogleSignInClient;
import com.doan.studyy.features.auth.viewmodel.LinkedAccountsViewModel;

/** Màn "Tài khoản liên kết": đổi số điện thoại (TOTP) và liên kết Google. */
public final class LinkedAccountsFragment extends AuthFragment {

    private S01AuthLinkedAccountsFragmentBinding binding;
    private LinkedAccountsViewModel viewModel;

    /** Đang mở bảng chọn Google; chặn bấm hai lần. */
    private boolean googleInFlight = false;

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        binding = S01AuthLinkedAccountsFragmentBinding.bind(view);
        viewModel = new ViewModelProvider(this).get(LinkedAccountsViewModel.class);

        viewModel.getUserLiveData().observe(getViewLifecycleOwner(), this::showUser);

        viewModel.getLocalError().observe(getViewLifecycleOwner(), resId -> {
            if (resId == null) {
                showError(binding.tvAuthLinkedPhoneError, null);
            } else {
                showError(binding.tvAuthLinkedPhoneError, getString(resId));
            }
        });

        viewModel.getPhoneState().observe(getViewLifecycleOwner(), resource -> {
            if (resource == null) {
                return;
            }
            setBusy(resource.isLoading());
            if (resource.isError()) {
                showError(binding.tvAuthLinkedPhoneError, resource.getErrorMessage());
            } else if (resource.isSuccess()) {
                // Backend thu hồi mọi phiên sau khi đổi số: về màn đăng nhập.
                Bundle args = new Bundle();
                args.putInt(LoginFragment.ARG_MESSAGE_RES, R.string.msg_auth_linked_phone_changed);
                NavHostFragment.findNavController(this)
                        .navigate(R.id.sv_auth_login_root, args, NavRoutes.clearAll());
            }
        });

        viewModel.getGoogleState().observe(getViewLifecycleOwner(), resource -> {
            if (resource == null) {
                return;
            }
            setBusy(resource.isLoading());
            if (resource.isLoading()) {
                return;
            }
            googleInFlight = false;
            if (resource.isError()) {
                showError(binding.tvAuthLinkedGoogleError, resource.getErrorMessage());
            } else if (resource.isSuccess()) {
                showError(binding.tvAuthLinkedGoogleError, null);
                showToast(getString(R.string.msg_auth_linked_google_done));
            }
        });

        binding.btnAuthLinkedChangePhone.setOnClickListener(v ->
                viewModel.changePhone(
                        binding.etAuthLinkedNewPhone.getText().toString(),
                        binding.etAuthLinkedCode.getText().toString()));

        binding.btnAuthLinkedGoogle.setOnClickListener(v -> startGoogleLink());

        viewModel.load();
    }

    private void showUser(@Nullable User user) {

        if (user == null || binding == null) {
            return;
        }

        String phone = user.getPhoneNumber();
        binding.tvAuthLinkedPhone.setText(phone == null ? "" : phone);

        boolean linked = user.isGoogleLinked();
        String email = user.getEmail();

        binding.tvAuthLinkedGoogleStatus.setText(
                !linked ? getString(R.string.tv_auth_linked_google_none)
                        : (email != null && !email.isEmpty() ? email
                        : getString(R.string.tv_auth_linked_google_label)));
        binding.tvAuthLinkedGoogleLocked.setVisibility(linked ? View.VISIBLE : View.GONE);
        binding.btnAuthLinkedGoogle.setVisibility(linked ? View.GONE : View.VISIBLE);
    }

    private void startGoogleLink() {

        if (googleInFlight) {
            return;
        }

        if (!GoogleSignInClient.isConfigured()) {
            showToast(getString(R.string.msg_auth_google_failed));
            return;
        }

        googleInFlight = true;
        showError(binding.tvAuthLinkedGoogleError, null);

        new GoogleSignInClient(requireContext()).requestIdToken(
                new GoogleSignInClient.Callback() {

                    @Override
                    public void onToken(@NonNull String idToken) {
                        if (viewModel != null && isAdded()) {
                            viewModel.linkGoogle(idToken);
                        } else {
                            googleInFlight = false;
                        }
                    }

                    @Override
                    public void onCancelled() {
                        googleInFlight = false;
                    }

                    @Override
                    public void onError(@NonNull String message) {
                        googleInFlight = false;
                        showToast(message);
                    }
                },
                this::isResumed);
    }

    private void setBusy(boolean busy) {
        if (binding == null) {
            return;
        }
        binding.pbAuthLinked.setVisibility(busy ? View.VISIBLE : View.GONE);
        binding.btnAuthLinkedChangePhone.setEnabled(!busy);
        binding.btnAuthLinkedGoogle.setEnabled(!busy);
    }

    private void showError(@NonNull TextView target, @Nullable String message) {
        if (message == null || message.isEmpty()) {
            target.setVisibility(View.GONE);
            return;
        }
        target.setText(message);
        target.setVisibility(View.VISIBLE);
    }

    private void showToast(@Nullable String message) {
        if (binding == null || !isAdded() || message == null || message.isEmpty()) {
            return;
        }
        Toast.makeText(requireContext(), message, Toast.LENGTH_LONG).show();
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}

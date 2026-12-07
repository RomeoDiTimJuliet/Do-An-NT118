package com.doan.studyy.features.ban.ui;

import android.os.Bundle;
import android.view.View;

import androidx.activity.OnBackPressedCallback;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.navigation.NavController;
import androidx.navigation.fragment.NavHostFragment;

import com.doan.studyy.R;
import com.doan.studyy.core.base.BaseScreenFragment;
import com.doan.studyy.core.navigation.NavRoutes;
import com.doan.studyy.databinding.S05BannedFragmentBinding;

/**
 * Màn hình báo bị chặn: khỏi một nhóm (chủ nhóm chặn) hoặc bị khóa tài khoản (quản trị viên).
 * Một màn dùng cho cả hai, khác nhau ở chữ và nút thoát.
 */
public final class BannedFragment extends BaseScreenFragment {

    public static final String ARG_KIND = "ban_kind";
    public static final String ARG_NAME = "ban_name";
    public static final String ARG_MESSAGE = "ban_message";
    public static final String KIND_GROUP = "group";
    public static final String KIND_ACCOUNT = "account";

    private S05BannedFragmentBinding binding;

    public BannedFragment() {
    }

    @NonNull
    public static Bundle groupArgs(@Nullable String groupName) {
        Bundle args = new Bundle();
        args.putString(ARG_KIND, KIND_GROUP);
        args.putString(ARG_NAME, groupName == null ? "" : groupName);
        return args;
    }

    @NonNull
    public static Bundle accountArgs(@Nullable String message) {
        Bundle args = new Bundle();
        args.putString(ARG_KIND, KIND_ACCOUNT);
        args.putString(ARG_MESSAGE, message == null ? "" : message);
        return args;
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        binding = S05BannedFragmentBinding.bind(view);

        Bundle args = getArguments();
        boolean account = args != null && KIND_ACCOUNT.equals(args.getString(ARG_KIND));
        if (account) {
            String message = args.getString(ARG_MESSAGE, "").trim();
            binding.tvBannedTitle.setText(R.string.ban_account_title);
            binding.tvBannedMessage.setText(message.isEmpty()
                    ? getString(R.string.ban_account_message_default)
                    : message + "\n" + getString(R.string.ban_account_hint));
            binding.btnBannedBack.setText(R.string.ban_account_button);
        } else {
            String name = args == null ? "" : args.getString(ARG_NAME, "").trim();
            binding.tvBannedTitle.setText(R.string.ban_group_title);
            binding.tvBannedMessage.setText(name.isEmpty()
                    ? getString(R.string.ban_group_message_no_name)
                    : getString(R.string.ban_group_message, name));
            binding.btnBannedBack.setText(R.string.ban_group_button);
        }

        binding.btnBannedBack.setOnClickListener(v -> exit(account));
        // Back không quay lại màn đã bị chặn: đi thẳng ra chỗ an toàn.
        requireActivity().getOnBackPressedDispatcher().addCallback(
                getViewLifecycleOwner(),
                new OnBackPressedCallback(true) {
                    @Override
                    public void handleOnBackPressed() {
                        exit(account);
                    }
                });
    }

    private void exit(boolean account) {
        NavController controller = NavHostFragment.findNavController(this);
        if (account) {
            NavRoutes.navigate(controller, R.id.sv_auth_login_root, NavRoutes.clearAll());
        } else {
            NavRoutes.navigateToTab(controller, R.id.cl_group_rooms_root);
        }
    }

    @Override
    public void onDestroyView() {
        binding = null;
        super.onDestroyView();
    }
}

package com.doan.studyy.features.auth.ui;

import android.graphics.Bitmap;
import android.net.Uri;
import android.os.Bundle;
import android.view.View;
import android.view.inputmethod.EditorInfo;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AlertDialog;
import androidx.lifecycle.ViewModelProvider;
import androidx.navigation.NavController;
import androidx.navigation.fragment.NavHostFragment;

import com.doan.studyy.R;
import com.doan.studyy.core.navigation.NavRoutes;
import com.doan.studyy.data.local.pref.SessionManager;
import com.doan.studyy.data.model.User;
import com.doan.studyy.databinding.S01AuthProfileFragmentBinding;
import com.doan.studyy.features.auth.data.AvatarLoader;
import com.doan.studyy.features.auth.viewmodel.ProfileViewModel;
import com.doan.studyy.features.flashcard.data.ImageCompressor;

public final class ProfileFragment extends AuthFragment {

    private S01AuthProfileFragmentBinding binding;
    private ProfileViewModel profileViewModel;
    private boolean isEditing = false;

    /** Màn cắt ảnh đang mở; phải đóng khi view bị hủy (xoay màn hình) để không rò cửa sổ. */
    @Nullable
    private android.app.Dialog cropDialog;

    /** True trong lúc đang chờ server lưu tên; chặn bấm hai lần. */
    private boolean isSaving = false;

    private final ActivityResultLauncher<String> avatarPickerLauncher =
            registerForActivityResult(new ActivityResultContracts.GetContent(), this::onAvatarPicked);

    // Bind views, observe ViewModel state directly, and attach UI listeners
    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        binding = S01AuthProfileFragmentBinding.bind(view);
        NavController navController = NavHostFragment.findNavController(this);
        profileViewModel = new ViewModelProvider(this).get(ProfileViewModel.class);

        profileViewModel.getNameLiveData().observe(getViewLifecycleOwner(), name -> {
            binding.tvAuthUserNameDisplay.setText(name);
            binding.etAuthUsername.setText(name);
        });

        profileViewModel.getInitialsLiveData().observe(getViewLifecycleOwner(), initials -> {
            android.widget.TextView tvInitials = binding.flAvatar.findViewById(R.id.tv_auth_avatar_initials);
            if (tvInitials != null) {
                tvInitials.setText(initials);
            }
        });

        profileViewModel.getEmailLiveData().observe(getViewLifecycleOwner(), email ->
                binding.tvAuthUserEmail.setText(email));

        // Ảnh đại diện lấy từ server: hiện lại mỗi khi hồ sơ hoặc ảnh vừa đổi.
        profileViewModel.getProfileState().observe(getViewLifecycleOwner(), resource -> {
            if (resource != null && resource.isSuccess()) {
                showAvatar();
            }
        });
        profileViewModel.getAvatarState().observe(getViewLifecycleOwner(), resource -> {
            if (resource == null) {
                return;
            }
            binding.btnAuthEditAvatar.setEnabled(!resource.isLoading());
            if (resource.isError()) {
                showToast(resource.getErrorMessage());
            } else if (resource.isSuccess()) {
                showAvatar();
            }
        });

        // Lắng nghe kết quả đăng xuất -> quay về màn hình đăng nhập
        profileViewModel.getLogoutState().observe(getViewLifecycleOwner(), resource -> {
            if (resource == null) return;
            binding.btnAuthLogout.setEnabled(!resource.isLoading());

            if (resource.isSuccess() || resource.isError()) {
                navController.navigate(R.id.sv_auth_login_root, null, NavRoutes.clearAll());
            }
        });

        // Nút Back quay lại màn hình trước
        binding.btnBack.setOnClickListener(v -> navController.navigateUp());

        // Nút Đăng xuất
        binding.btnAuthLogout.setOnClickListener(v -> profileViewModel.logout());

        binding.btnAuthEditAvatar.setOnClickListener(v -> {
            if (SessionManager.get().getUserAvatarVersion() > 0L) {
                new AlertDialog.Builder(requireContext())
                        .setItems(new String[]{"Chọn ảnh mới", "Xóa ảnh đại diện"}, (d, which) -> {
                            if (which == 0) {
                                avatarPickerLauncher.launch("image/*");
                            } else {
                                profileViewModel.deleteAvatar();
                            }
                        })
                        .show();
            } else {
                avatarPickerLauncher.launch("image/*");
            }
        });
        binding.btnAuthEditProfile.setOnClickListener(v -> {
            if (isEditing) requestSaveName();
            else startEditingName();
        });

        // Mở màn đổi mật khẩu: route btn_auth_password -> sv_auth_change_password_root
        // đã khai báo trong assets/screen_registry.json nên BaseScreenFragment
        // gắn listener sẵn; ở đây không gắn lại để tránh hai listener đè nhau.

        // Trạng thái lưu tên: khoá nút trong lúc gọi, hiện lỗi nếu server từ chối
        profileViewModel.getUpdateState().observe(getViewLifecycleOwner(), resource -> {

            if (resource == null) {
                return;
            }

            binding.btnAuthEditProfile.setEnabled(!resource.isLoading());

            if (resource.isLoading()) {
                return;
            }

            isSaving = false;

            if (resource.isError()) {
                // Không đóng chế độ sửa: người dùng phải sửa lại ngay tại chỗ,
                // nếu không họ sẽ tưởng đã lưu xong.
                binding.etAuthUsername.setError(resource.getErrorMessage());
                return;
            }

            if (resource.isSuccess()) {
                finishEditingName();
            }
        });

        binding.btnAuthClearName.setOnClickListener(v -> binding.etAuthUsername.setText(""));
        binding.etAuthUsername.setOnEditorActionListener((v, actionId, event) -> {
            if (actionId == EditorInfo.IME_ACTION_DONE) {
                requestSaveName();
                return true;
            }
            return false;
        });

        // Tải thông tin người dùng từ server khi màn hình được tạo
        profileViewModel.loadProfile();
    }

    /** Đọc ảnh vừa chọn ở luồng nền rồi mở màn cắt tròn; hủy ở màn cắt thì giữ nguyên ảnh cũ. */
    private void onAvatarPicked(@Nullable Uri uri) {
        if (uri == null || binding == null) {
            return;
        }
        final android.content.ContentResolver resolver = requireContext().getContentResolver();
        final View root = binding.getRoot();
        new Thread(() -> {
            final Bitmap decoded = ImageCompressor.decode(resolver, uri);
            root.post(() -> {
                if (binding == null || !isAdded() || requireActivity().isFinishing()) {
                    return;
                }
                if (decoded == null) {
                    showToast(getString(R.string.toast_flashcard_image_unreadable));
                    return;
                }
                dismissCropDialog();
                cropDialog = AvatarCropDialog.show(requireContext(), decoded, new AvatarCropDialog.Listener() {
                    @Override
                    public void onCropped(@NonNull Bitmap square) {
                        if (profileViewModel != null) {
                            profileViewModel.uploadAvatar(square);
                        }
                    }

                    @Override
                    public void onPickAnother() {
                        avatarPickerLauncher.launch("image/*");
                    }
                });
            });
        }, "studyy-avatar-decode").start();
    }

    private void showAvatar() {
        if (binding == null) {
            return;
        }
        android.widget.ImageView image = binding.flAvatar.findViewById(R.id.iv_avatar_image);
        View initials = binding.flAvatar.findViewById(R.id.tv_auth_avatar_initials);
        User user = profileViewModel.getCurrentUser();
        AvatarLoader.bind(image, initials,
                user != null ? user.getId() : SessionManager.get().getUserId());
    }

    private void showToast(@Nullable String message) {
        if (binding == null || !isAdded() || message == null || message.isEmpty()) {
            return;
        }
        Toast.makeText(requireContext(), message, Toast.LENGTH_LONG).show();
    }

    // Switch profile UI into name and avatar editing mode
    private void startEditingName() {
        isEditing = true;
        binding.btnAuthEditAvatar.setVisibility(View.VISIBLE);
        binding.llAuthNameInputContainer.setVisibility(View.VISIBLE);
        binding.etAuthUsername.setVisibility(View.VISIBLE);
        binding.tvAuthUserNameDisplay.setVisibility(View.GONE);
        binding.btnAuthEditProfile.setText(R.string.btn_auth_save_profile);
        binding.etAuthUsername.setError(null);
        binding.etAuthUsername.setText(binding.tvAuthUserNameDisplay.getText());
        binding.etAuthUsername.setSelection(binding.etAuthUsername.length());
        binding.etAuthUsername.requestFocus();
    }

    /**
     * Gửi tên mới lên server rồi mới thoát chế độ sửa.
     *
     * <p>Chế độ sửa chỉ đóng khi {@link ProfileViewModel#getUpdateState()} báo
     * thành công — nếu server từ chối (tên có số, quá dài...) thì ô nhập vẫn mở
     * và hiện lỗi ngay dưới nó, thay vì đóng lại như đã lưu được.
     */
    private void requestSaveName() {

        if (isSaving) {
            return;
        }

        String name = getText(binding.etAuthUsername);

        if (name.isEmpty()) {
            binding.etAuthUsername.setError(getString(R.string.msg_auth_name_required));
            return;
        }

        if (name.matches(".*\\d.*")) {
            binding.etAuthUsername.setError(getString(R.string.msg_auth_name_invalid));
            return;
        }

        isSaving = true;
        profileViewModel.updateName(name);
    }
    /** Đóng chế độ sửa và trả giao diện về trạng thái chỉ đọc. */
    private void finishEditingName() {
        isEditing = false;
        isSaving = false;
        binding.btnAuthEditAvatar.setVisibility(View.INVISIBLE);
        binding.llAuthNameInputContainer.setVisibility(View.GONE);
        binding.etAuthUsername.setVisibility(View.GONE);
        binding.tvAuthUserNameDisplay.setVisibility(View.VISIBLE);
        binding.btnAuthEditProfile.setText(R.string.tv_auth_edit_profile_btn);
    }

    // Clear view binding reference when view is destroyed
    @Override
    public void onDestroyView() {
        super.onDestroyView();
        dismissCropDialog();
        binding = null;
    }

    private void dismissCropDialog() {
        if (cropDialog != null) {
            cropDialog.dismiss();
            cropDialog = null;
        }
    }
}

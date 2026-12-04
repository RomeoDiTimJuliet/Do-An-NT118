package com.doan.studyy.features.group.ui;

import android.os.Bundle;
import android.view.View;
import android.widget.CheckBox;
import android.widget.EditText;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.navigation.NavOptions;
import androidx.navigation.fragment.NavHostFragment;

import com.doan.studyy.R;
import com.doan.studyy.core.base.BaseScreenFragment;
import com.doan.studyy.core.navigation.NavRoutes;
import com.doan.studyy.databinding.S05GroupCreateFragmentBinding;
import com.doan.studyy.features.group.data.GroupSampleData;
import com.doan.studyy.features.group.data.GroupSampleData.Group;

/** Màn "Tạo nhóm": kiểm tra form rồi thêm nhóm vào dữ liệu mẫu. */
public final class GroupCreateFragment extends BaseScreenFragment {

    private static final int DEFAULT_MAX = 50;
    private S05GroupCreateFragmentBinding binding;

    public GroupCreateFragment() {
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        binding = S05GroupCreateFragmentBinding.bind(view);

        // Layout là bản Figma: ô nhập có sẵn chữ mẫu nên xóa đi để người dùng tự nhập.
        binding.etGroupPassword.setVisibility(binding.cbGroupPassword.isChecked() ? View.VISIBLE : View.GONE);
        binding.cbGroupPassword.setOnCheckedChangeListener((b, checked) ->
                binding.etGroupPassword.setVisibility(checked ? View.VISIBLE : View.GONE));
        binding.btnGroupPasswordContainer.setOnClickListener(v -> binding.cbGroupPassword.toggle());

        binding.btnGroupCreate.setOnClickListener(v -> {
            String n = binding.etGroupName.getText().toString().trim();
            if (n.isEmpty()) {
                binding.etGroupName.setError("Nhập tên nhóm");
                return;
            }
            int limit = DEFAULT_MAX;
            String m = binding.etGroupMaxMembers.getText().toString().trim();
            if (!m.isEmpty()) {
                try {
                    limit = Integer.parseInt(m);
                } catch (NumberFormatException e) {
                    limit = 0;
                }
                if (limit < 2 || limit > 500) {
                    binding.etGroupMaxMembers.setError("Từ 2 đến 500");
                    return;
                }
            }
            String secret = null;
            if (binding.cbGroupPassword.isChecked()) {
                secret = binding.etGroupPassword.getText().toString();
                if (secret.length() < 4) {
                    binding.etGroupPassword.setError("Mật khẩu tối thiểu 4 ký tự");
                    return;
                }
            }

            Group g = GroupSampleData.create(n, binding.etGroupDescription.getText().toString().trim(), limit, secret);
            GroupSampleData.setCurrent(g.id);
            Toast.makeText(requireContext(), "Đã tạo nhóm", Toast.LENGTH_SHORT).show();

            NavOptions options = new NavOptions.Builder()
                    .setPopUpTo(R.id.cl_group_create_root, true)
                    .build();
            NavRoutes.navigate(NavHostFragment.findNavController(this),
                    R.id.cl_group_details_root, options);
        });
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}

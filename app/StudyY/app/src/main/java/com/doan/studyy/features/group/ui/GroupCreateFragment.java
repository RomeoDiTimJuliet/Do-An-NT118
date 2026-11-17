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
import com.doan.studyy.features.group.data.GroupSampleData;
import com.doan.studyy.features.group.data.GroupSampleData.Group;

/** Màn "Tạo nhóm": kiểm tra form rồi thêm nhóm vào dữ liệu mẫu. */
public final class GroupCreateFragment extends BaseScreenFragment {

    private static final int DEFAULT_MAX = 50;

    public GroupCreateFragment() {
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        // Layout là bản Figma: ô nhập có sẵn chữ mẫu nên xóa đi để người dùng tự nhập.
        EditText name = view.findViewById(R.id.et_group_name);
        EditText desc = view.findViewById(R.id.et_group_description);
        EditText max = view.findViewById(R.id.et_group_max_members);
        EditText pass = view.findViewById(R.id.et_group_password);
        CheckBox usePass = view.findViewById(R.id.cb_group_password);

        pass.setVisibility(usePass.isChecked() ? View.VISIBLE : View.GONE);
        usePass.setOnCheckedChangeListener((b, checked) ->
                pass.setVisibility(checked ? View.VISIBLE : View.GONE));
        View container = view.findViewById(R.id.btn_group_password_container);
        container.setOnClickListener(v -> usePass.toggle());

        view.findViewById(R.id.btn_group_create).setOnClickListener(v -> {
            String n = name.getText().toString().trim();
            if (n.isEmpty()) {
                name.setError("Nhập tên nhóm");
                return;
            }
            int limit = DEFAULT_MAX;
            String m = max.getText().toString().trim();
            if (!m.isEmpty()) {
                try {
                    limit = Integer.parseInt(m);
                } catch (NumberFormatException e) {
                    limit = 0;
                }
                if (limit < 2 || limit > 500) {
                    max.setError("Từ 2 đến 500");
                    return;
                }
            }
            String secret = null;
            if (usePass.isChecked()) {
                secret = pass.getText().toString();
                if (secret.length() < 4) {
                    pass.setError("Mật khẩu tối thiểu 4 ký tự");
                    return;
                }
            }

            Group g = GroupSampleData.create(n, desc.getText().toString().trim(), limit, secret);
            GroupSampleData.setCurrent(g.id);
            Toast.makeText(requireContext(), "Đã tạo nhóm", Toast.LENGTH_SHORT).show();

            NavOptions options = new NavOptions.Builder()
                    .setPopUpTo(R.id.cl_group_create_root, true)
                    .build();
            NavRoutes.navigate(NavHostFragment.findNavController(this),
                    R.id.cl_group_details_root, options);
        });
    }
}

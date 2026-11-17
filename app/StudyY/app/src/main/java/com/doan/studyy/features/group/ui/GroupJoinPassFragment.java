package com.doan.studyy.features.group.ui;

import android.os.Bundle;
import android.view.View;
import android.widget.EditText;
import android.widget.TextView;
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

/** Màn "Nhập mật khẩu": kiểm tra mật khẩu và chỗ trống rồi mới cho vào nhóm. */
public final class GroupJoinPassFragment extends BaseScreenFragment {

    public GroupJoinPassFragment() {
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        Group group = GroupSampleData.current();
        ((TextView) view.findViewById(R.id.tv_group_room_name)).setText(group.name);
        ((TextView) view.findViewById(R.id.tv_group_member_status))
                .setText(group.members() + "/" + group.max + " thành viên");

        EditText input = view.findViewById(R.id.et_group_password);
        view.findViewById(R.id.btn_group_join_confirm).setOnClickListener(v -> {
            if (group.isFull()) {
                Toast.makeText(requireContext(), "Nhóm đã đầy", Toast.LENGTH_SHORT).show();
                return;
            }
            if (!group.checkPassword(input.getText().toString())) {
                input.setError("Sai mật khẩu");
                return;
            }
            group.join();
            NavOptions options = new NavOptions.Builder()
                    .setPopUpTo(R.id.cl_group_join_pass_root, true)
                    .build();
            NavRoutes.navigate(NavHostFragment.findNavController(this),
                    R.id.cl_group_details_root, options);
        });
    }
}

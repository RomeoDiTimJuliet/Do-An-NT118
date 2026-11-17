package com.doan.studyy.features.group.ui;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AlertDialog;

import com.doan.studyy.R;
import com.doan.studyy.core.base.BaseScreenFragment;
import com.doan.studyy.features.group.data.GroupSampleData;
import com.doan.studyy.features.group.data.GroupSampleData.Group;

import java.util.List;

/** Màn "Thành viên": nhóm trưởng là người đầu tiên, các thành viên còn lại có thể bị chặn. */
public final class GroupMembersFragment extends BaseScreenFragment {

    private View root;

    public GroupMembersFragment() {
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        root = view;
        render();
    }

    private void render() {
        Group group = GroupSampleData.current();
        List<String> members = GroupSampleData.members(group);

        ((TextView) root.findViewById(R.id.tv_group_member_count))
                .setText(members.size() + " thành viên hiện tại");

        LinearLayout list = root.findViewById(R.id.ll_group_members_list);
        list.removeAllViews();
        LayoutInflater inflater = LayoutInflater.from(root.getContext());

        for (int i = 0; i < members.size(); i++) {
            String name = members.get(i);
            boolean leader = name.equals(GroupSampleData.MEMBER_POOL.get(0));
            View row = inflater.inflate(R.layout.s05_group_member_box_item, list, false);
            ((TextView) row.findViewById(R.id.tv_group_member_name))
                    .setText(leader ? name + " (Nhóm trưởng)" : name);

            View more = row.findViewById(R.id.btn_group_member_more);
            if (leader) {
                more.setVisibility(View.GONE);
            } else {
                more.setOnClickListener(v -> new AlertDialog.Builder(requireContext())
                        .setTitle(name)
                        .setMessage("Chặn thành viên này khỏi nhóm?")
                        .setNegativeButton("Hủy", null)
                        .setPositiveButton("Chặn", (d, w) -> {
                            GroupSampleData.block(name);
                            render();
                        })
                        .show());
            }
            list.addView(row);
        }
    }
}

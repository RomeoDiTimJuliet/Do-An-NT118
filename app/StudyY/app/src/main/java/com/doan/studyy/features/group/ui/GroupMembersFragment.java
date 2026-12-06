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
import com.doan.studyy.databinding.S05GroupMemberBoxItemBinding;
import com.doan.studyy.databinding.S05GroupMembersFragmentBinding;
import com.doan.studyy.features.group.data.GroupSampleData;
import com.doan.studyy.features.group.data.GroupSampleData.Group;

import java.util.List;

/** Màn "Thành viên": nhóm trưởng là người đầu tiên, các thành viên còn lại có thể bị chặn. */
public final class GroupMembersFragment extends BaseScreenFragment {

    private S05GroupMembersFragmentBinding binding;

    public GroupMembersFragment() {
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        binding = S05GroupMembersFragmentBinding.bind(view);
        render();
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }

    private void render() {
        if (binding == null) return;
        Group group = GroupSampleData.current();
        List<String> members = GroupSampleData.members(group);

        binding.tvGroupMemberCount.setText(members.size() + " thành viên hiện tại");

        LinearLayout list = binding.llGroupMembersList;
        list.removeAllViews();
        LayoutInflater inflater = LayoutInflater.from(requireContext());

        for (int i = 0; i < members.size(); i++) {
            String name = members.get(i);
            boolean leader = name.equals(GroupSampleData.MEMBER_POOL.get(0));
            S05GroupMemberBoxItemBinding rowBinding = S05GroupMemberBoxItemBinding.inflate(inflater, list, false);
            rowBinding.tvGroupMemberName.setText(leader ? name + " (Nhóm trưởng)" : name);

            if (leader) {
                rowBinding.btnGroupMemberMore.setVisibility(View.GONE);
            } else {
                rowBinding.btnGroupMemberMore.setOnClickListener(v -> new AlertDialog.Builder(requireContext())
                        .setTitle(name)
                        .setMessage("Chặn thành viên này khỏi nhóm?")
                        .setNegativeButton("Hủy", null)
                        .setPositiveButton("Chặn", (d, w) -> {
                            GroupSampleData.block(name);
                            render();
                        })
                        .show());
            }
            list.addView(rowBinding.getRoot());
        }
    }
}

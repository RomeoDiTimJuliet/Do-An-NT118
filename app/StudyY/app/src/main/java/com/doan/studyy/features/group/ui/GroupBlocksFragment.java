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
import com.doan.studyy.databinding.S05GroupBlocksFragmentBinding;
import com.doan.studyy.databinding.S05GroupMemberBoxItemBinding;
import com.doan.studyy.features.group.data.GroupSampleData;

import java.util.ArrayList;
import java.util.List;

/** Màn "Danh sách chặn": bấm dấu ba chấm để bỏ chặn. */
public final class GroupBlocksFragment extends BaseScreenFragment {

    private S05GroupBlocksFragmentBinding binding;

    public GroupBlocksFragment() {
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        binding = S05GroupBlocksFragmentBinding.bind(view);
        render();
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }

    private void render() {
        if (binding == null) return;
        LinearLayout list = binding.llGroupBlocksContainer;
        View empty = binding.tvGroupEmptyText;

        // Bỏ dòng mẫu của bản Figma, giữ lại dòng thông báo trống.
        for (int i = list.getChildCount() - 1; i >= 0; i--) {
            if (list.getChildAt(i) != empty) {
                list.removeViewAt(i);
            }
        }

        List<String> blocked = new ArrayList<>(GroupSampleData.blocked());
        empty.setVisibility(blocked.isEmpty() ? View.VISIBLE : View.GONE);

        LayoutInflater inflater = LayoutInflater.from(requireContext());
        for (String name : blocked) {
            S05GroupMemberBoxItemBinding rowBinding = S05GroupMemberBoxItemBinding.inflate(inflater, list, false);
            rowBinding.tvGroupMemberName.setText(name);
            rowBinding.btnGroupMemberMore.setOnClickListener(v ->
                    new AlertDialog.Builder(requireContext())
                            .setTitle(name)
                            .setMessage("Bỏ chặn thành viên này?")
                            .setNegativeButton("Hủy", null)
                            .setPositiveButton("Bỏ chặn", (d, w) -> {
                                GroupSampleData.unblock(name);
                                render();
                            })
                            .show());
            list.addView(rowBinding.getRoot());
        }
    }
}

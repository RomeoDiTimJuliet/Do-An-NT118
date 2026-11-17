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

import java.util.ArrayList;
import java.util.List;

/** Màn "Danh sách chặn": bấm dấu ba chấm để bỏ chặn. */
public final class GroupBlocksFragment extends BaseScreenFragment {

    private View root;

    public GroupBlocksFragment() {
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        root = view;
        render();
    }

    private void render() {
        LinearLayout list = root.findViewById(R.id.ll_group_blocks_container);
        View empty = root.findViewById(R.id.tv_group_empty_text);

        // Bỏ dòng mẫu của bản Figma, giữ lại dòng thông báo trống.
        for (int i = list.getChildCount() - 1; i >= 0; i--) {
            if (list.getChildAt(i) != empty) {
                list.removeViewAt(i);
            }
        }

        List<String> blocked = new ArrayList<>(GroupSampleData.blocked());
        empty.setVisibility(blocked.isEmpty() ? View.VISIBLE : View.GONE);

        LayoutInflater inflater = LayoutInflater.from(root.getContext());
        for (String name : blocked) {
            View row = inflater.inflate(R.layout.s05_group_member_box_item, list, false);
            ((TextView) row.findViewById(R.id.tv_group_member_name)).setText(name);
            row.findViewById(R.id.btn_group_member_more).setOnClickListener(v ->
                    new AlertDialog.Builder(requireContext())
                            .setTitle(name)
                            .setMessage("Bỏ chặn thành viên này?")
                            .setNegativeButton("Hủy", null)
                            .setPositiveButton("Bỏ chặn", (d, w) -> {
                                GroupSampleData.unblock(name);
                                render();
                            })
                            .show());
            list.addView(row);
        }
    }
}

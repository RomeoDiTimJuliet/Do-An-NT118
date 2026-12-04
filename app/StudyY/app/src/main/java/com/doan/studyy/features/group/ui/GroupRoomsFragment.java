package com.doan.studyy.features.group.ui;

import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.CheckBox;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;
import androidx.navigation.fragment.NavHostFragment;

import com.doan.studyy.R;
import com.doan.studyy.core.base.BaseScreenFragment;
import com.doan.studyy.core.navigation.NavRoutes;
import com.doan.studyy.databinding.S05GroupRoomsFragmentBinding;
import com.doan.studyy.databinding.S05GroupSetItemBinding;
import com.doan.studyy.features.group.data.GroupSampleData;
import com.doan.studyy.features.group.data.GroupSampleData.Group;
import com.doan.studyy.features.group.data.GroupSampleData.Sort;

import java.util.List;

/** Màn "Danh sách nhóm": hai tab, tìm kiếm, sắp xếp. Dữ liệu mẫu trong bộ nhớ. */
public final class GroupRoomsFragment extends BaseScreenFragment {

    private boolean joinedTab = true;
    private Sort sort = Sort.AZ;
    private S05GroupRoomsFragmentBinding binding;

    public GroupRoomsFragment() {
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        binding = S05GroupRoomsFragmentBinding.bind(view);

        binding.btnGroupFilterMyRooms.setOnClickListener(v -> {
            joinedTab = true;
            render();
        });
        binding.btnGroupFilterExplore.setOnClickListener(v -> {
            joinedTab = false;
            render();
        });

        binding.etGroupSearch.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {
            }

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
            }

            @Override
            public void afterTextChanged(Editable s) {
                render();
            }
        });

        View menu = binding.llGroupSortMenu;
        binding.btnGroupSort.setOnClickListener(v ->
                menu.setVisibility(menu.getVisibility() == View.VISIBLE ? View.GONE : View.VISIBLE));

        bindSort(binding.cbGroupSortAz, Sort.AZ);
        bindSort(binding.cbGroupSortZa, Sort.ZA);
        bindSort(binding.cbGroupSortNewest, Sort.NEWEST);
        bindSort(binding.cbGroupSortOldest, Sort.OLDEST);
        bindSort(binding.cbGroupSortMost, Sort.MOST);
        bindSort(binding.cbGroupSortLeast, Sort.LEAST);

        render();
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }

    private void bindSort(CheckBox box, Sort value) {
        box.setChecked(value == sort);
        box.setOnClickListener(v -> {
            sort = value;
            CheckBox[] boxes = {binding.cbGroupSortAz, binding.cbGroupSortZa, binding.cbGroupSortNewest,
                    binding.cbGroupSortOldest, binding.cbGroupSortMost, binding.cbGroupSortLeast};
            for (CheckBox other : boxes) {
                other.setChecked(other == box);
            }
            binding.llGroupSortMenu.setVisibility(View.GONE);
            render();
        });
    }

    private void render() {
        if (binding == null) return;

        View mine = binding.incGroupMyGroups.getRoot();
        View discover = binding.incGroupDiscover.getRoot();
        mine.setVisibility(joinedTab ? View.VISIBLE : View.GONE);
        discover.setVisibility(joinedTab ? View.GONE : View.VISIBLE);
        styleTabs();

        String query = binding.etGroupSearch.getText().toString();
        List<Group> groups = GroupSampleData.filter(joinedTab, query, sort);

        LinearLayout list = joinedTab ? binding.incGroupMyGroups.llGroupList : binding.incGroupDiscover.llGroupDiscoverList;
        View empty = joinedTab ? binding.incGroupMyGroups.tvGroupEmptyList : binding.incGroupDiscover.tvGroupDiscoverEmptyList;

        // Bỏ các dòng mẫu của bản Figma trước khi đổ dữ liệu thật.
        list.removeAllViews();
        LayoutInflater inflater = LayoutInflater.from(requireContext());
        int gap = (int) (5 * getResources().getDisplayMetrics().density);

        for (Group g : groups) {
            S05GroupSetItemBinding itemBinding = S05GroupSetItemBinding.inflate(inflater, list, false);
            itemBinding.tvGroupSetTitle.setText(g.name);
            String lock = g.hasPassword ? " · Có mật khẩu" : "";
            itemBinding.tvGroupSetSubtitle.setText(g.members() + "/" + g.max + " thành viên" + lock);

            LinearLayout.LayoutParams lp = (LinearLayout.LayoutParams) itemBinding.getRoot().getLayoutParams();
            lp.bottomMargin = gap;
            itemBinding.getRoot().setLayoutParams(lp);

            itemBinding.getRoot().setOnClickListener(v -> open(g));
            list.addView(itemBinding.getRoot());
        }

        empty.setVisibility(groups.isEmpty() ? View.VISIBLE : View.GONE);
    }

    private void open(Group g) {
        GroupSampleData.setCurrent(g.id);
        int dest = !g.isJoined() && g.hasPassword
                ? R.id.cl_group_join_pass_root
                : R.id.cl_group_details_root;
        NavRoutes.navigate(NavHostFragment.findNavController(this), dest);
    }

    private void styleTabs() {
        if (binding == null) return;
        TextView[] tabs = {binding.btnGroupFilterMyRooms, binding.btnGroupFilterExplore};
        for (int i = 0; i < tabs.length; i++) {
            boolean on = (i == 0) == joinedTab;
            TextView tab = tabs[i];
            tab.setBackgroundResource(on
                    ? R.drawable.bg_rectangle_13radius_blue_light
                    : R.drawable.bg_rectangle_13radius_white);
            tab.setTextColor(ContextCompat.getColor(requireContext(),
                    on ? R.color.study_blue : R.color.study_muted));
        }
    }
}

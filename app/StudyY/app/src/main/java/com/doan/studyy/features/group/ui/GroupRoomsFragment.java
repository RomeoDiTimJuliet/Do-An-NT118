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
import com.doan.studyy.features.group.data.GroupSampleData;
import com.doan.studyy.features.group.data.GroupSampleData.Group;
import com.doan.studyy.features.group.data.GroupSampleData.Sort;

import java.util.List;

/** Màn "Danh sách nhóm": hai tab, tìm kiếm, sắp xếp. Dữ liệu mẫu trong bộ nhớ. */
public final class GroupRoomsFragment extends BaseScreenFragment {

    private boolean joinedTab = true;
    private Sort sort = Sort.AZ;
    private View root;

    public GroupRoomsFragment() {
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        root = view;

        view.findViewById(R.id.btn_group_filter_my_rooms).setOnClickListener(v -> {
            joinedTab = true;
            render();
        });
        view.findViewById(R.id.btn_group_filter_explore).setOnClickListener(v -> {
            joinedTab = false;
            render();
        });

        EditText search = view.findViewById(R.id.et_group_search);
        search.addTextChangedListener(new TextWatcher() {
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

        View menu = view.findViewById(R.id.ll_group_sort_menu);
        view.findViewById(R.id.btn_group_sort).setOnClickListener(v ->
                menu.setVisibility(menu.getVisibility() == View.VISIBLE ? View.GONE : View.VISIBLE));

        bindSort(R.id.cb_group_sort_az, Sort.AZ);
        bindSort(R.id.cb_group_sort_za, Sort.ZA);
        bindSort(R.id.cb_group_sort_newest, Sort.NEWEST);
        bindSort(R.id.cb_group_sort_oldest, Sort.OLDEST);
        bindSort(R.id.cb_group_sort_most, Sort.MOST);
        bindSort(R.id.cb_group_sort_least, Sort.LEAST);

        render();
    }

    private void bindSort(int id, Sort value) {
        CheckBox box = root.findViewById(id);
        box.setChecked(value == sort);
        box.setOnClickListener(v -> {
            sort = value;
            int[] ids = {R.id.cb_group_sort_az, R.id.cb_group_sort_za, R.id.cb_group_sort_newest,
                    R.id.cb_group_sort_oldest, R.id.cb_group_sort_most, R.id.cb_group_sort_least};
            for (int other : ids) {
                ((CheckBox) root.findViewById(other)).setChecked(other == id);
            }
            root.findViewById(R.id.ll_group_sort_menu).setVisibility(View.GONE);
            render();
        });
    }

    private void render() {
        View mine = root.findViewById(R.id.inc_group_my_groups);
        View discover = root.findViewById(R.id.inc_group_discover);
        mine.setVisibility(joinedTab ? View.VISIBLE : View.GONE);
        discover.setVisibility(joinedTab ? View.GONE : View.VISIBLE);
        styleTabs();

        String query = ((EditText) root.findViewById(R.id.et_group_search)).getText().toString();
        List<Group> groups = GroupSampleData.filter(joinedTab, query, sort);

        View page = joinedTab ? mine : discover;
        LinearLayout list = page.findViewById(
                joinedTab ? R.id.ll_group_list : R.id.ll_group_discover_list);
        View empty = page.findViewById(
                joinedTab ? R.id.tv_group_empty_list : R.id.tv_group_discover_empty_list);

        // Bỏ các dòng mẫu của bản Figma trước khi đổ dữ liệu thật.
        list.removeAllViews();
        LayoutInflater inflater = LayoutInflater.from(root.getContext());
        int gap = (int) (5 * root.getResources().getDisplayMetrics().density);

        for (Group g : groups) {
            View item = inflater.inflate(R.layout.s05_group_set_item, list, false);
            ((TextView) item.findViewById(R.id.tv_group_set_title)).setText(g.name);
            String lock = g.hasPassword ? " · Có mật khẩu" : "";
            ((TextView) item.findViewById(R.id.tv_group_set_subtitle))
                    .setText(g.members() + "/" + g.max + " thành viên" + lock);

            LinearLayout.LayoutParams lp = (LinearLayout.LayoutParams) item.getLayoutParams();
            lp.bottomMargin = gap;
            item.setLayoutParams(lp);

            item.setOnClickListener(v -> open(g));
            list.addView(item);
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
        int[] ids = {R.id.btn_group_filter_my_rooms, R.id.btn_group_filter_explore};
        for (int i = 0; i < ids.length; i++) {
            boolean on = (i == 0) == joinedTab;
            TextView tab = root.findViewById(ids[i]);
            tab.setBackgroundResource(on
                    ? R.drawable.bg_rectangle_13radius_blue_light
                    : R.drawable.bg_rectangle_13radius_white);
            tab.setTextColor(ContextCompat.getColor(root.getContext(),
                    on ? R.color.study_blue : R.color.study_muted));
        }
    }
}

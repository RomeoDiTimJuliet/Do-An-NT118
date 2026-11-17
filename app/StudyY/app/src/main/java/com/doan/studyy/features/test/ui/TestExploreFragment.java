package com.doan.studyy.features.test.ui;

import android.os.Bundle;
import android.view.View;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.doan.studyy.core.base.BaseScreenFragment;
import com.doan.studyy.features.test.data.TestSampleData;

/** Màn "Khám phá đề": danh sách đề mẫu. */
public final class TestExploreFragment extends BaseScreenFragment {

    public TestExploreFragment() {
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        TestListBinder.bind(this, view, TestListBinder.EXPLORE, TestSampleData.explore());
    }
}

package com.doan.studyy.features.test.ui;

import android.os.Bundle;
import android.view.View;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.doan.studyy.core.base.BaseScreenFragment;
import com.doan.studyy.features.test.data.TestSampleData;

/** Màn "Bài của tôi": đề người dùng tự tạo (dữ liệu mẫu). */
public final class TestMyTestsFragment extends BaseScreenFragment {

    public TestMyTestsFragment() {
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        TestListBinder.bind(this, view, TestListBinder.MINE, TestSampleData.mine());
    }
}

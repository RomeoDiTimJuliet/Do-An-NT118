package com.doan.studyy.features.test.ui;

import android.os.Bundle;
import android.view.View;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.doan.studyy.core.base.BaseScreenFragment;
import com.doan.studyy.features.test.data.TestSampleData;

/** Màn "Đã làm": đề đã có điểm, kể cả đề vừa làm xong trong phiên này. */
public final class TestCompletedFragment extends BaseScreenFragment {

    public TestCompletedFragment() {
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        TestListBinder.bind(this, view, TestListBinder.COMPLETED, TestSampleData.completed());
    }
}

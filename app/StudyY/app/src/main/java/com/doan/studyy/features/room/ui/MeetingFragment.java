package com.doan.studyy.features.room.ui;

import android.os.Bundle;
import android.view.View;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.doan.studyy.core.base.BaseScreenFragment;
import com.doan.studyy.databinding.S12MeetingRoomFragmentBinding;

public final class MeetingFragment extends BaseScreenFragment {

    private S12MeetingRoomFragmentBinding binding;

    public MeetingFragment() {
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        binding = S12MeetingRoomFragmentBinding.bind(view);
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}

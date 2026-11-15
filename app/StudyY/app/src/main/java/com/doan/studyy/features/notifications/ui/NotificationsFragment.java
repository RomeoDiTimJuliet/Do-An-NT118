package com.doan.studyy.features.notifications.ui;

import android.os.Bundle;
import android.view.View;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.doan.studyy.core.base.BaseScreenFragment;
import com.doan.studyy.databinding.S13NotificationsCenterFragmentBinding;

public final class NotificationsFragment extends BaseScreenFragment {

    private S13NotificationsCenterFragmentBinding binding;

    public NotificationsFragment() {
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        binding = S13NotificationsCenterFragmentBinding.bind(view);
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}

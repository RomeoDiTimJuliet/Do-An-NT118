package com.doan.studyy.features.auth.ui;

import com.doan.studyy.R;
import android.os.Bundle;
import android.text.method.LinkMovementMethod;
import android.view.View;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.text.HtmlCompat;
import androidx.navigation.fragment.NavHostFragment;

import com.doan.studyy.databinding.S01AuthPrivacyFragmentBinding;

public final class PrivacyFragment extends AuthFragment {

    private S01AuthPrivacyFragmentBinding binding;

    public PrivacyFragment() {
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        binding = S01AuthPrivacyFragmentBinding.bind(view);

        String html = getString(R.string.tv_auth_privacy_html);
        binding.tvAuthPrivacyContent.setText(HtmlCompat.fromHtml(html, HtmlCompat.FROM_HTML_MODE_COMPACT));
        binding.tvAuthPrivacyContent.setMovementMethod(LinkMovementMethod.getInstance());

        binding.btnAuthPrivacyAgree.setOnClickListener(v ->
                NavHostFragment.findNavController(this).popBackStack()
        );
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}

package com.doan.studyy.features.auth.ui;

import com.doan.studyy.R;
import com.doan.studyy.core.base.BaseScreenFragment;

import android.os.Bundle;
import android.text.method.LinkMovementMethod;
import android.view.View;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.text.HtmlCompat;
import androidx.navigation.fragment.NavHostFragment;

public final class PrivacyFragment extends BaseScreenFragment {

    public PrivacyFragment() {
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        TextView tvContent = view.findViewById(R.id.tv_auth_privacy_content);
        if (tvContent != null) {
            String html = getString(R.string.tv_auth_privacy_html);
            tvContent.setText(HtmlCompat.fromHtml(html, HtmlCompat.FROM_HTML_MODE_COMPACT));
            tvContent.setMovementMethod(LinkMovementMethod.getInstance());
        }

        View btnUnderstand = view.findViewById(R.id.node_422_3563);
        if (btnUnderstand != null) {
            btnUnderstand.setOnClickListener(v ->
                    NavHostFragment.findNavController(this).popBackStack()
            );
        }
    }
}

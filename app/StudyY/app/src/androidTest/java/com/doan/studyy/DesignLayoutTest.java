package com.doan.studyy;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;
import android.content.Context;
import android.util.TypedValue;
import android.view.View;
import android.widget.EditText;
import android.widget.FrameLayout;
import androidx.test.ext.junit.runners.AndroidJUnit4;
import androidx.test.platform.app.InstrumentationRegistry;
import com.doan.studyy.ui.DesignLayout;
import org.junit.Test;
import org.junit.runner.RunWith;

@RunWith(AndroidJUnit4.class)
public class DesignLayoutTest {
    @Test
    public void nativeBoundsScaleWithoutCompoundingAndInputRemainsEditable() {
        InstrumentationRegistry.getInstrumentation().runOnMainSync(() -> {
            Context context = InstrumentationRegistry.getInstrumentation().getTargetContext();
            DesignLayout layout = new DesignLayout(context);
            layout.setDesignSize(393, 852);
            EditText input = new EditText(context);
            input.setTextSize(TypedValue.COMPLEX_UNIT_PX, 14);
            input.setText("StudyY");
            FrameLayout.LayoutParams parameters = new FrameLayout.LayoutParams(120, 48);
            parameters.leftMargin = 24;
            parameters.topMargin = 363;
            layout.addView(input, parameters);
            float density = context.getResources().getDisplayMetrics().density;
            int reference = Math.round(393 * density);
            measure(layout, reference * 2);
            assertEquals(240, input.getLayoutParams().width, 1);
            assertEquals(48, input.getLeft(), 1);
            assertEquals(726, input.getTop(), 1);
            assertEquals(28, input.getTextSize(), 0.1f);
            measure(layout, reference * 2);
            assertEquals(240, input.getLayoutParams().width, 1);
            measure(layout, reference);
            assertEquals(120, input.getLayoutParams().width, 1);
            assertEquals(14, input.getTextSize(), 0.1f);
            input.getText().append(" native");
            assertEquals("StudyY native", input.getText().toString());
            assertTrue(layout.getMeasuredHeight() > 0);
            assertEquals(1f, input.getScaleX(), 0f);
            assertEquals(1f, input.getScaleY(), 0f);
        });
    }

    private void measure(DesignLayout layout, int width) {
        layout.measure(View.MeasureSpec.makeMeasureSpec(width, View.MeasureSpec.EXACTLY),
                View.MeasureSpec.makeMeasureSpec(0, View.MeasureSpec.UNSPECIFIED));
        layout.layout(0, 0, width, layout.getMeasuredHeight());
    }
}

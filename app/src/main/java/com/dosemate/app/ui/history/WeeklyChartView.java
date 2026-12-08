package com.dosemate.app.ui.history;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.RectF;
import android.util.AttributeSet;
import android.view.View;

import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;

import com.dosemate.app.R;

/** Simple 7-bar chart of daily adherence (0..1, or -1 for "no doses that day"). */
public class WeeklyChartView extends View {

    private final Paint barPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint trackPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint labelPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint todayPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final RectF rect = new RectF();

    private float[] values = {-1, -1, -1, -1, -1, -1, -1};
    private String[] labels = {"", "", "", "", "", "", ""};

    public WeeklyChartView(Context context, @Nullable AttributeSet attrs) {
        super(context, attrs);
        float density = getResources().getDisplayMetrics().density;
        barPaint.setColor(ContextCompat.getColor(context, R.color.brand));
        trackPaint.setColor(ContextCompat.getColor(context, R.color.chart_track));
        labelPaint.setColor(ContextCompat.getColor(context, R.color.text_secondary));
        labelPaint.setTextSize(12 * getResources().getDisplayMetrics().scaledDensity);
        labelPaint.setTextAlign(Paint.Align.CENTER);
        todayPaint.set(labelPaint);
        todayPaint.setColor(ContextCompat.getColor(context, R.color.brand));
        todayPaint.setFakeBoldText(true);
        setMinimumHeight((int) (140 * density));
    }

    public void setData(float[] values, String[] labels) {
        this.values = values;
        this.labels = labels;
        StringBuilder cd = new StringBuilder();
        for (int i = 0; i < values.length; i++) {
            cd.append(labels[i]).append(' ')
                    .append(values[i] < 0 ? "-" : Math.round(values[i] * 100) + "%").append(". ");
        }
        setContentDescription(cd.toString());
        invalidate();
    }

    @Override
    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        int n = values.length;
        float w = getWidth() - getPaddingLeft() - getPaddingRight();
        float labelSpace = labelPaint.getTextSize() * 2f;
        float h = getHeight() - getPaddingTop() - getPaddingBottom() - labelSpace;
        float slot = w / n;
        float barW = Math.min(slot * 0.42f, 28 * getResources().getDisplayMetrics().density);
        float radius = barW / 2f;

        for (int i = 0; i < n; i++) {
            float cx = getPaddingLeft() + slot * i + slot / 2f;
            float left = cx - barW / 2f, right = cx + barW / 2f;
            float top = getPaddingTop(), bottom = getPaddingTop() + h;

            rect.set(left, top, right, bottom);
            canvas.drawRoundRect(rect, radius, radius, trackPaint);

            if (values[i] > 0) {
                float barTop = bottom - Math.max(barW, h * Math.min(1f, values[i]));
                rect.set(left, barTop, right, bottom);
                canvas.drawRoundRect(rect, radius, radius, barPaint);
            }
            canvas.drawText(labels[i], cx, bottom + labelSpace * 0.75f,
                    i == n - 1 ? todayPaint : labelPaint);
        }
    }
}

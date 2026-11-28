package com.example.subwatch.ui;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.RectF;
import android.util.AttributeSet;
import android.util.TypedValue;
import android.view.View;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Custom Canvas donut / pie chart view (F15).
 * Built with standard Android Canvas and Paint, without any third-party chart library.
 */
public class PieChartView extends View {

    public static class Slice {
        private final float sweepAngle;
        private final int color;

        public Slice(float sweepAngle, int color) {
            this.sweepAngle = sweepAngle;
            this.color = color;
        }

        public float getSweepAngle() {
            return sweepAngle;
        }

        public int getColor() {
            return color;
        }
    }

    private final Paint arcPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final RectF ovalBounds = new RectF();
    private List<Slice> slices = Collections.emptyList();
    private int emptyRingColor = 0xFFECE8DE;

    public PieChartView(Context context) {
        this(context, null);
    }

    public PieChartView(Context context, @Nullable AttributeSet attrs) {
        this(context, attrs, 0);
    }

    public PieChartView(Context context, @Nullable AttributeSet attrs, int defStyleAttr) {
        super(context, attrs, defStyleAttr);
        init();
    }

    private void init() {
        arcPaint.setStyle(Paint.Style.STROKE);
        arcPaint.setStrokeCap(Paint.Cap.BUTT);

        TypedValue typedValue = new TypedValue();
        if (getContext().getTheme().resolveAttribute(com.google.android.material.R.attr.colorOutlineVariant, typedValue, true)) {
            emptyRingColor = typedValue.data;
        } else {
            emptyRingColor = 0xFFECE8DE;
        }
    }

    public void setEmptyRingColor(int color) {
        this.emptyRingColor = color;
        invalidate();
    }

    public void setSlices(@NonNull List<Slice> slices) {
        this.slices = new ArrayList<>(slices);
        invalidate();
    }

    @Override
    protected void onMeasure(int widthMeasureSpec, int heightMeasureSpec) {
        int defaultSize = (int) (112 * getResources().getDisplayMetrics().density);
        int width = resolveSize(defaultSize, widthMeasureSpec);
        int height = resolveSize(defaultSize, heightMeasureSpec);
        int size = Math.min(width, height);
        setMeasuredDimension(size, size);
    }

    @Override
    protected void onDraw(@NonNull Canvas canvas) {
        super.onDraw(canvas);

        int width = getWidth();
        int height = getHeight();
        if (width <= 0 || height <= 0) return;

        float strokeWidth = 16f * getResources().getDisplayMetrics().density;
        arcPaint.setStrokeWidth(strokeWidth);

        float halfStroke = strokeWidth / 2f;
        ovalBounds.set(
                getPaddingLeft() + halfStroke,
                getPaddingTop() + halfStroke,
                width - getPaddingRight() - halfStroke,
                height - getPaddingBottom() - halfStroke
        );

        if (slices.isEmpty()) {
            arcPaint.setColor(emptyRingColor);
            canvas.drawOval(ovalBounds, arcPaint);
            return;
        }

        float startAngle = -90f;
        for (Slice slice : slices) {
            arcPaint.setColor(slice.getColor());
            canvas.drawArc(ovalBounds, startAngle, slice.getSweepAngle(), false, arcPaint);
            startAngle += slice.getSweepAngle();
        }
    }
}

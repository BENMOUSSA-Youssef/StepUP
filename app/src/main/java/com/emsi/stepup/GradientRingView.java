/*
 * Projet : Step Up
 * Fichier : GradientRingView.java
 * Description : Anneau de progression circulaire dégradé multicolore fidèle à la maquette StepUp
 */
package com.emsi.stepup;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Matrix;
import android.graphics.Paint;
import android.graphics.RectF;
import android.graphics.SweepGradient;
import android.util.AttributeSet;
import android.view.View;

public class GradientRingView extends View {

    private int progress = 0; // 0..100
    private final Paint trackPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint arcPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final RectF arcRect = new RectF();
    private SweepGradient sweepGradient;

    private static final int[] GRADIENT_COLORS = {
            Color.parseColor("#FF6B00"), // Orange
            Color.parseColor("#22C55E"), // Vert
            Color.parseColor("#22D3EE"), // Cyan
            Color.parseColor("#8B5CF6"), // Violet
            Color.parseColor("#FF6B00")  // Boucle orange
    };

    public GradientRingView(Context context) {
        super(context);
        init();
    }

    public GradientRingView(Context context, AttributeSet attrs) {
        super(context, attrs);
        init();
    }

    public GradientRingView(Context context, AttributeSet attrs, int defStyleAttr) {
        super(context, attrs, defStyleAttr);
        init();
    }

    private void init() {
        float stroke = dp(14);
        trackPaint.setStyle(Paint.Style.STROKE);
        trackPaint.setStrokeWidth(stroke);
        trackPaint.setColor(getResources().getColor(R.color.progress_track, null));
        trackPaint.setStrokeCap(Paint.Cap.ROUND);

        arcPaint.setStyle(Paint.Style.STROKE);
        arcPaint.setStrokeWidth(stroke);
        arcPaint.setStrokeCap(Paint.Cap.ROUND);
    }

    private float dp(float v) {
        return v * getResources().getDisplayMetrics().density;
    }

    public void setProgress(int percent) {
        this.progress = Math.max(0, Math.min(100, percent));
        invalidate();
    }

    @Override
    protected void onSizeChanged(int w, int h, int oldw, int oldh) {
        super.onSizeChanged(w, h, oldw, oldh);
        float pad = dp(10);
        arcRect.set(pad, pad, w - pad, h - pad);
        sweepGradient = new SweepGradient(w / 2f, h / 2f, GRADIENT_COLORS, null);
        Matrix m = new Matrix();
        m.setRotate(-90f, w / 2f, h / 2f);
        sweepGradient.setLocalMatrix(m);
        arcPaint.setShader(sweepGradient);
    }

    @Override
    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        canvas.drawOval(arcRect, trackPaint);
        if (progress > 0) {
            float sweepAngle = 360f * progress / 100f;
            canvas.drawArc(arcRect, -90f, sweepAngle, false, arcPaint);
        }
    }
}

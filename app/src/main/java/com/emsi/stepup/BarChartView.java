/*
 * Projet : Step Up
 * Fichier : BarChartView.java
 * Description : Vue personnalisée dessinant un histogramme (sans bibliothèque externe)
 * Responsable(s) :
 * - DARAANE Yahya
 */
package com.emsi.stepup;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.DashPathEffect;
import android.graphics.Paint;
import android.graphics.RectF;
import android.util.AttributeSet;
import android.view.View;

public class BarChartView extends View {

    private float[] values = new float[0];
    private String[] labels = new String[0];
    private float goal = 0f;

    private final Paint barPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint goalPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint textPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint axisPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final RectF rect = new RectF();

    public BarChartView(Context context) {
        super(context);
        init();
    }

    public BarChartView(Context context, AttributeSet attrs) {
        super(context, attrs);
        init();
    }

    public BarChartView(Context context, AttributeSet attrs, int defStyleAttr) {
        super(context, attrs, defStyleAttr);
        init();
    }

    private void init() {
        barPaint.setColor(getResources().getColor(R.color.primary, null));

        goalPaint.setColor(getResources().getColor(R.color.accent, null));
        goalPaint.setStyle(Paint.Style.STROKE);
        goalPaint.setStrokeWidth(dp(2));
        goalPaint.setPathEffect(new DashPathEffect(new float[]{dp(6), dp(4)}, 0));

        textPaint.setColor(getResources().getColor(R.color.text_secondary, null));
        textPaint.setTextSize(dp(11));
        textPaint.setTextAlign(Paint.Align.CENTER);

        axisPaint.setColor(getResources().getColor(R.color.divider, null));
        axisPaint.setStrokeWidth(dp(1));
    }

    private float dp(float value) {
        return value * getResources().getDisplayMetrics().density;
    }

    /** Met à jour les données et redessine. goal = 0 pour ne pas afficher la ligne d'objectif. */
    public void setData(float[] values, String[] labels, float goal) {
        this.values = values;
        this.labels = labels;
        this.goal = goal;
        invalidate();
    }

    @Override
    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        int n = values.length;
        if (n == 0) {
            return;
        }

        float w = getWidth();
        float h = getHeight();
        float padL = dp(4);
        float padR = dp(4);
        float padT = dp(12);
        float padB = dp(26);
        float chartH = h - padT - padB;
        float chartW = w - padL - padR;

        float max = 1f;
        for (float v : values) {
            max = Math.max(max, v);
        }
        max = Math.max(max, goal) * 1.1f;

        float slot = chartW / n;
        float barW = slot * 0.65f;
        float baseY = h - padB;
        int labelStep = n > 12 ? 5 : 1;

        canvas.drawLine(padL, baseY, w - padR, baseY, axisPaint);

        for (int i = 0; i < n; i++) {
            float left = padL + i * slot + (slot - barW) / 2f;
            float barH = values[i] / max * chartH;
            rect.set(left, baseY - barH, left + barW, baseY);
            canvas.drawRoundRect(rect, dp(3), dp(3), barPaint);

            if (i % labelStep == 0 && i < labels.length) {
                canvas.drawText(labels[i], left + barW / 2f, baseY + dp(16), textPaint);
            }
        }

        if (goal > 0) {
            float y = baseY - goal / max * chartH;
            canvas.drawLine(padL, y, w - padR, y, goalPaint);
        }
    }
}

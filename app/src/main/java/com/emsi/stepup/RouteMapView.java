/*
 * Projet : Step Up
 * Fichier : RouteMapView.java
 * Description : Vue personnalisée affichant le tracé GPS d'une séance (type Strava, sans clé API externe)
 */
package com.emsi.stepup;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.DashPathEffect;
import android.graphics.Paint;
import android.graphics.Path;
import android.util.AttributeSet;
import android.view.View;

import java.util.ArrayList;
import java.util.List;

public class RouteMapView extends View {

    private final List<double[]> points = new ArrayList<>();
    private final Paint gridPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint routePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint startPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint currentPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint textPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Path routePath = new Path();

    private String emptyMessage = "";

    public RouteMapView(Context context) {
        super(context);
        init();
    }

    public RouteMapView(Context context, AttributeSet attrs) {
        super(context, attrs);
        init();
    }

    public RouteMapView(Context context, AttributeSet attrs, int defStyleAttr) {
        super(context, attrs, defStyleAttr);
        init();
    }

    private void init() {
        gridPaint.setColor(getResources().getColor(R.color.divider, null));
        gridPaint.setStrokeWidth(dp(1));
        gridPaint.setPathEffect(new DashPathEffect(new float[]{dp(4), dp(4)}, 0));

        routePaint.setColor(getResources().getColor(R.color.primary, null));
        routePaint.setStyle(Paint.Style.STROKE);
        routePaint.setStrokeWidth(dp(4));
        routePaint.setStrokeCap(Paint.Cap.ROUND);
        routePaint.setStrokeJoin(Paint.Join.ROUND);

        startPaint.setColor(getResources().getColor(R.color.primary_dark, null));
        startPaint.setStyle(Paint.Style.FILL);

        currentPaint.setColor(getResources().getColor(R.color.accent, null));
        currentPaint.setStyle(Paint.Style.FILL);

        textPaint.setColor(getResources().getColor(R.color.text_secondary, null));
        textPaint.setTextSize(dp(13));
        textPaint.setTextAlign(Paint.Align.CENTER);

        emptyMessage = getContext().getString(R.string.route_waiting_gps);
    }

    private float dp(float value) {
        return value * getResources().getDisplayMetrics().density;
    }

    public void setRoutePoints(List<double[]> newPoints) {
        points.clear();
        if (newPoints != null) {
            for (double[] p : newPoints) {
                if (p != null && p.length >= 2) {
                    points.add(new double[]{p[0], p[1]});
                }
            }
        }
        invalidate();
    }

    public void setEmptyMessage(String message) {
        this.emptyMessage = message != null ? message : "";
        invalidate();
    }

    @Override
    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        float w = getWidth();
        float h = getHeight();
        float pad = dp(20);

        // Grille légère en arrière-plan
        for (int i = 1; i <= 3; i++) {
            float y = h * i / 4f;
            float x = w * i / 4f;
            canvas.drawLine(0, y, w, y, gridPaint);
            canvas.drawLine(x, 0, x, h, gridPaint);
        }

        if (points.isEmpty()) {
            canvas.drawText(emptyMessage, w / 2f, h / 2f + dp(4), textPaint);
            return;
        }

        if (points.size() == 1) {
            canvas.drawCircle(w / 2f, h / 2f, dp(7), currentPaint);
            return;
        }

        double minLat = Double.MAX_VALUE;
        double maxLat = -Double.MAX_VALUE;
        double minLon = Double.MAX_VALUE;
        double maxLon = -Double.MAX_VALUE;

        for (double[] p : points) {
            minLat = Math.min(minLat, p[0]);
            maxLat = Math.max(maxLat, p[0]);
            minLon = Math.min(minLon, p[1]);
            maxLon = Math.max(maxLon, p[1]);
        }

        // Correction cos(lat) pour respecter les proportions géographiques
        double midLatRad = Math.toRadians((minLat + maxLat) / 2.0);
        double cosLat = Math.max(0.2, Math.cos(midLatRad));
        double spanLon = Math.max(1e-5, (maxLon - minLon) * cosLat);
        double spanLat = Math.max(1e-5, maxLat - minLat);

        float drawW = Math.max(1f, w - 2 * pad);
        float drawH = Math.max(1f, h - 2 * pad);
        double scale = Math.min(drawW / spanLon, drawH / spanLat);

        float offsetX = (float) ((w - spanLon * scale) / 2.0);
        float offsetY = (float) ((h - spanLat * scale) / 2.0);

        routePath.reset();
        float startX = 0f;
        float startY = 0f;
        float lastX = 0f;
        float lastY = 0f;

        for (int i = 0; i < points.size(); i++) {
            double[] p = points.get(i);
            float x = offsetX + (float) (((p[1] - minLon) * cosLat) * scale);
            float y = h - offsetY - (float) ((p[0] - minLat) * scale);
            if (i == 0) {
                routePath.moveTo(x, y);
                startX = x;
                startY = y;
            } else {
                routePath.lineTo(x, y);
            }
            lastX = x;
            lastY = y;
        }

        canvas.drawPath(routePath, routePaint);
        canvas.drawCircle(startX, startY, dp(6), startPaint);
        canvas.drawCircle(lastX, lastY, dp(6), currentPaint);
    }
}

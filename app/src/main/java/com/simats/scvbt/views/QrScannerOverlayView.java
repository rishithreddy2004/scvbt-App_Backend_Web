package com.simats.scvbt.views;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.RectF;
import android.util.AttributeSet;
import android.view.View;

import androidx.annotation.Nullable;

import com.simats.scvbt.R;

public class QrScannerOverlayView extends View {
    private final Paint outsidePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint framePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final RectF frame = new RectF();
    private final float cornerRadius;

    public QrScannerOverlayView(Context context, @Nullable AttributeSet attrs) {
        super(context, attrs);
        outsidePaint.setColor(Color.argb(168, 0, 0, 0));
        outsidePaint.setStyle(Paint.Style.FILL);
        framePaint.setColor(context.getColor(R.color.scvbt_primary));
        framePaint.setStyle(Paint.Style.STROKE);
        framePaint.setStrokeWidth(dp(2));
        cornerRadius = dp(8);
        setLayerType(LAYER_TYPE_SOFTWARE, null);
    }

    public RectF frameRect() {
        calculateFrame();
        return new RectF(frame);
    }

    @Override protected void onSizeChanged(int w, int h, int oldw, int oldh) {
        calculateFrame();
    }

    @Override protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        calculateFrame();
        canvas.drawRect(0, 0, getWidth(), frame.top, outsidePaint);
        canvas.drawRect(0, frame.bottom, getWidth(), getHeight(), outsidePaint);
        canvas.drawRect(0, frame.top, frame.left, frame.bottom, outsidePaint);
        canvas.drawRect(frame.right, frame.top, getWidth(), frame.bottom, outsidePaint);
        canvas.drawRoundRect(frame, cornerRadius, cornerRadius, framePaint);
    }

    private void calculateFrame() {
        int w = getWidth(), h = getHeight();
        if (w == 0 || h == 0) return;
        float side = Math.min(w * 0.78f, h * 0.46f);
        float left = (w - side) / 2f;
        float top = (h - side) / 2f;
        frame.set(left, top, left + side, top + side);
    }

    private float dp(float value) {
        return value * getResources().getDisplayMetrics().density;
    }
}

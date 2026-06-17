package com.eventcalendar.wallpaper.views;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.RadialGradient;
import android.graphics.RectF;
import android.graphics.Shader;
import android.graphics.SweepGradient;
import android.util.AttributeSet;
import android.view.MotionEvent;
import android.view.View;

/**
 * Self-contained HSV color picker. A circular wheel encodes hue (angle) and
 * saturation (radius); a horizontal bar below selects value (brightness).
 *
 * No external library required - everything is drawn with shaders allocated
 * once. Reports the live color through {@link OnColorChangedListener}.
 */
public final class ColorPickerView extends View {

    public interface OnColorChangedListener {
        void onColorChanged(int color);
    }

    private final Paint wheelPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint satPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint valuePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint selectorPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final RectF valueRect = new RectF();

    private final float[] hsv = {0f, 1f, 1f};

    private float cx;
    private float cy;
    private float wheelRadius;
    private float valueTop;
    private float valueBottom;

    private OnColorChangedListener listener;

    public ColorPickerView(Context context) {
        super(context);
        init();
    }

    public ColorPickerView(Context context, AttributeSet attrs) {
        super(context, attrs);
        init();
    }

    private void init() {
        selectorPaint.setStyle(Paint.Style.STROKE);
        selectorPaint.setColor(Color.WHITE);
        selectorPaint.setStrokeWidth(dp(2));
    }

    public void setOnColorChangedListener(OnColorChangedListener l) {
        this.listener = l;
    }

    public void setColor(int color) {
        Color.colorToHSV(color, hsv);
        rebuildValueShader();
        invalidate();
        notifyChanged();
    }

    public int getColor() {
        return Color.HSVToColor(hsv);
    }

    @Override
    protected void onSizeChanged(int w, int h, int oldw, int oldh) {
        super.onSizeChanged(w, h, oldw, oldh);
        float barHeight = dp(36);
        float gap = dp(20);
        float wheelDiameter = Math.min(w, h - barHeight - gap);
        wheelRadius = wheelDiameter * 0.5f;
        cx = w * 0.5f;
        cy = wheelRadius;

        SweepGradient sweep = new SweepGradient(cx, cy, new int[]{
                Color.RED, Color.YELLOW, Color.GREEN, Color.CYAN,
                Color.BLUE, Color.MAGENTA, Color.RED}, null);
        wheelPaint.setShader(sweep);

        RadialGradient sat = new RadialGradient(cx, cy, wheelRadius,
                Color.WHITE, 0x00FFFFFF, Shader.TileMode.CLAMP);
        satPaint.setShader(sat);

        valueTop = cy + wheelRadius + gap;
        valueBottom = valueTop + barHeight;
        valueRect.set(dp(8), valueTop, w - dp(8), valueBottom);
        rebuildValueShader();
    }

    private void rebuildValueShader() {
        if (valueRect.width() <= 0) {
            return;
        }
        float[] pure = {hsv[0], hsv[1], 1f};
        int bright = Color.HSVToColor(pure);
        LinearGradient grad = new LinearGradient(
                valueRect.left, 0, valueRect.right, 0,
                Color.BLACK, bright, Shader.TileMode.CLAMP);
        valuePaint.setShader(grad);
    }

    @Override
    protected void onDraw(Canvas canvas) {
        canvas.drawCircle(cx, cy, wheelRadius, wheelPaint);
        canvas.drawCircle(cx, cy, wheelRadius, satPaint);

        // Selector on the wheel.
        float angle = (float) Math.toRadians(hsv[0]);
        float r = hsv[1] * wheelRadius;
        float sx = cx + (float) Math.cos(angle) * r;
        float sy = cy + (float) Math.sin(angle) * r;
        canvas.drawCircle(sx, sy, dp(7), selectorPaint);

        // Value bar.
        canvas.drawRoundRect(valueRect, dp(6), dp(6), valuePaint);
        float vx = valueRect.left + hsv[2] * valueRect.width();
        canvas.drawRoundRect(vx - dp(3), valueRect.top - dp(3),
                vx + dp(3), valueRect.bottom + dp(3), dp(4), dp(4), selectorPaint);
    }

    @Override
    public boolean onTouchEvent(MotionEvent event) {
        float x = event.getX();
        float y = event.getY();
        int action = event.getActionMasked();
        if (action == MotionEvent.ACTION_DOWN || action == MotionEvent.ACTION_MOVE) {
            if (y <= cy + wheelRadius + dp(10)) {
                handleWheel(x, y);
            } else {
                handleValue(x);
            }
            return true;
        }
        return super.onTouchEvent(event);
    }

    private void handleWheel(float x, float y) {
        float dx = x - cx;
        float dy = y - cy;
        float dist = (float) Math.sqrt(dx * dx + dy * dy);
        float sat = Math.min(1f, dist / wheelRadius);
        float hue = (float) Math.toDegrees(Math.atan2(dy, dx));
        if (hue < 0) {
            hue += 360f;
        }
        hsv[0] = hue;
        hsv[1] = sat;
        rebuildValueShader();
        invalidate();
        notifyChanged();
    }

    private void handleValue(float x) {
        float clamped = Math.max(valueRect.left, Math.min(valueRect.right, x));
        hsv[2] = (clamped - valueRect.left) / valueRect.width();
        invalidate();
        notifyChanged();
    }

    private void notifyChanged() {
        if (listener != null) {
            listener.onColorChanged(getColor());
        }
    }

    private float dp(float v) {
        return v * getResources().getDisplayMetrics().density;
    }
}

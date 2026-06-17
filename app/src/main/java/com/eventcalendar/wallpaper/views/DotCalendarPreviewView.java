package com.eventcalendar.wallpaper.views;

import android.content.Context;
import android.graphics.Canvas;
import android.os.Handler;
import android.os.Looper;
import android.util.AttributeSet;
import android.view.GestureDetector;
import android.view.MotionEvent;
import android.view.ScaleGestureDetector;
import android.view.View;

import com.eventcalendar.wallpaper.logic.ProgressCalculator;
import com.eventcalendar.wallpaper.logic.ProgressResult;
import com.eventcalendar.wallpaper.model.EventConfig;
import com.eventcalendar.wallpaper.renderer.DotCalendarRenderer;
import com.eventcalendar.wallpaper.renderer.RenderConfig;
import com.eventcalendar.wallpaper.storage.PreferencesManager;

/**
 * Lightweight custom View that draws the calendar via {@link DotCalendarRenderer}.
 *
 * It owns no animation loop: it draws once per {@code invalidate()}. Progress is
 * computed only in {@link #refresh()} (date / settings change), never in
 * {@link #onDraw}. Optional pinch-zoom and pan are enabled with
 * {@link #setInteractive(boolean)} for the full-screen preview screen.
 */
public final class DotCalendarPreviewView extends View {

    private static final float MIN_SCALE = 1f;
    private static final float MAX_SCALE = 6f;

    private final DotCalendarRenderer renderer = new DotCalendarRenderer();
    private final RenderConfig renderConfig = new RenderConfig();

    private PreferencesManager prefs;
    private ProgressResult progressResult;

    private boolean interactive = false;
    private boolean userInteracted = false;
    private ScaleGestureDetector scaleDetector;
    private GestureDetector panDetector;

    private boolean positionEditing = false;
    private GestureDetector positionDetector;
    private OnOffsetChangeListener offsetListener;

    // Drives the live timer animation in-app (the wallpaper stays static).
    private final Handler tickHandler = new Handler(Looper.getMainLooper());
    private boolean ticking = false;
    private final Runnable ticker = new Runnable() {
        @Override
        public void run() {
            if (!ticking) {
                return;
            }
            invalidate();
            tickHandler.postDelayed(this, tickIntervalMs());
        }
    };

    /** Reports drag deltas while in position-editing mode. */
    public interface OnOffsetChangeListener {
        void onOffsetDelta(float dx, float dy);
    }

    public DotCalendarPreviewView(Context context) {
        super(context);
        init(context);
    }

    public DotCalendarPreviewView(Context context, AttributeSet attrs) {
        super(context, attrs);
        init(context);
    }

    public DotCalendarPreviewView(Context context, AttributeSet attrs, int defStyleAttr) {
        super(context, attrs, defStyleAttr);
        init(context);
    }

    private void init(Context context) {
        prefs = PreferencesManager.getInstance(context);
        refresh();
    }

    /**
     * Reloads configuration and recomputes progress, then requests a redraw.
     * Call this whenever the date, event or customisation may have changed
     * (e.g. onResume, after returning from CustomizeActivity).
     */
    public void refresh() {
        prefs.applyTo(renderConfig);

        EventConfig event = prefs.getEventConfig();
        long dob = prefs.getDob();
        long now = System.currentTimeMillis();
        progressResult = ProgressCalculator.calculate(event, dob, now);

        updateTicking();
        invalidate();
    }

    /** Starts/stops the live timer animation based on the current config. */
    private void updateTicking() {
        boolean shouldTick = renderConfig.showTimer && isAttachedToWindow();
        if (shouldTick && !ticking) {
            ticking = true;
            tickHandler.postDelayed(ticker, tickIntervalMs());
        } else if (!shouldTick && ticking) {
            ticking = false;
            tickHandler.removeCallbacks(ticker);
        }
    }

    private long tickIntervalMs() {
        switch (renderConfig.timerLevel) {
            case 5:
            case 4:
                return 33L;    // centi/milli seconds - smooth tick
            case 3:
                return 250L;   // seconds
            default:
                return 1000L;  // minutes / date
        }
    }

    @Override
    protected void onAttachedToWindow() {
        super.onAttachedToWindow();
        updateTicking();
    }

    @Override
    protected void onDetachedFromWindow() {
        super.onDetachedFromWindow();
        ticking = false;
        tickHandler.removeCallbacks(ticker);
    }

    public RenderConfig getRenderConfig() {
        return renderConfig;
    }

    public void setInteractive(boolean interactive) {
        this.interactive = interactive;
        if (interactive && scaleDetector == null) {
            scaleDetector = new ScaleGestureDetector(getContext(), new ScaleListener());
            panDetector = new GestureDetector(getContext(), new PanListener());
        }
    }

    /**
     * Enables hold-and-drag positioning. Drag deltas are reported through
     * {@link OnOffsetChangeListener}; the caller persists them as the grid
     * offset. Independent of {@link #setInteractive(boolean)} pinch/pan.
     */
    public void setPositionEditing(boolean enabled) {
        this.positionEditing = enabled;
        if (enabled && positionDetector == null) {
            positionDetector = new GestureDetector(getContext(),
                    new GestureDetector.SimpleOnGestureListener() {
                        @Override
                        public boolean onDown(MotionEvent e) {
                            return true;
                        }

                        @Override
                        public boolean onScroll(MotionEvent e1, MotionEvent e2,
                                                float distanceX, float distanceY) {
                            if (offsetListener != null) {
                                offsetListener.onOffsetDelta(-distanceX, -distanceY);
                            }
                            return true;
                        }
                    });
        }
    }

    public void setOnOffsetChangeListener(OnOffsetChangeListener l) {
        this.offsetListener = l;
    }

    /** Resets zoom / pan back to the default framing. */
    public void resetTransform() {
        renderConfig.resetTransform();
        invalidate();
    }

    @Override
    protected void onDraw(Canvas canvas) {
        // For non-interactive surfaces, anchor the persisted zoom around the
        // center. Interactive surfaces center only until the user takes over.
        if (!interactive || !userInteracted) {
            renderConfig.applyCenteredZoom(getWidth(), getHeight());
        }
        // No allocations here - the renderer reuses all of its objects.
        renderer.render(canvas, getWidth(), getHeight(), renderConfig, progressResult);
    }

    @Override
    public boolean onTouchEvent(MotionEvent event) {
        if (positionEditing) {
            return positionDetector.onTouchEvent(event) || super.onTouchEvent(event);
        }
        if (!interactive) {
            return super.onTouchEvent(event);
        }
        userInteracted = true;
        boolean handled = scaleDetector.onTouchEvent(event);
        handled = panDetector.onTouchEvent(event) || handled;
        return handled || super.onTouchEvent(event);
    }

    @Override
    public boolean performClick() {
        super.performClick();
        return true;
    }

    private final class ScaleListener extends ScaleGestureDetector.SimpleOnScaleGestureListener {
        @Override
        public boolean onScale(ScaleGestureDetector detector) {
            float prevScale = renderConfig.scale;
            float newScale = clamp(prevScale * detector.getScaleFactor(), MIN_SCALE, MAX_SCALE);

            // Zoom toward the gesture focal point.
            float fx = detector.getFocusX();
            float fy = detector.getFocusY();
            float ratio = newScale / prevScale;
            renderConfig.translateX = fx - (fx - renderConfig.translateX) * ratio;
            renderConfig.translateY = fy - (fy - renderConfig.translateY) * ratio;
            renderConfig.scale = newScale;

            clampTranslation();
            invalidate();
            return true;
        }
    }

    private final class PanListener extends GestureDetector.SimpleOnGestureListener {
        @Override
        public boolean onScroll(MotionEvent e1, MotionEvent e2,
                                float distanceX, float distanceY) {
            renderConfig.translateX -= distanceX;
            renderConfig.translateY -= distanceY;
            clampTranslation();
            invalidate();
            return true;
        }

        @Override
        public boolean onDoubleTap(MotionEvent e) {
            resetTransform();
            return true;
        }
    }

    private void clampTranslation() {
        // Keep at least the surface visible; prevent panning the content fully
        // off screen. With scale s, content size is width*s by height*s.
        float scaledW = getWidth() * renderConfig.scale;
        float scaledH = getHeight() * renderConfig.scale;
        float minX = getWidth() - scaledW;
        float minY = getHeight() - scaledH;
        renderConfig.translateX = clamp(renderConfig.translateX, Math.min(0f, minX), 0f);
        renderConfig.translateY = clamp(renderConfig.translateY, Math.min(0f, minY), 0f);
    }

    private static float clamp(float v, float min, float max) {
        if (v < min) return min;
        if (v > max) return max;
        return v;
    }
}

package com.eventcalendar.wallpaper.wallpaper;

import android.content.SharedPreferences;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Color;
import android.service.wallpaper.WallpaperService;
import android.view.SurfaceHolder;

import com.eventcalendar.wallpaper.logic.ProgressCalculator;
import com.eventcalendar.wallpaper.logic.ProgressResult;
import com.eventcalendar.wallpaper.model.EventConfig;
import com.eventcalendar.wallpaper.renderer.DotCalendarRenderer;
import com.eventcalendar.wallpaper.renderer.RenderConfig;
import com.eventcalendar.wallpaper.storage.EventStore;
import com.eventcalendar.wallpaper.storage.PreferencesManager;

import java.time.LocalDate;

/**
 * Battery-friendly live wallpaper. There is deliberately NO animation loop: the
 * wallpaper is a static image that is regenerated only when something
 * meaningful changes.
 *
 * It redraws when:
 *   - the surface is created / resized
 *   - the wallpaper becomes visible and the calendar day has rolled over
 *   - the user changes a setting (via SharedPreferences listener)
 *
 * Rendering uses a cached {@link Bitmap}: the (relatively) expensive dot loop
 * runs once into an offscreen bitmap, and {@link CalendarEngine#drawFrame()}
 * just blits that bitmap to the surface.
 */
public final class EventWallpaperService extends WallpaperService {

    @Override
    public Engine onCreateEngine() {
        return new CalendarEngine();
    }

    private final class CalendarEngine extends Engine
            implements SharedPreferences.OnSharedPreferenceChangeListener {

        private final DotCalendarRenderer renderer = new DotCalendarRenderer();
        private final RenderConfig config = new RenderConfig();

        private PreferencesManager prefs;
        private EventStore eventStore;
        private ProgressResult result;
        private Bitmap cache;

        private int width;
        private int height;
        private long renderedEpochDay = Long.MIN_VALUE;

        @Override
        public void onCreate(SurfaceHolder surfaceHolder) {
            super.onCreate(surfaceHolder);
            prefs = PreferencesManager.getInstance(EventWallpaperService.this);
            eventStore = EventStore.getInstance(EventWallpaperService.this);
            prefs.registerListener(this);
            // Static wallpaper: we never need touch events or offset notifications.
            setTouchEventsEnabled(false);
        }

        @Override
        public void onSurfaceChanged(SurfaceHolder holder, int format, int w, int h) {
            super.onSurfaceChanged(holder, format, w, h);
            this.width = w;
            this.height = h;
            rebuild();
            drawFrame();
        }

        @Override
        public void onVisibilityChanged(boolean visible) {
            super.onVisibilityChanged(visible);
            if (visible) {
                // Re-render if the day rolled over, or every time the wallpaper
                // becomes visible when the timer is on (so the clock snapshot is
                // fresh on each unlock - no battery-draining animation loop).
                if (dayChanged() || (prefs != null && prefs.isTimerEnabled())) {
                    rebuild();
                }
                drawFrame();
            }
        }

        @Override
        public void onSharedPreferenceChanged(SharedPreferences sp, String key) {
            // Any settings change: regenerate and redraw immediately.
            rebuild();
            drawFrame();
        }

        @Override
        public void onSurfaceDestroyed(SurfaceHolder holder) {
            super.onSurfaceDestroyed(holder);
            recycleCache();
        }

        @Override
        public void onDestroy() {
            super.onDestroy();
            if (prefs != null) {
                prefs.unregisterListener(this);
            }
            recycleCache();
        }

        private boolean dayChanged() {
            return LocalDate.now().toEpochDay() != renderedEpochDay;
        }

        /** Recomputes config + progress and renders into the cached bitmap. */
        private void rebuild() {
            if (width <= 0 || height <= 0) {
                return;
            }

            prefs.applyTo(config);
            config.width = width;
            config.height = height;
            // Persisted zoom/offset come from applyTo(); anchor zoom to center.
            config.applyCenteredZoom(width, height);

            EventConfig event = eventStore.getActive();
            result = ProgressCalculator.calculate(
                    event, prefs.getDob(), System.currentTimeMillis());
            renderedEpochDay = LocalDate.now().toEpochDay();

            if (cache == null || cache.getWidth() != width || cache.getHeight() != height) {
                recycleCache();
                cache = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888);
            }

            Canvas bitmapCanvas = new Canvas(cache);
            renderer.render(bitmapCanvas, width, height, config, result);
        }

        /** Blits the cached bitmap to the surface. No per-frame work. */
        private void drawFrame() {
            SurfaceHolder holder = getSurfaceHolder();
            Canvas canvas = null;
            try {
                canvas = holder.lockCanvas();
                if (canvas == null) {
                    return;
                }
                if (cache != null && !cache.isRecycled()) {
                    canvas.drawBitmap(cache, 0f, 0f, null);
                } else {
                    canvas.drawColor(Color.BLACK);
                }
            } finally {
                if (canvas != null) {
                    holder.unlockCanvasAndPost(canvas);
                }
            }
        }

        private void recycleCache() {
            if (cache != null) {
                cache.recycle();
                cache = null;
            }
        }
    }
}

package com.eventcalendar.wallpaper.renderer;

import com.eventcalendar.wallpaper.model.ShapeType;

/**
 * Everything {@link DotCalendarRenderer} needs to draw one frame, except the
 * progress numbers (those come from {@code ProgressResult}) and the target
 * {@code Canvas}.
 *
 * This is a mutable holder so callers can tweak {@link #scale}/{@link #translateX}
 * during a pinch-zoom gesture without reallocating. It carries no Android View
 * or Context references, keeping the renderer fully decoupled from UI.
 */
public final class RenderConfig {

    public static final String LAYOUT_CENTER = "center";
    public static final String LAYOUT_FULLSCREEN = "fullscreen";
    public static final String LAYOUT_BOTTOM_TEXT = "bottom_text";

    public int width;
    public int height;

    public ShapeType shapeType = ShapeType.DOT;
    public float dotSize = 14f;
    public float dotSpacing = 8f;

    /** 0 means "auto" - the renderer computes columns from width. */
    public int columns = 0;

    /** Opacity (0-255) applied to the not-yet-reached "remaining" dots. */
    public int remainingAlpha = 255;

    public boolean showText = true;
    public boolean showPercentage = true;
    public boolean showRemaining = true;
    public boolean showMotivational = false;
    public boolean showCurrentGlow = true;

    public String motivationalText = "";

    public float scale = 1f;
    public float translateX = 0f;
    public float translateY = 0f;

    public String layoutMode = LAYOUT_CENTER;

    /** Reserved space (in pixels) so the grid clears the status / nav bars. */
    public float safeTopOffset = 0f;
    public float safeBottomOffset = 0f;

    /**
     * Persisted user-chosen grid offset as a fraction of the surface width /
     * height (e.g. 0.1 = 10% right / down). Applied to the computed grid origin
     * and resolution-independent, so the preview and the wallpaper match.
     * Independent of the live pinch/pan {@link #translateX}.
     */
    public float userOffsetX = 0f;
    public float userOffsetY = 0f;

    /**
     * Live timer / clock overlay. {@link #timerLevel} 1..5 controls detail
     * (1 = date only, 5 = date + HH:mm:ss:ms). Position is a fraction of the
     * surface, like {@link #userOffsetX}.
     */
    public boolean showTimer = false;
    public int timerLevel = 3;
    public float timerOffsetX = 0f;
    public float timerOffsetY = 0f;

    public ThemeConfig themeConfig = ThemeConfig.amoledBlack();

    public RenderConfig() {
    }

    /** Resets the live transform applied by pinch-zoom / pan. */
    public void resetTransform() {
        scale = 1f;
        translateX = 0f;
        translateY = 0f;
    }

    /**
     * Sets {@link #translateX}/{@link #translateY} so the current {@link #scale}
     * zooms around the center of a {@code w} x {@code h} surface instead of the
     * top-left origin. Used by the static wallpaper / non-interactive previews.
     */
    public void applyCenteredZoom(int w, int h) {
        translateX = (w * 0.5f) * (1f - scale);
        translateY = (h * 0.5f) * (1f - scale);
    }
}

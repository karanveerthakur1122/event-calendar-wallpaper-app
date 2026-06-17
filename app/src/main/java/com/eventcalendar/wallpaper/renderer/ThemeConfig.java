package com.eventcalendar.wallpaper.renderer;

import android.graphics.Color;

/**
 * Immutable colour palette used by {@link DotCalendarRenderer}.
 *
 * Built-in presets are exposed through {@link #byId(String)}. The renderer never
 * mutates a ThemeConfig, so a single instance can be shared freely between the
 * preview view, the wallpaper engine and the export path.
 */
public final class ThemeConfig {

    public static final String AMOLED_BLACK = "amoled_black";
    public static final String DARK_RED = "dark_red";
    public static final String MONOCHROME = "monochrome";
    public static final String CLEAN_WHITE = "clean_white";
    public static final String NEON = "neon";
    public static final String CUSTOM = "custom";

    public final String id;
    public final int backgroundColor;
    public final int livedColor;
    public final int remainingColor;
    public final int currentColor;
    public final int textColor;
    public final int secondaryTextColor;

    public ThemeConfig(String id,
                       int backgroundColor,
                       int livedColor,
                       int remainingColor,
                       int currentColor,
                       int textColor,
                       int secondaryTextColor) {
        this.id = id;
        this.backgroundColor = backgroundColor;
        this.livedColor = livedColor;
        this.remainingColor = remainingColor;
        this.currentColor = currentColor;
        this.textColor = textColor;
        this.secondaryTextColor = secondaryTextColor;
    }

    /**
     * Returns a copy of this theme with the current-unit colour replaced.
     * Used when the user overrides the highlight colour in CustomizeActivity.
     */
    public ThemeConfig withCurrentColor(int newCurrentColor) {
        return new ThemeConfig(id, backgroundColor, livedColor, remainingColor,
                newCurrentColor, textColor, secondaryTextColor);
    }

    public static ThemeConfig byId(String id) {
        if (id == null) {
            return amoledBlack();
        }
        switch (id) {
            case DARK_RED:
                return darkRed();
            case MONOCHROME:
                return monochrome();
            case CLEAN_WHITE:
                return cleanWhite();
            case NEON:
                return neon();
            case AMOLED_BLACK:
            default:
                return amoledBlack();
        }
    }

    public static ThemeConfig amoledBlack() {
        return new ThemeConfig(
                AMOLED_BLACK,
                Color.BLACK,
                Color.parseColor("#E0E0E0"),
                Color.parseColor("#2A2A2A"),
                Color.parseColor("#FF3B30"),
                Color.parseColor("#FFFFFF"),
                Color.parseColor("#9E9E9E"));
    }

    public static ThemeConfig darkRed() {
        return new ThemeConfig(
                DARK_RED,
                Color.parseColor("#0A0506"),
                Color.parseColor("#B23A3A"),
                Color.parseColor("#2A2222"),
                Color.parseColor("#FF1F1F"),
                Color.parseColor("#F5E6E6"),
                Color.parseColor("#8A6A6A"));
    }

    public static ThemeConfig monochrome() {
        return new ThemeConfig(
                MONOCHROME,
                Color.BLACK,
                Color.parseColor("#FFFFFF"),
                Color.parseColor("#444444"),
                Color.parseColor("#FFFFFF"),
                Color.parseColor("#FFFFFF"),
                Color.parseColor("#888888"));
    }

    public static ThemeConfig cleanWhite() {
        return new ThemeConfig(
                CLEAN_WHITE,
                Color.parseColor("#FAFAFA"),
                Color.parseColor("#111111"),
                Color.parseColor("#D8D8D8"),
                Color.parseColor("#FF3B30"),
                Color.parseColor("#111111"),
                Color.parseColor("#777777"));
    }

    public static ThemeConfig neon() {
        return new ThemeConfig(
                NEON,
                Color.BLACK,
                Color.parseColor("#00E5A8"),
                Color.parseColor("#1E2A2A"),
                Color.parseColor("#FF2D55"),
                Color.parseColor("#E8FFF7"),
                Color.parseColor("#5FB39A"));
    }

    /** Builds a fully user-defined palette. */
    public static ThemeConfig custom(int backgroundColor,
                                     int livedColor,
                                     int remainingColor,
                                     int currentColor,
                                     int textColor,
                                     int secondaryTextColor) {
        return new ThemeConfig(CUSTOM, backgroundColor, livedColor, remainingColor,
                currentColor, textColor, secondaryTextColor);
    }
}

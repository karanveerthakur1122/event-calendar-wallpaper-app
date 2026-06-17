package com.eventcalendar.wallpaper.storage;

import android.content.Context;
import android.content.SharedPreferences;

import com.eventcalendar.wallpaper.model.CalendarUnit;
import com.eventcalendar.wallpaper.model.EventConfig;
import com.eventcalendar.wallpaper.model.EventType;
import com.eventcalendar.wallpaper.model.ShapeType;
import com.eventcalendar.wallpaper.renderer.RenderConfig;
import com.eventcalendar.wallpaper.renderer.ThemeConfig;
import com.eventcalendar.wallpaper.utils.EnumUtils;

/**
 * Single point of truth for persisted settings. Wraps SharedPreferences and
 * knows how to assemble the higher level config objects ({@link EventConfig},
 * {@link ThemeConfig}, {@link RenderConfig}) the rest of the app consumes.
 *
 * Intentionally a lightweight singleton - no database, no background threads.
 */
public final class PreferencesManager {

    private static final String PREFS_NAME = "event_calendar_prefs";
    private static final String DEFAULT_MOTIVATIONAL = "Make it count.";

    // --- Onboarding / event ---
    private static final String KEY_ONBOARDING_DONE = "onboarding_done";
    private static final String KEY_EVENT_TYPE = "event_type";
    private static final String KEY_TITLE = "title";
    private static final String KEY_START_DATE = "start_date";
    private static final String KEY_END_DATE = "end_date";
    private static final String KEY_DOB = "dob";
    private static final String KEY_UNIT = "unit";
    private static final String KEY_LIFESPAN = "lifespan_years";

    // --- Customization ---
    private static final String KEY_SHAPE = "shape_type";
    private static final String KEY_THEME = "theme_id";
    private static final String KEY_SHOW_TEXT = "show_text";
    private static final String KEY_SHOW_PERCENT = "show_percentage";
    private static final String KEY_SHOW_REMAINING = "show_remaining";
    private static final String KEY_SHOW_MOTIVATIONAL = "show_motivational";
    private static final String KEY_DOT_SIZE = "dot_size";
    private static final String KEY_DOT_SPACING = "dot_spacing";
    private static final String KEY_GRID_POSITION = "grid_position";
    private static final String KEY_SAFE_TOP = "safe_top";
    private static final String KEY_SAFE_BOTTOM = "safe_bottom";
    private static final String KEY_SHOW_GLOW = "show_glow";
    private static final String KEY_CURRENT_COLOR = "current_color";
    private static final String KEY_HAS_CURRENT_OVERRIDE = "has_current_override";
    private static final String KEY_MOTIVATIONAL_TEXT = "motivational_text";
    private static final String KEY_COLUMNS = "columns";
    private static final String KEY_REMAINING_ALPHA = "remaining_alpha";
    private static final String KEY_SCALE = "scale";
    private static final String KEY_OFFSET_X = "offset_x";
    private static final String KEY_OFFSET_Y = "offset_y";

    // --- Timer / clock ---
    private static final String KEY_TIMER_ENABLED = "timer_enabled";
    private static final String KEY_TIMER_LEVEL = "timer_level";
    private static final String KEY_TIMER_OFFSET_X = "timer_offset_x";
    private static final String KEY_TIMER_OFFSET_Y = "timer_offset_y";

    // --- Custom theme ---
    private static final String KEY_USE_CUSTOM_THEME = "use_custom_theme";
    private static final String KEY_CUSTOM_BG = "custom_bg";
    private static final String KEY_CUSTOM_LIVED = "custom_lived";
    private static final String KEY_CUSTOM_REMAINING = "custom_remaining";
    private static final String KEY_CUSTOM_CURRENT = "custom_current";
    private static final String KEY_CUSTOM_TEXT = "custom_text";
    private static final String KEY_CUSTOM_SECONDARY_TEXT = "custom_secondary_text";

    // --- Notifications ---
    private static final String KEY_NOTIFY_ENABLED = "notify_enabled";
    private static final String KEY_NOTIFY_HOUR = "notify_hour";
    private static final String KEY_NOTIFY_MINUTE = "notify_minute";

    // --- Multiple events ---
    private static final String KEY_EVENT_LIST = "event_list";
    private static final String KEY_ACTIVE_EVENT_ID = "active_event_id";

    private static volatile PreferencesManager instance;

    private final SharedPreferences prefs;

    private PreferencesManager(Context context) {
        // Application context avoids leaking an Activity.
        this.prefs = context.getApplicationContext()
                .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
    }

    public static PreferencesManager getInstance(Context context) {
        if (instance == null) {
            synchronized (PreferencesManager.class) {
                if (instance == null) {
                    instance = new PreferencesManager(context);
                }
            }
        }
        return instance;
    }

    public SharedPreferences raw() {
        return prefs;
    }

    public void registerListener(SharedPreferences.OnSharedPreferenceChangeListener l) {
        prefs.registerOnSharedPreferenceChangeListener(l);
    }

    public void unregisterListener(SharedPreferences.OnSharedPreferenceChangeListener l) {
        prefs.unregisterOnSharedPreferenceChangeListener(l);
    }

    // ------------------------------------------------------------------
    // Onboarding
    // ------------------------------------------------------------------

    public boolean isOnboardingCompleted() {
        return prefs.getBoolean(KEY_ONBOARDING_DONE, false);
    }

    public void setOnboardingCompleted(boolean done) {
        prefs.edit().putBoolean(KEY_ONBOARDING_DONE, done).apply();
    }

    // ------------------------------------------------------------------
    // Event config
    // ------------------------------------------------------------------

    public void saveEventConfig(EventConfig config) {
        SharedPreferences.Editor e = prefs.edit();
        e.putString(KEY_EVENT_TYPE, config.getEventType().name());
        e.putString(KEY_TITLE, config.getTitle());
        e.putLong(KEY_START_DATE, config.getStartDateMillis());
        e.putLong(KEY_END_DATE, config.getEndDateMillis());
        e.putInt(KEY_LIFESPAN, config.getLifespanYears());
        e.putString(KEY_UNIT, config.getUnit().name());
        e.apply();
    }

    public EventConfig getEventConfig() {
        EventConfig config = new EventConfig();
        config.setEventType(getEventType());
        config.setTitle(prefs.getString(KEY_TITLE, ""));
        config.setStartDateMillis(prefs.getLong(KEY_START_DATE, 0L));
        config.setEndDateMillis(prefs.getLong(KEY_END_DATE, 0L));
        config.setLifespanYears(prefs.getInt(KEY_LIFESPAN, EventConfig.DEFAULT_LIFESPAN_YEARS));
        config.setUnit(getUnit());
        return config;
    }

    public EventType getEventType() {
        return EnumUtils.valueOf(prefs.getString(KEY_EVENT_TYPE, null),
                EventType.class, EventType.LIFE_IN_WEEKS);
    }

    public CalendarUnit getUnit() {
        return EnumUtils.valueOf(prefs.getString(KEY_UNIT, null),
                CalendarUnit.class, CalendarUnit.WEEK);
    }

    public long getDob() {
        return prefs.getLong(KEY_DOB, 0L);
    }

    public void setDob(long dobMillis) {
        prefs.edit().putLong(KEY_DOB, dobMillis).apply();
    }

    // ------------------------------------------------------------------
    // Customization
    // ------------------------------------------------------------------

    public ShapeType getShapeType() {
        return EnumUtils.valueOf(prefs.getString(KEY_SHAPE, null),
                ShapeType.class, ShapeType.DOT);
    }

    public void setShapeType(ShapeType shape) {
        prefs.edit().putString(KEY_SHAPE, shape.name()).apply();
    }

    public String getThemeId() {
        return prefs.getString(KEY_THEME, ThemeConfig.AMOLED_BLACK);
    }

    public void setThemeId(String themeId) {
        prefs.edit().putString(KEY_THEME, themeId).apply();
    }

    public boolean isShowText() {
        return prefs.getBoolean(KEY_SHOW_TEXT, true);
    }

    public void setShowText(boolean show) {
        prefs.edit().putBoolean(KEY_SHOW_TEXT, show).apply();
    }

    public boolean isShowPercentage() {
        return prefs.getBoolean(KEY_SHOW_PERCENT, true);
    }

    public void setShowPercentage(boolean show) {
        prefs.edit().putBoolean(KEY_SHOW_PERCENT, show).apply();
    }

    public boolean isShowRemaining() {
        return prefs.getBoolean(KEY_SHOW_REMAINING, true);
    }

    public void setShowRemaining(boolean show) {
        prefs.edit().putBoolean(KEY_SHOW_REMAINING, show).apply();
    }

    public boolean isShowMotivational() {
        return prefs.getBoolean(KEY_SHOW_MOTIVATIONAL, false);
    }

    public void setShowMotivational(boolean show) {
        prefs.edit().putBoolean(KEY_SHOW_MOTIVATIONAL, show).apply();
    }

    public float getDotSize() {
        return prefs.getFloat(KEY_DOT_SIZE, 14f);
    }

    public void setDotSize(float size) {
        prefs.edit().putFloat(KEY_DOT_SIZE, size).apply();
    }

    public float getDotSpacing() {
        return prefs.getFloat(KEY_DOT_SPACING, 8f);
    }

    public void setDotSpacing(float spacing) {
        prefs.edit().putFloat(KEY_DOT_SPACING, spacing).apply();
    }

    public String getGridPosition() {
        return prefs.getString(KEY_GRID_POSITION, RenderConfig.LAYOUT_CENTER);
    }

    public void setGridPosition(String layoutMode) {
        prefs.edit().putString(KEY_GRID_POSITION, layoutMode).apply();
    }

    public float getSafeTopOffset() {
        return prefs.getFloat(KEY_SAFE_TOP, 0f);
    }

    public void setSafeTopOffset(float px) {
        prefs.edit().putFloat(KEY_SAFE_TOP, px).apply();
    }

    public float getSafeBottomOffset() {
        return prefs.getFloat(KEY_SAFE_BOTTOM, 0f);
    }

    public void setSafeBottomOffset(float px) {
        prefs.edit().putFloat(KEY_SAFE_BOTTOM, px).apply();
    }

    public boolean isShowCurrentGlow() {
        return prefs.getBoolean(KEY_SHOW_GLOW, true);
    }

    public void setShowCurrentGlow(boolean show) {
        prefs.edit().putBoolean(KEY_SHOW_GLOW, show).apply();
    }

    public boolean hasCurrentColorOverride() {
        return prefs.getBoolean(KEY_HAS_CURRENT_OVERRIDE, false);
    }

    public int getCurrentColorOverride() {
        return prefs.getInt(KEY_CURRENT_COLOR, 0);
    }

    public void setCurrentColorOverride(int color) {
        prefs.edit()
                .putInt(KEY_CURRENT_COLOR, color)
                .putBoolean(KEY_HAS_CURRENT_OVERRIDE, true)
                .apply();
    }

    public void clearCurrentColorOverride() {
        prefs.edit().putBoolean(KEY_HAS_CURRENT_OVERRIDE, false).apply();
    }

    public String getMotivationalText() {
        return prefs.getString(KEY_MOTIVATIONAL_TEXT, DEFAULT_MOTIVATIONAL);
    }

    public void setMotivationalText(String text) {
        prefs.edit().putString(KEY_MOTIVATIONAL_TEXT, text).apply();
    }

    /** 0 means "auto" - the renderer computes columns from width. */
    public int getColumns() {
        return prefs.getInt(KEY_COLUMNS, 0);
    }

    public void setColumns(int columns) {
        prefs.edit().putInt(KEY_COLUMNS, columns).apply();
    }

    public int getRemainingAlpha() {
        return prefs.getInt(KEY_REMAINING_ALPHA, 255);
    }

    public void setRemainingAlpha(int alpha) {
        prefs.edit().putInt(KEY_REMAINING_ALPHA, alpha).apply();
    }

    public float getScale() {
        return prefs.getFloat(KEY_SCALE, 1f);
    }

    public void setScale(float scale) {
        prefs.edit().putFloat(KEY_SCALE, scale).apply();
    }

    public float getOffsetX() {
        return prefs.getFloat(KEY_OFFSET_X, 0f);
    }

    public float getOffsetY() {
        return prefs.getFloat(KEY_OFFSET_Y, 0f);
    }

    public void setOffset(float x, float y) {
        prefs.edit()
                .putFloat(KEY_OFFSET_X, x)
                .putFloat(KEY_OFFSET_Y, y)
                .apply();
    }

    public void clearOffset() {
        prefs.edit()
                .putFloat(KEY_OFFSET_X, 0f)
                .putFloat(KEY_OFFSET_Y, 0f)
                .apply();
    }

    // ------------------------------------------------------------------
    // Timer / clock
    // ------------------------------------------------------------------

    public boolean isTimerEnabled() {
        return prefs.getBoolean(KEY_TIMER_ENABLED, false);
    }

    public void setTimerEnabled(boolean enabled) {
        prefs.edit().putBoolean(KEY_TIMER_ENABLED, enabled).apply();
    }

    /** Detail level 1..5 (1 = date only, 5 = date + HH:mm:ss:ms). */
    public int getTimerLevel() {
        return prefs.getInt(KEY_TIMER_LEVEL, 3);
    }

    public void setTimerLevel(int level) {
        prefs.edit().putInt(KEY_TIMER_LEVEL, level).apply();
    }

    public float getTimerOffsetX() {
        return prefs.getFloat(KEY_TIMER_OFFSET_X, 0f);
    }

    public float getTimerOffsetY() {
        return prefs.getFloat(KEY_TIMER_OFFSET_Y, 0f);
    }

    public void setTimerOffset(float x, float y) {
        prefs.edit()
                .putFloat(KEY_TIMER_OFFSET_X, x)
                .putFloat(KEY_TIMER_OFFSET_Y, y)
                .apply();
    }

    public void clearTimerOffset() {
        prefs.edit()
                .putFloat(KEY_TIMER_OFFSET_X, 0f)
                .putFloat(KEY_TIMER_OFFSET_Y, 0f)
                .apply();
    }

    // ------------------------------------------------------------------
    // Custom theme
    // ------------------------------------------------------------------

    public boolean isUseCustomTheme() {
        return prefs.getBoolean(KEY_USE_CUSTOM_THEME, false);
    }

    public void setUseCustomTheme(boolean use) {
        prefs.edit().putBoolean(KEY_USE_CUSTOM_THEME, use).apply();
    }

    public int getCustomColor(String which, int fallback) {
        return prefs.getInt(customKey(which), fallback);
    }

    public void setCustomColor(String which, int color) {
        prefs.edit().putInt(customKey(which), color).apply();
    }

    private static String customKey(String which) {
        switch (which) {
            case "bg": return KEY_CUSTOM_BG;
            case "lived": return KEY_CUSTOM_LIVED;
            case "remaining": return KEY_CUSTOM_REMAINING;
            case "current": return KEY_CUSTOM_CURRENT;
            case "text": return KEY_CUSTOM_TEXT;
            case "secondary": return KEY_CUSTOM_SECONDARY_TEXT;
            default: return KEY_CUSTOM_BG;
        }
    }

    // ------------------------------------------------------------------
    // Notifications
    // ------------------------------------------------------------------

    public boolean isNotifyEnabled() {
        return prefs.getBoolean(KEY_NOTIFY_ENABLED, false);
    }

    public void setNotifyEnabled(boolean enabled) {
        prefs.edit().putBoolean(KEY_NOTIFY_ENABLED, enabled).apply();
    }

    public int getNotifyHour() {
        return prefs.getInt(KEY_NOTIFY_HOUR, 9);
    }

    public int getNotifyMinute() {
        return prefs.getInt(KEY_NOTIFY_MINUTE, 0);
    }

    public void setNotifyTime(int hour, int minute) {
        prefs.edit()
                .putInt(KEY_NOTIFY_HOUR, hour)
                .putInt(KEY_NOTIFY_MINUTE, minute)
                .apply();
    }

    // ------------------------------------------------------------------
    // Multiple events
    // ------------------------------------------------------------------

    public String getEventListJson() {
        return prefs.getString(KEY_EVENT_LIST, null);
    }

    public void setEventListJson(String json) {
        prefs.edit().putString(KEY_EVENT_LIST, json).apply();
    }

    public String getActiveEventId() {
        return prefs.getString(KEY_ACTIVE_EVENT_ID, null);
    }

    public void setActiveEventId(String id) {
        prefs.edit().putString(KEY_ACTIVE_EVENT_ID, id).apply();
    }

    // ------------------------------------------------------------------
    // Config builders
    // ------------------------------------------------------------------

    public ThemeConfig buildThemeConfig() {
        ThemeConfig base;
        if (isUseCustomTheme()) {
            ThemeConfig fallback = ThemeConfig.amoledBlack();
            base = ThemeConfig.custom(
                    getCustomColor("bg", fallback.backgroundColor),
                    getCustomColor("lived", fallback.livedColor),
                    getCustomColor("remaining", fallback.remainingColor),
                    getCustomColor("current", fallback.currentColor),
                    getCustomColor("text", fallback.textColor),
                    getCustomColor("secondary", fallback.secondaryTextColor));
        } else {
            base = ThemeConfig.byId(getThemeId());
        }
        if (hasCurrentColorOverride()) {
            return base.withCurrentColor(getCurrentColorOverride());
        }
        return base;
    }

    /**
     * Fills a RenderConfig with everything except width/height/scale/translate
     * (those are owned by whoever is drawing the current surface).
     */
    public void applyTo(RenderConfig config) {
        config.shapeType = getShapeType();
        config.dotSize = getDotSize();
        config.dotSpacing = getDotSpacing();
        config.columns = getColumns();
        config.remainingAlpha = getRemainingAlpha();
        config.showText = isShowText();
        config.showPercentage = isShowPercentage();
        config.showRemaining = isShowRemaining();
        config.showMotivational = isShowMotivational();
        config.motivationalText = getMotivationalText();
        config.showCurrentGlow = isShowCurrentGlow();
        config.layoutMode = getGridPosition();
        config.safeTopOffset = getSafeTopOffset();
        config.safeBottomOffset = getSafeBottomOffset();
        config.scale = getScale();
        config.userOffsetX = getOffsetX();
        config.userOffsetY = getOffsetY();
        config.showTimer = isTimerEnabled();
        config.timerLevel = getTimerLevel();
        config.timerOffsetX = getTimerOffsetX();
        config.timerOffsetY = getTimerOffsetY();
        config.themeConfig = buildThemeConfig();
    }

    public RenderConfig buildRenderConfig() {
        RenderConfig config = new RenderConfig();
        applyTo(config);
        return config;
    }
}

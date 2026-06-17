package com.eventcalendar.wallpaper.utils;

/**
 * Small helpers for safely parsing enums from persisted strings.
 */
public final class EnumUtils {

    private EnumUtils() {
    }

    /**
     * Returns the enum constant named {@code name}, or {@code fallback} when the
     * name is null or does not match any constant.
     */
    public static <T extends Enum<T>> T valueOf(String name, Class<T> type, T fallback) {
        if (name == null) {
            return fallback;
        }
        try {
            return Enum.valueOf(type, name);
        } catch (IllegalArgumentException ex) {
            return fallback;
        }
    }
}

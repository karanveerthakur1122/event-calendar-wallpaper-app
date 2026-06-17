package com.eventcalendar.wallpaper.utils;

import com.eventcalendar.wallpaper.model.CalendarUnit;

import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.Locale;

/**
 * Small, allocation-light date helpers. All conversion between epoch millis and
 * {@link LocalDate} funnels through here so the rest of the app stays consistent
 * about time zones.
 */
public final class DateUtils {

    private static final DateTimeFormatter DISPLAY_FORMAT =
            DateTimeFormatter.ofPattern("MMM d, yyyy", Locale.getDefault());

    private DateUtils() {
    }

    public static LocalDate toLocalDate(long epochMillis) {
        return Instant.ofEpochMilli(epochMillis)
                .atZone(ZoneId.systemDefault())
                .toLocalDate();
    }

    public static long toEpochMillis(LocalDate date) {
        return date.atStartOfDay(ZoneId.systemDefault())
                .toInstant()
                .toEpochMilli();
    }

    public static String formatDate(long epochMillis) {
        return DISPLAY_FORMAT.format(toLocalDate(epochMillis));
    }

    /** e.g. "weeks", "days". Always plural; the counts are rarely exactly 1. */
    public static String unitPlural(CalendarUnit unit) {
        switch (unit) {
            case DAY:
                return "days";
            case MONTH:
                return "months";
            case YEAR:
                return "years";
            case WEEK:
            default:
                return "weeks";
        }
    }
}

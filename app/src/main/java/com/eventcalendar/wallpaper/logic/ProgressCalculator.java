package com.eventcalendar.wallpaper.logic;

import com.eventcalendar.wallpaper.model.CalendarUnit;
import com.eventcalendar.wallpaper.model.EventConfig;
import com.eventcalendar.wallpaper.utils.DateUtils;

import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.Locale;

/**
 * Centralised, stateless date math. Every progress number in the app is produced
 * here so leap years, clamping and edge cases live in exactly one place.
 *
 * Contract guaranteed by every branch:
 *   - totalUnits >= 1
 *   - 0 <= passedUnits <= totalUnits
 *   - remainingUnits == totalUnits - passedUnits
 *   - currentUnitIndex in [0, totalUnits - 1]
 *
 * No object allocation happens on a draw loop - callers must cache the result
 * and only recompute when the date or configuration changes.
 */
public final class ProgressCalculator {

    private static final int WEEKS_PER_YEAR = 52;

    private ProgressCalculator() {
    }

    public static ProgressResult calculate(EventConfig config, long dobMillis, long nowMillis) {
        switch (config.getEventType()) {
            case YEAR_PROGRESS:
                return calculateYear(nowMillis);
            case MONTH_PROGRESS:
                return calculateMonth(nowMillis);
            case CUSTOM_COUNTDOWN:
                return calculateCustom(config, nowMillis);
            case LIFE_IN_WEEKS:
            default:
                return calculateLife(config, dobMillis, nowMillis);
        }
    }

    private static ProgressResult calculateLife(EventConfig config, long dobMillis, long nowMillis) {
        int lifespan = config.getLifespanYears() > 0
                ? config.getLifespanYears() : EventConfig.DEFAULT_LIFESPAN_YEARS;
        int total = lifespan * WEEKS_PER_YEAR;

        long passedRaw = 0L;
        if (dobMillis > 0L) {
            LocalDate dob = DateUtils.toLocalDate(dobMillis);
            LocalDate now = DateUtils.toLocalDate(nowMillis);
            passedRaw = ChronoUnit.WEEKS.between(dob, now);
        }
        int passed = clampPassed(passedRaw, total);
        return build(total, passed, CalendarUnit.WEEK, "lived");
    }

    private static ProgressResult calculateYear(long nowMillis) {
        LocalDate now = DateUtils.toLocalDate(nowMillis);
        int total = now.lengthOfYear();          // 365 or 366, leap-year aware
        int passed = clampPassed(now.getDayOfYear() - 1, total);
        return build(total, passed, CalendarUnit.DAY, "passed");
    }

    private static ProgressResult calculateMonth(long nowMillis) {
        LocalDate now = DateUtils.toLocalDate(nowMillis);
        int total = now.lengthOfMonth();         // 28/29/30/31, leap-year aware
        int passed = clampPassed(now.getDayOfMonth() - 1, total);
        return build(total, passed, CalendarUnit.DAY, "passed");
    }

    private static ProgressResult calculateCustom(EventConfig config, long nowMillis) {
        long startMillis = config.getStartDateMillis();
        long endMillis = config.getEndDateMillis();
        CalendarUnit unit = config.getUnit();

        // Guard against unset / inverted ranges.
        if (startMillis <= 0L || endMillis <= startMillis) {
            return build(1, 0, unit, "passed");
        }

        LocalDate start = DateUtils.toLocalDate(startMillis);
        LocalDate end = DateUtils.toLocalDate(endMillis);
        LocalDate now = DateUtils.toLocalDate(nowMillis);

        long totalRaw = unitsBetween(unit, start, end);
        int total = (int) Math.max(1, Math.min(totalRaw, Integer.MAX_VALUE));

        long passedRaw;
        if (now.isBefore(start)) {
            passedRaw = 0L;
        } else if (!now.isBefore(end)) {
            passedRaw = total;
        } else {
            passedRaw = unitsBetween(unit, start, now);
        }
        int passed = clampPassed(passedRaw, total);
        return build(total, passed, unit, "passed");
    }

    private static long unitsBetween(CalendarUnit unit, LocalDate from, LocalDate to) {
        switch (unit) {
            case DAY:
                return ChronoUnit.DAYS.between(from, to);
            case MONTH:
                return ChronoUnit.MONTHS.between(from, to);
            case YEAR:
                return ChronoUnit.YEARS.between(from, to);
            case WEEK:
            default:
                return ChronoUnit.WEEKS.between(from, to);
        }
    }

    private static ProgressResult build(int total, int passed, CalendarUnit unit, String verb) {
        int safeTotal = Math.max(1, total);
        int safePassed = clampPassed(passed, safeTotal);
        int remaining = safeTotal - safePassed;
        int currentIndex = Math.min(Math.max(safePassed, 0), safeTotal - 1);
        float percentage = (safePassed * 100f) / safeTotal;

        String unitName = DateUtils.unitPlural(unit);
        String progressText = String.format(Locale.getDefault(),
                "%d / %d %s %s", safePassed, safeTotal, unitName, verb);
        String remainingText = String.format(Locale.getDefault(),
                "%d %s remaining", remaining, unitName);

        return new ProgressResult(safeTotal, safePassed, remaining,
                currentIndex, percentage, progressText, remainingText);
    }

    private static int clampPassed(long passed, int total) {
        if (passed < 0L) {
            return 0;
        }
        if (passed > total) {
            return total;
        }
        return (int) passed;
    }
}

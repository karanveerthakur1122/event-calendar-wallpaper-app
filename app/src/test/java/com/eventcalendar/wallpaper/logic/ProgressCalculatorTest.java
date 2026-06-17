package com.eventcalendar.wallpaper.logic;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import com.eventcalendar.wallpaper.model.CalendarUnit;
import com.eventcalendar.wallpaper.model.EventConfig;
import com.eventcalendar.wallpaper.model.EventType;
import com.eventcalendar.wallpaper.utils.DateUtils;

import org.junit.Test;

import java.time.LocalDate;

/**
 * Unit tests for the core date math. These run on the JVM (no Android) because
 * {@link ProgressCalculator} depends only on {@code java.time}.
 */
public class ProgressCalculatorTest {

    private static long millis(int year, int month, int day) {
        return DateUtils.toEpochMillis(LocalDate.of(year, month, day));
    }

    @Test
    public void yearProgress_firstDay_isZeroOfFullYear() {
        EventConfig config = new EventConfig();
        config.setEventType(EventType.YEAR_PROGRESS);

        ProgressResult r = ProgressCalculator.calculate(config, 0L, millis(2023, 1, 1));

        assertEquals(365, r.totalUnits);
        assertEquals(0, r.passedUnits);
        assertEquals(365, r.remainingUnits);
        assertEquals(0f, r.progressPercentage, 0.0001f);
    }

    @Test
    public void yearProgress_isLeapYearAware() {
        EventConfig config = new EventConfig();
        config.setEventType(EventType.YEAR_PROGRESS);

        ProgressResult r = ProgressCalculator.calculate(config, 0L, millis(2024, 6, 1));

        assertEquals(366, r.totalUnits);
    }

    @Test
    public void monthProgress_countsElapsedDaysOfMonth() {
        EventConfig config = new EventConfig();
        config.setEventType(EventType.MONTH_PROGRESS);

        ProgressResult r = ProgressCalculator.calculate(config, 0L, millis(2023, 4, 15));

        assertEquals(30, r.totalUnits);
        assertEquals(14, r.passedUnits);
        assertEquals(16, r.remainingUnits);
    }

    @Test
    public void customCountdown_midRange_isHalfway() {
        EventConfig config = new EventConfig();
        config.setEventType(EventType.CUSTOM_COUNTDOWN);
        config.setUnit(CalendarUnit.DAY);
        config.setStartDateMillis(millis(2023, 1, 1));
        config.setEndDateMillis(millis(2023, 1, 11));

        ProgressResult r = ProgressCalculator.calculate(config, 0L, millis(2023, 1, 6));

        assertEquals(10, r.totalUnits);
        assertEquals(5, r.passedUnits);
        assertEquals(50f, r.progressPercentage, 0.0001f);
    }

    @Test
    public void customCountdown_beforeStart_clampsToZero() {
        EventConfig config = new EventConfig();
        config.setEventType(EventType.CUSTOM_COUNTDOWN);
        config.setUnit(CalendarUnit.DAY);
        config.setStartDateMillis(millis(2023, 1, 10));
        config.setEndDateMillis(millis(2023, 1, 20));

        ProgressResult r = ProgressCalculator.calculate(config, 0L, millis(2023, 1, 1));

        assertEquals(0, r.passedUnits);
    }

    @Test
    public void customCountdown_afterEnd_clampsToTotal() {
        EventConfig config = new EventConfig();
        config.setEventType(EventType.CUSTOM_COUNTDOWN);
        config.setUnit(CalendarUnit.DAY);
        config.setStartDateMillis(millis(2023, 1, 1));
        config.setEndDateMillis(millis(2023, 1, 11));

        ProgressResult r = ProgressCalculator.calculate(config, 0L, millis(2023, 2, 1));

        assertEquals(r.totalUnits, r.passedUnits);
        assertEquals(0, r.remainingUnits);
    }

    @Test
    public void customCountdown_invertedRange_isSafe() {
        EventConfig config = new EventConfig();
        config.setEventType(EventType.CUSTOM_COUNTDOWN);
        config.setUnit(CalendarUnit.DAY);
        config.setStartDateMillis(millis(2023, 5, 1));
        config.setEndDateMillis(millis(2023, 1, 1));

        ProgressResult r = ProgressCalculator.calculate(config, 0L, millis(2023, 3, 1));

        assertTrue(r.totalUnits >= 1);
        assertEquals(0, r.passedUnits);
    }

    @Test
    public void contract_invariantsAlwaysHold() {
        EventConfig config = new EventConfig();
        config.setEventType(EventType.LIFE_IN_WEEKS);

        ProgressResult r = ProgressCalculator.calculate(
                config, millis(1990, 1, 1), millis(2023, 1, 1));

        assertTrue(r.totalUnits >= 1);
        assertTrue(r.passedUnits >= 0);
        assertTrue(r.passedUnits <= r.totalUnits);
        assertEquals(r.totalUnits - r.passedUnits, r.remainingUnits);
        assertTrue(r.currentUnitIndex >= 0);
        assertTrue(r.currentUnitIndex < r.totalUnits);
    }
}

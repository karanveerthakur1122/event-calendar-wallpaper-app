package com.eventcalendar.wallpaper.logic;

/**
 * Immutable snapshot of progress for a single event, ready for both rendering
 * and display. Computed by {@link ProgressCalculator} and cached by callers so
 * the expensive date math runs only when something actually changes.
 */
public final class ProgressResult {

    public final int totalUnits;
    public final int passedUnits;
    public final int remainingUnits;
    public final int currentUnitIndex;
    public final float progressPercentage;
    public final String progressText;
    public final String remainingText;

    public ProgressResult(int totalUnits,
                          int passedUnits,
                          int remainingUnits,
                          int currentUnitIndex,
                          float progressPercentage,
                          String progressText,
                          String remainingText) {
        this.totalUnits = totalUnits;
        this.passedUnits = passedUnits;
        this.remainingUnits = remainingUnits;
        this.currentUnitIndex = currentUnitIndex;
        this.progressPercentage = progressPercentage;
        this.progressText = progressText;
        this.remainingText = remainingText;
    }
}

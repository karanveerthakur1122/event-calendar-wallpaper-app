package com.eventcalendar.wallpaper.utils;

import static org.junit.Assert.assertEquals;

import com.eventcalendar.wallpaper.model.CalendarUnit;

import org.junit.Test;

public class EnumUtilsTest {

    @Test
    public void validName_parses() {
        assertEquals(CalendarUnit.MONTH,
                EnumUtils.valueOf("MONTH", CalendarUnit.class, CalendarUnit.WEEK));
    }

    @Test
    public void nullName_usesFallback() {
        assertEquals(CalendarUnit.WEEK,
                EnumUtils.valueOf(null, CalendarUnit.class, CalendarUnit.WEEK));
    }

    @Test
    public void unknownName_usesFallback() {
        assertEquals(CalendarUnit.DAY,
                EnumUtils.valueOf("WeEk", CalendarUnit.class, CalendarUnit.DAY));
    }
}

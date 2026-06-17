package com.eventcalendar.wallpaper.model;

import static org.junit.Assert.assertEquals;

import org.json.JSONObject;
import org.junit.Test;

/**
 * Round-trip tests for {@link EventConfig} JSON serialization, which backs the
 * multi-event persistence in {@code EventStore}. Uses the JVM {@code org.json}
 * test dependency so no emulator is required.
 */
public class EventConfigJsonTest {

    @Test
    public void roundTrip_preservesAllFields() throws Exception {
        EventConfig original = new EventConfig();
        original.setId("abc-123");
        original.setTitle("My Trip");
        original.setEventType(EventType.CUSTOM_COUNTDOWN);
        original.setStartDateMillis(1000L);
        original.setEndDateMillis(2000L);
        original.setUnit(CalendarUnit.MONTH);
        original.setLifespanYears(80);

        EventConfig restored = EventConfig.fromJson(original.toJson());

        assertEquals(original.getId(), restored.getId());
        assertEquals(original.getTitle(), restored.getTitle());
        assertEquals(original.getEventType(), restored.getEventType());
        assertEquals(original.getStartDateMillis(), restored.getStartDateMillis());
        assertEquals(original.getEndDateMillis(), restored.getEndDateMillis());
        assertEquals(original.getUnit(), restored.getUnit());
        assertEquals(original.getLifespanYears(), restored.getLifespanYears());
    }

    @Test
    public void fromJson_emptyObject_fallsBackToDefaults() {
        EventConfig restored = EventConfig.fromJson(new JSONObject());

        assertEquals("default", restored.getId());
        assertEquals(EventType.LIFE_IN_WEEKS, restored.getEventType());
        assertEquals(CalendarUnit.WEEK, restored.getUnit());
        assertEquals(EventConfig.DEFAULT_LIFESPAN_YEARS, restored.getLifespanYears());
    }

    @Test
    public void fromJson_corruptEnum_fallsBackGracefully() throws Exception {
        JSONObject o = new JSONObject();
        o.put("eventType", "NOT_A_REAL_TYPE");
        o.put("unit", "NONSENSE");

        EventConfig restored = EventConfig.fromJson(o);

        assertEquals(EventType.LIFE_IN_WEEKS, restored.getEventType());
        assertEquals(CalendarUnit.WEEK, restored.getUnit());
    }
}

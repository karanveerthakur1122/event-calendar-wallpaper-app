package com.eventcalendar.wallpaper.model;

import com.eventcalendar.wallpaper.utils.EnumUtils;

import org.json.JSONException;
import org.json.JSONObject;

/**
 * Plain data holder describing what the user wants to track.
 *
 * This is intentionally a dumb POJO: no date math. It does know how to
 * (de)serialize itself to JSON so {@code EventStore} can persist a list of
 * events. {@code ProgressCalculator} turns this into a {@code ProgressResult}.
 */
public final class EventConfig {

    public static final int DEFAULT_LIFESPAN_YEARS = 90;

    private String id;
    private String title;
    private EventType eventType;
    private long startDateMillis;
    private long endDateMillis;
    private CalendarUnit unit;
    private int lifespanYears;

    public EventConfig() {
        this.id = "default";
        this.title = "";
        this.eventType = EventType.LIFE_IN_WEEKS;
        this.startDateMillis = 0L;
        this.endDateMillis = 0L;
        this.unit = CalendarUnit.WEEK;
        this.lifespanYears = DEFAULT_LIFESPAN_YEARS;
    }

    public String getId() {
        return id;
    }

    public void setId(String id) {
        this.id = id;
    }

    public String getTitle() {
        return title;
    }

    public void setTitle(String title) {
        this.title = title;
    }

    public EventType getEventType() {
        return eventType;
    }

    public void setEventType(EventType eventType) {
        this.eventType = eventType;
    }

    public long getStartDateMillis() {
        return startDateMillis;
    }

    public void setStartDateMillis(long startDateMillis) {
        this.startDateMillis = startDateMillis;
    }

    public long getEndDateMillis() {
        return endDateMillis;
    }

    public void setEndDateMillis(long endDateMillis) {
        this.endDateMillis = endDateMillis;
    }

    public CalendarUnit getUnit() {
        return unit;
    }

    public void setUnit(CalendarUnit unit) {
        this.unit = unit;
    }

    public int getLifespanYears() {
        return lifespanYears;
    }

    public void setLifespanYears(int lifespanYears) {
        this.lifespanYears = lifespanYears;
    }

    public JSONObject toJson() throws JSONException {
        JSONObject o = new JSONObject();
        o.put("id", id);
        o.put("title", title);
        o.put("eventType", eventType.name());
        o.put("startDateMillis", startDateMillis);
        o.put("endDateMillis", endDateMillis);
        o.put("unit", unit.name());
        o.put("lifespanYears", lifespanYears);
        return o;
    }

    public static EventConfig fromJson(JSONObject o) {
        EventConfig c = new EventConfig();
        c.id = o.optString("id", "default");
        c.title = o.optString("title", "");
        c.eventType = EnumUtils.valueOf(o.optString("eventType", null),
                EventType.class, EventType.LIFE_IN_WEEKS);
        c.startDateMillis = o.optLong("startDateMillis", 0L);
        c.endDateMillis = o.optLong("endDateMillis", 0L);
        c.unit = EnumUtils.valueOf(o.optString("unit", null),
                CalendarUnit.class, CalendarUnit.WEEK);
        c.lifespanYears = o.optInt("lifespanYears", DEFAULT_LIFESPAN_YEARS);
        return c;
    }
}

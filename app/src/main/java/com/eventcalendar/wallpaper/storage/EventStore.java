package com.eventcalendar.wallpaper.storage;

import android.content.Context;

import com.eventcalendar.wallpaper.model.EventConfig;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/**
 * Manages the list of saved {@link EventConfig} profiles, persisted as a JSON
 * array in {@link PreferencesManager}. Backward compatible: if no list exists
 * yet, it migrates the legacy single event (stored in flat pref keys) into a
 * one-item list on first access.
 */
public final class EventStore {

    private static volatile EventStore instance;

    private final PreferencesManager prefs;

    private EventStore(Context context) {
        this.prefs = PreferencesManager.getInstance(context);
    }

    public static EventStore getInstance(Context context) {
        if (instance == null) {
            synchronized (EventStore.class) {
                if (instance == null) {
                    instance = new EventStore(context);
                }
            }
        }
        return instance;
    }

    public static String newId() {
        return UUID.randomUUID().toString();
    }

    public synchronized List<EventConfig> getAll() {
        List<EventConfig> list = new ArrayList<>();
        String json = prefs.getEventListJson();
        if (json == null) {
            // Migrate legacy single event into the list.
            EventConfig legacy = prefs.getEventConfig();
            if (legacy.getId() == null || legacy.getId().isEmpty()) {
                legacy.setId("default");
            }
            list.add(legacy);
            persist(list);
            if (prefs.getActiveEventId() == null) {
                prefs.setActiveEventId(legacy.getId());
            }
            return list;
        }
        try {
            JSONArray arr = new JSONArray(json);
            for (int i = 0; i < arr.length(); i++) {
                JSONObject o = arr.getJSONObject(i);
                list.add(EventConfig.fromJson(o));
            }
        } catch (JSONException e) {
            // Corrupt data - fall back to a single migrated event.
            list.clear();
            list.add(prefs.getEventConfig());
        }
        return list;
    }

    public synchronized EventConfig getById(String id) {
        for (EventConfig c : getAll()) {
            if (c.getId().equals(id)) {
                return c;
            }
        }
        return null;
    }

    public synchronized EventConfig getActive() {
        List<EventConfig> all = getAll();
        String activeId = prefs.getActiveEventId();
        if (activeId != null) {
            for (EventConfig c : all) {
                if (c.getId().equals(activeId)) {
                    return c;
                }
            }
        }
        EventConfig first = all.isEmpty() ? prefs.getEventConfig() : all.get(0);
        prefs.setActiveEventId(first.getId());
        return first;
    }

    public synchronized void setActive(String id) {
        prefs.setActiveEventId(id);
        // Mirror into the legacy flat keys so the renderer/wallpaper and any
        // code still reading getEventConfig() reflect the active event.
        EventConfig active = getById(id);
        if (active != null) {
            prefs.saveEventConfig(active);
        }
    }

    public synchronized void save(EventConfig config) {
        if (config.getId() == null || config.getId().isEmpty()) {
            config.setId(newId());
        }
        List<EventConfig> all = getAll();
        boolean replaced = false;
        for (int i = 0; i < all.size(); i++) {
            if (all.get(i).getId().equals(config.getId())) {
                all.set(i, config);
                replaced = true;
                break;
            }
        }
        if (!replaced) {
            all.add(config);
        }
        persist(all);
        prefs.setActiveEventId(config.getId());
        prefs.saveEventConfig(config);
    }

    public synchronized boolean delete(String id) {
        List<EventConfig> all = getAll();
        if (all.size() <= 1) {
            return false;
        }
        EventConfig removed = null;
        for (EventConfig c : all) {
            if (c.getId().equals(id)) {
                removed = c;
                break;
            }
        }
        if (removed == null) {
            return false;
        }
        all.remove(removed);
        persist(all);
        if (id.equals(prefs.getActiveEventId())) {
            setActive(all.get(0).getId());
        }
        return true;
    }

    private void persist(List<EventConfig> list) {
        JSONArray arr = new JSONArray();
        try {
            for (EventConfig c : list) {
                arr.put(c.toJson());
            }
        } catch (JSONException e) {
            return;
        }
        prefs.setEventListJson(arr.toString());
    }
}

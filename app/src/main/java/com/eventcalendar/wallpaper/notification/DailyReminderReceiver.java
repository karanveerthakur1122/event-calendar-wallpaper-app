package com.eventcalendar.wallpaper.notification;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;

import com.eventcalendar.wallpaper.storage.PreferencesManager;

/**
 * Fired by {@link NotificationHelper}'s daily alarm. Posts the current progress
 * summary if reminders are still enabled.
 */
public final class DailyReminderReceiver extends BroadcastReceiver {

    @Override
    public void onReceive(Context context, Intent intent) {
        PreferencesManager prefs = PreferencesManager.getInstance(context);
        if (!prefs.isNotifyEnabled()) {
            return;
        }
        NotificationHelper.notifyNow(context);
    }
}

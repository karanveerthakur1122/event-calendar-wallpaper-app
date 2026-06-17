package com.eventcalendar.wallpaper.notification;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;

/**
 * Alarms set with {@link android.app.AlarmManager} are cleared when the device
 * reboots (or the app is force-stopped and updated). This receiver listens for
 * boot / package-replaced broadcasts and re-arms the daily reminder so it keeps
 * firing without the user having to reopen the customise screen.
 */
public final class BootReceiver extends BroadcastReceiver {

    @Override
    public void onReceive(Context context, Intent intent) {
        if (intent == null || intent.getAction() == null) {
            return;
        }
        String action = intent.getAction();
        if (Intent.ACTION_BOOT_COMPLETED.equals(action)
                || Intent.ACTION_MY_PACKAGE_REPLACED.equals(action)
                || Intent.ACTION_LOCKED_BOOT_COMPLETED.equals(action)) {
            NotificationHelper.rescheduleIfEnabled(context);
        }
    }
}

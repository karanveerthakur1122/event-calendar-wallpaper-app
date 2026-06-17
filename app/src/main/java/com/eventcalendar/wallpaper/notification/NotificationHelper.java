package com.eventcalendar.wallpaper.notification;

import android.app.AlarmManager;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.os.Build;

import androidx.core.app.ActivityCompat;
import androidx.core.app.NotificationCompat;

import com.eventcalendar.wallpaper.R;
import com.eventcalendar.wallpaper.logic.ProgressCalculator;
import com.eventcalendar.wallpaper.logic.ProgressResult;
import com.eventcalendar.wallpaper.model.EventConfig;
import com.eventcalendar.wallpaper.storage.EventStore;
import com.eventcalendar.wallpaper.storage.PreferencesManager;

import java.util.Calendar;
import java.util.Locale;

/**
 * Owns the daily-reminder notification channel and the {@link AlarmManager}
 * scheduling that fires {@link DailyReminderReceiver} once a day.
 */
public final class NotificationHelper {

    public static final String CHANNEL_ID = "daily_progress";
    public static final int NOTIFICATION_ID = 1001;

    private static final int REQUEST_CODE = 7001;

    private NotificationHelper() {
    }

    public static void ensureChannel(Context context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            NotificationChannel channel = new NotificationChannel(
                    CHANNEL_ID,
                    context.getString(R.string.notification_channel_name),
                    NotificationManager.IMPORTANCE_DEFAULT);
            channel.setDescription(context.getString(R.string.notification_channel_desc));
            NotificationManager nm = context.getSystemService(NotificationManager.class);
            if (nm != null) {
                nm.createNotificationChannel(channel);
            }
        }
    }

    public static void schedule(Context context, int hour, int minute) {
        ensureChannel(context);
        AlarmManager am = (AlarmManager) context.getSystemService(Context.ALARM_SERVICE);
        if (am == null) {
            return;
        }

        Calendar next = Calendar.getInstance();
        next.set(Calendar.HOUR_OF_DAY, hour);
        next.set(Calendar.MINUTE, minute);
        next.set(Calendar.SECOND, 0);
        next.set(Calendar.MILLISECOND, 0);
        if (next.getTimeInMillis() <= System.currentTimeMillis()) {
            next.add(Calendar.DAY_OF_YEAR, 1);
        }

        am.setInexactRepeating(
                AlarmManager.RTC_WAKEUP,
                next.getTimeInMillis(),
                AlarmManager.INTERVAL_DAY,
                pendingIntent(context));
    }

    public static void cancel(Context context) {
        AlarmManager am = (AlarmManager) context.getSystemService(Context.ALARM_SERVICE);
        if (am != null) {
            am.cancel(pendingIntent(context));
        }
    }

    /**
     * Re-arms the daily alarm if the user has reminders enabled. Safe to call on
     * every app start and after a device reboot - it is a no-op when reminders
     * are off, and {@link AlarmManager} de-duplicates the (immutable) pending
     * intent so repeated calls never stack alarms.
     */
    public static void rescheduleIfEnabled(Context context) {
        PreferencesManager prefs = PreferencesManager.getInstance(context);
        if (prefs.isNotifyEnabled()) {
            schedule(context, prefs.getNotifyHour(), prefs.getNotifyMinute());
        }
    }

    /**
     * Builds and posts the progress notification right now. Used both by the
     * daily alarm receiver and as immediate confirmation when the user enables
     * reminders. Returns false if the POST_NOTIFICATIONS permission is missing.
     */
    public static boolean notifyNow(Context context) {
        ensureChannel(context);

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU
                && ActivityCompat.checkSelfPermission(context,
                android.Manifest.permission.POST_NOTIFICATIONS)
                != PackageManager.PERMISSION_GRANTED) {
            return false;
        }

        PreferencesManager prefs = PreferencesManager.getInstance(context);
        EventConfig event = EventStore.getInstance(context).getActive();
        ProgressResult result = ProgressCalculator.calculate(
                event, prefs.getDob(), System.currentTimeMillis());

        String title = event.getTitle() == null || event.getTitle().isEmpty()
                ? context.getString(R.string.app_name) : event.getTitle();
        String text = String.format(Locale.getDefault(),
                "%.2f%% - %s", result.progressPercentage, result.remainingText);

        NotificationCompat.Builder builder = new NotificationCompat.Builder(context, CHANNEL_ID)
                .setSmallIcon(R.drawable.ic_stat_notify)
                .setContentTitle(title)
                .setContentText(text)
                .setStyle(new NotificationCompat.BigTextStyle().bigText(text))
                .setAutoCancel(true)
                .setPriority(NotificationCompat.PRIORITY_DEFAULT);

        NotificationManager nm = (NotificationManager)
                context.getSystemService(Context.NOTIFICATION_SERVICE);
        if (nm != null) {
            nm.notify(NOTIFICATION_ID, builder.build());
        }
        return true;
    }

    private static PendingIntent pendingIntent(Context context) {
        Intent intent = new Intent(context, DailyReminderReceiver.class);
        int flags = PendingIntent.FLAG_UPDATE_CURRENT;
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            flags |= PendingIntent.FLAG_IMMUTABLE;
        }
        return PendingIntent.getBroadcast(context, REQUEST_CODE, intent, flags);
    }
}

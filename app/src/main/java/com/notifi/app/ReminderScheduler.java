package com.notifi.app;

import android.app.AlarmManager;
import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.os.Build;

public final class ReminderScheduler {
    private static final String CHANNEL_ID = "notifi_reminders";
    private static final int ALARM_REQUEST_CODE = 1001;
    private static final int NOTIFICATION_ID = 2001;

    private ReminderScheduler() {}

    public static void scheduleOrCancel(Context context) {
        Context appCtx = context.getApplicationContext();
        AlarmManager am = (AlarmManager) appCtx.getSystemService(Context.ALARM_SERVICE);
        if (am == null) return;

        PendingIntent pi = buildAlarmPendingIntent(appCtx);
        am.cancel(pi);

        boolean enabled = Prefs.isNotifyEnabled(appCtx);
        int pendingCount = TaskDbHelper.getInstance(appCtx).getPendingCount();

        if (!enabled || pendingCount <= 0) {
            return;
        }

        long intervalMs = Prefs.getIntervalMinutes(appCtx) * 60_000L;
        long triggerAt = System.currentTimeMillis() + intervalMs;

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            if (am.canScheduleExactAlarms()) {
                am.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAt, pi);
            } else {
                am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAt, pi);
            }
        } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            am.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAt, pi);
        } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.KITKAT) {
            am.setExact(AlarmManager.RTC_WAKEUP, triggerAt, pi);
        } else {
            am.set(AlarmManager.RTC_WAKEUP, triggerAt, pi);
        }
    }

    public static void showNotification(Context context, boolean isTest) {
        Context appCtx = context.getApplicationContext();
        NotificationManager nm = (NotificationManager) appCtx.getSystemService(Context.NOTIFICATION_SERVICE);
        if (nm == null) return;

        ensureChannel(nm);

        TaskDbHelper db = TaskDbHelper.getInstance(appCtx);
        int pendingCount = db.getPendingCount();
        String firstTitle = db.getFirstPendingTitle();
        String intervalLabel = Prefs.formatInterval(Prefs.getIntervalMinutes(appCtx));

        String title;
        String body;
        if (!Prefs.isNotifyEnabled(appCtx) && isTest) {
            title = "Notifications are OFF";
            body = "Turn ON notify_every at the bottom to receive periodic reminders.";
        } else if (pendingCount <= 0) {
            if (!isTest) return;
            title = "All caught up — 0 pending tasks";
            body = "Periodic reminder is paused until you add a task.";
        } else {
            title = pendingCount == 1
                ? "Check your task (1 pending)"
                : "Check your tasks (" + pendingCount + " pending)";
            body = (firstTitle != null ? "Next up: " + firstTitle : "Tap to review")
                + " · every " + intervalLabel;
        }

        Intent openIntent = new Intent(appCtx, MainActivity.class);
        openIntent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TOP);
        int piFlags = PendingIntent.FLAG_UPDATE_CURRENT;
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            piFlags |= PendingIntent.FLAG_IMMUTABLE;
        }
        PendingIntent contentIntent = PendingIntent.getActivity(appCtx, 0, openIntent, piFlags);

        Notification.Builder builder;
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            builder = new Notification.Builder(appCtx, CHANNEL_ID);
        } else {
            builder = new Notification.Builder(appCtx);
            builder.setPriority(Notification.PRIORITY_HIGH);
            builder.setDefaults(Notification.DEFAULT_ALL);
        }

        builder.setSmallIcon(R.drawable.ic_stat_notify)
            .setContentTitle(title)
            .setContentText(body)
            .setContentIntent(contentIntent)
            .setAutoCancel(true);

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP) {
            builder.setColor(0xFFEB5324);
        }

        nm.notify(NOTIFICATION_ID, builder.build());
    }

    private static PendingIntent buildAlarmPendingIntent(Context context) {
        Intent intent = new Intent(context, ReminderReceiver.class);
        int flags = PendingIntent.FLAG_UPDATE_CURRENT;
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            flags |= PendingIntent.FLAG_IMMUTABLE;
        }
        return PendingIntent.getBroadcast(context, ALARM_REQUEST_CODE, intent, flags);
    }

    private static void ensureChannel(NotificationManager nm) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            NotificationChannel existing = nm.getNotificationChannel(CHANNEL_ID);
            if (existing == null) {
                NotificationChannel channel = new NotificationChannel(
                    CHANNEL_ID,
                    "Task Check Reminders",
                    NotificationManager.IMPORTANCE_HIGH
                );
                channel.setDescription("Periodic reminders to check pending tasks");
                channel.enableLights(true);
                channel.setLightColor(0xFFEB5324);
                nm.createNotificationChannel(channel);
            }
        }
    }
}

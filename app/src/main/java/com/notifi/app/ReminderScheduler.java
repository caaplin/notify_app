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
    static final String ACTION_MARK_DONE = "com.notifi.app.ACTION_MARK_DONE";
    static final String ACTION_SNOOZE_10M = "com.notifi.app.ACTION_SNOOZE_10M";
    static final String EXTRA_TASK_ID = "task_id";

    private static final String CHANNEL_ID = "notifi_reminders";
    private static final int ALARM_REQUEST_CODE = 1001;
    private static final int NOTIFICATION_ID = 2001;

    private ReminderScheduler() {}

    public static void scheduleOrCancel(Context context) {
        Context appCtx = context.getApplicationContext();
        Prefs.setSnoozeLabel(appCtx, "");
        scheduleAfterMinutes(appCtx, Prefs.getIntervalMinutes(appCtx));
    }

    public static void snooze(Context context, int minutes) {
        Context appCtx = context.getApplicationContext();
        Prefs.setSnoozeLabel(appCtx, "+" + minutes + "M SNOOZE");
        scheduleAfterMinutes(appCtx, minutes);
    }

    private static void scheduleAfterMinutes(Context appCtx, int minutes) {
        AlarmManager am = (AlarmManager) appCtx.getSystemService(Context.ALARM_SERVICE);
        if (am == null) return;

        PendingIntent pi = buildAlarmPendingIntent(appCtx);
        am.cancel(pi);

        if (!Prefs.isNotifyEnabled(appCtx) || TaskDbHelper.getInstance(appCtx).getPendingCount() <= 0) {
            return;
        }

        long triggerAt = System.currentTimeMillis() + minutes * 60_000L;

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

    public static void cancelNotification(Context context) {
        NotificationManager nm = (NotificationManager) context.getApplicationContext()
            .getSystemService(Context.NOTIFICATION_SERVICE);
        if (nm != null) {
            nm.cancel(NOTIFICATION_ID);
        }
    }

    public static void showNotification(Context context, boolean isTest) {
        Context appCtx = context.getApplicationContext();
        NotificationManager nm = (NotificationManager) appCtx.getSystemService(Context.NOTIFICATION_SERVICE);
        if (nm == null) return;

        ensureChannel(nm);

        TaskDbHelper db = TaskDbHelper.getInstance(appCtx);
        int pendingCount = db.getPendingCount();
        TaskItem firstTask = db.getFirstPendingTask();
        String intervalLabel = Prefs.formatInterval(Prefs.getIntervalMinutes(appCtx));

        String title;
        String body;
        if (!Prefs.isNotifyEnabled(appCtx) && isTest) {
            title = "NOTIFICATIONS OFF";
            body = "OPEN $ TO TURN REMINDERS BACK ON.";
        } else if (pendingCount <= 0 || firstTask == null) {
            if (!isTest) return;
            title = "NO TASKS FOR TODAY :)";
            body = "AUTO-PAUSED UNTIL NEXT CUE.";
        } else {
            title = pendingCount == 1
                ? "REMEMBER: " + firstTask.title
                : "CHECK " + pendingCount + " CUES // " + firstTask.title;
            body = "REPEATS EVERY " + intervalLabel + " UNTIL CHECKED.";
        }

        int piFlags = PendingIntent.FLAG_UPDATE_CURRENT;
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            piFlags |= PendingIntent.FLAG_IMMUTABLE;
        }

        Intent openIntent = new Intent(appCtx, MainActivity.class);
        openIntent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TOP);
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
            builder.setColor(0xFF000000);
        }

        if (Prefs.isNotifyEnabled(appCtx) && pendingCount > 0 && firstTask != null) {
            Intent doneIntent = new Intent(appCtx, ReminderReceiver.class);
            doneIntent.setAction(ACTION_MARK_DONE);
            doneIntent.putExtra(EXTRA_TASK_ID, firstTask.id);
            PendingIntent donePi = PendingIntent.getBroadcast(appCtx, 1002, doneIntent, piFlags);

            Intent snoozeIntent = new Intent(appCtx, ReminderReceiver.class);
            snoozeIntent.setAction(ACTION_SNOOZE_10M);
            PendingIntent snoozePi = PendingIntent.getBroadcast(appCtx, 1003, snoozeIntent, piFlags);

            builder.addAction(R.drawable.ic_stat_notify, "MARK DONE", donePi);
            builder.addAction(R.drawable.ic_stat_notify, "SNOOZE +10M", snoozePi);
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
            if (nm.getNotificationChannel(CHANNEL_ID) == null) {
                NotificationChannel channel = new NotificationChannel(
                    CHANNEL_ID,
                    "Memory Cue Reminders",
                    NotificationManager.IMPORTANCE_HIGH
                );
                channel.setDescription("Periodic reminders for pending memory cues");
                nm.createNotificationChannel(channel);
            }
        }
    }
}

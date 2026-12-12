package com.notifi.app;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;

public final class ReminderReceiver extends BroadcastReceiver {
    @Override
    public void onReceive(Context context, Intent intent) {
        String action = intent != null ? intent.getAction() : null;
        if (ReminderScheduler.ACTION_MARK_DONE.equals(action)) {
            long id = intent.getLongExtra(ReminderScheduler.EXTRA_TASK_ID, -1L);
            if (id > 0) {
                TaskDbHelper.getInstance(context).setDone(id, true);
            }
            ReminderScheduler.cancelNotification(context);
            ReminderScheduler.scheduleOrCancel(context);
            return;
        }
        if (ReminderScheduler.ACTION_SNOOZE_10M.equals(action)) {
            ReminderScheduler.cancelNotification(context);
            ReminderScheduler.snooze(context, 10);
            return;
        }

        ReminderScheduler.showNotification(context, false);
        ReminderScheduler.scheduleOrCancel(context);
    }
}

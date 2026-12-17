package io.github.entropy63.medreminder.reminders;

import android.app.PendingIntent;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;

import io.github.entropy63.medreminder.data.AppDatabase;
import io.github.entropy63.medreminder.data.DoseLog;

/** Handles the Taken / Snooze / Skip buttons on a reminder notification. */
public class DoseActionReceiver extends BroadcastReceiver {
    public static final String ACTION_TAKEN = "io.github.entropy63.medreminder.TAKEN";
    public static final String ACTION_SKIP = "io.github.entropy63.medreminder.SKIP";
    public static final String ACTION_SNOOZE = "io.github.entropy63.medreminder.SNOOZE";

    static PendingIntent pending(Context context, String action, long medId, long scheduledAt) {
        Intent i = new Intent(context, DoseActionReceiver.class)
                .setAction(action)
                .putExtra(ReminderScheduler.EXTRA_MED_ID, medId)
                .putExtra(ReminderScheduler.EXTRA_SCHEDULED_AT, scheduledAt);
        return PendingIntent.getBroadcast(context, ReminderScheduler.requestCode(medId, scheduledAt), i,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
    }

    @Override
    public void onReceive(Context context, Intent intent) {
        String action = intent.getAction();
        long medId = intent.getLongExtra(ReminderScheduler.EXTRA_MED_ID, -1);
        long scheduledAt = intent.getLongExtra(ReminderScheduler.EXTRA_SCHEDULED_AT, 0);
        if (action == null || medId < 0) return;

        Context app = context.getApplicationContext();
        NotificationHelper.cancel(app, medId, scheduledAt);

        if (ACTION_SNOOZE.equals(action)) {
            ReminderScheduler.scheduleSnooze(app, medId, scheduledAt);
            return;
        }

        String status = ACTION_TAKEN.equals(action) ? DoseLog.TAKEN : DoseLog.SKIPPED;
        PendingResult result = goAsync();
        AppDatabase.IO.execute(() -> {
            try {
                logDose(app, medId, scheduledAt, status);
            } finally {
                result.finish();
            }
        });
    }

    /** Records a dose and clears any pending reminder for it. Call on a background thread. */
    public static void logDose(Context context, long medId, long scheduledAt, String status) {
        DoseLog log = new DoseLog();
        log.medicationId = medId;
        log.scheduledAt = scheduledAt;
        log.loggedAt = System.currentTimeMillis();
        log.status = status;
        AppDatabase.get(context).dao().upsertLog(log);
        ReminderScheduler.cancelSnooze(context, medId, scheduledAt);
        NotificationHelper.cancel(context, medId, scheduledAt);
    }
}

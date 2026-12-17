package io.github.entropy63.medreminder.reminders;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;

import io.github.entropy63.medreminder.data.AppDatabase;
import io.github.entropy63.medreminder.data.Medication;
import io.github.entropy63.medreminder.data.MedicationDao;
import io.github.entropy63.medreminder.util.TimeUtils;

/** Fires at a dose time: shows the reminder and schedules the next one. */
public class ReminderReceiver extends BroadcastReceiver {
    @Override
    public void onReceive(Context context, Intent intent) {
        long medId = intent.getLongExtra(ReminderScheduler.EXTRA_MED_ID, -1);
        int minute = intent.getIntExtra(ReminderScheduler.EXTRA_MINUTE, -1);
        long scheduledAt = intent.getLongExtra(ReminderScheduler.EXTRA_SCHEDULED_AT, 0);
        boolean isSnooze = intent.getBooleanExtra(ReminderScheduler.EXTRA_IS_SNOOZE, false);
        if (medId < 0) return;

        Context app = context.getApplicationContext();
        PendingResult result = goAsync();
        AppDatabase.IO.execute(() -> {
            try {
                MedicationDao dao = AppDatabase.get(app).dao();
                Medication med = dao.getById(medId);
                if (med == null || !med.active) return;

                if (!isSnooze && minute >= 0) {
                    // Chain the next daily alarm first, so a failure below never stops reminders.
                    long next = TimeUtils.nextOccurrence(
                            Math.max(System.currentTimeMillis(), scheduledAt), minute);
                    if (med.getTimeList().contains(minute)) {
                        ReminderScheduler.scheduleDaily(app, medId, minute, next);
                    }
                }

                // Don't nag if the dose was already marked from the app.
                if (dao.getLog(medId, scheduledAt) == null) {
                    NotificationHelper.showDoseReminder(app, med, scheduledAt);
                }
            } finally {
                result.finish();
            }
        });
    }
}

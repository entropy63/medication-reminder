package io.github.entropy63.medreminder.reminders;

import android.app.AlarmManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.os.Build;

import java.util.List;

import io.github.entropy63.medreminder.data.AppDatabase;
import io.github.entropy63.medreminder.data.Medication;
import io.github.entropy63.medreminder.ui.MainActivity;
import io.github.entropy63.medreminder.util.TimeUtils;

/**
 * Schedules one alarm per medication per reminder time. Each alarm fires once, shows the
 * notification and then schedules the next day's alarm, so drift never builds up.
 */
public final class ReminderScheduler {
    public static final String EXTRA_MED_ID = "med_id";
    public static final String EXTRA_MINUTE = "minute_of_day";
    public static final String EXTRA_SCHEDULED_AT = "scheduled_at";
    public static final String EXTRA_IS_SNOOZE = "is_snooze";

    public static final long SNOOZE_MILLIS = 10 * 60 * 1000L;

    private ReminderScheduler() {}

    /** Stable request code for the daily alarm of one medication at one time of day. */
    static int dailyCode(long medId, int minuteOfDay) {
        return (int) (medId * 1440 + minuteOfDay);
    }

    /** Request code for a single dose occurrence (snooze alarms and notification ids). */
    public static int requestCode(long medId, long scheduledAt) {
        return (int) (31 * medId + scheduledAt / 60000L) | 0x40000000;
    }

    public static void scheduleMedication(Context context, Medication med) {
        if (!med.active) return;
        long now = System.currentTimeMillis();
        for (int minute : med.getTimeList()) {
            scheduleDaily(context, med.id, minute, TimeUtils.nextOccurrence(now, minute));
        }
    }

    public static void cancelMedication(Context context, long medId, List<Integer> minutes) {
        AlarmManager am = context.getSystemService(AlarmManager.class);
        for (int minute : minutes) {
            PendingIntent pi = PendingIntent.getBroadcast(context, dailyCode(medId, minute),
                    new Intent(context, ReminderReceiver.class),
                    PendingIntent.FLAG_NO_CREATE | PendingIntent.FLAG_IMMUTABLE);
            if (pi != null) {
                am.cancel(pi);
                pi.cancel();
            }
        }
    }

    static void scheduleDaily(Context context, long medId, int minute, long triggerAt) {
        Intent i = new Intent(context, ReminderReceiver.class)
                .putExtra(EXTRA_MED_ID, medId)
                .putExtra(EXTRA_MINUTE, minute)
                .putExtra(EXTRA_SCHEDULED_AT, triggerAt);
        PendingIntent pi = PendingIntent.getBroadcast(context, dailyCode(medId, minute), i,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
        setAlarm(context, triggerAt, pi);
    }

    public static void scheduleSnooze(Context context, long medId, long scheduledAt) {
        Intent i = new Intent(context, ReminderReceiver.class)
                .putExtra(EXTRA_MED_ID, medId)
                .putExtra(EXTRA_SCHEDULED_AT, scheduledAt)
                .putExtra(EXTRA_IS_SNOOZE, true);
        PendingIntent pi = PendingIntent.getBroadcast(context, requestCode(medId, scheduledAt), i,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
        setAlarm(context, System.currentTimeMillis() + SNOOZE_MILLIS, pi);
    }

    public static void cancelSnooze(Context context, long medId, long scheduledAt) {
        PendingIntent pi = PendingIntent.getBroadcast(context, requestCode(medId, scheduledAt),
                new Intent(context, ReminderReceiver.class),
                PendingIntent.FLAG_NO_CREATE | PendingIntent.FLAG_IMMUTABLE);
        if (pi != null) {
            context.getSystemService(AlarmManager.class).cancel(pi);
            pi.cancel();
        }
    }

    private static void setAlarm(Context context, long triggerAt, PendingIntent pi) {
        AlarmManager am = context.getSystemService(AlarmManager.class);
        boolean exactAllowed = Build.VERSION.SDK_INT < 31 || am.canScheduleExactAlarms();
        if (exactAllowed) {
            // Alarm-clock alarms are exempt from Doze and battery restrictions: the most
            // reliable option for time-critical reminders.
            PendingIntent show = PendingIntent.getActivity(context, 0,
                    new Intent(context, MainActivity.class), PendingIntent.FLAG_IMMUTABLE);
            am.setAlarmClock(new AlarmManager.AlarmClockInfo(triggerAt, show), pi);
        } else {
            am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAt, pi);
        }
    }

    /** Re-creates every alarm, for example after a reboot or a time zone change. */
    public static void rescheduleAll(Context context) {
        List<Medication> meds = AppDatabase.get(context).dao().getActive();
        for (Medication med : meds) {
            scheduleMedication(context, med);
        }
    }

    public static void rescheduleAllAsync(Context context) {
        Context app = context.getApplicationContext();
        AppDatabase.IO.execute(() -> rescheduleAll(app));
    }
}

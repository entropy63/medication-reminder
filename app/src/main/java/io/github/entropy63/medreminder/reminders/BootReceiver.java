package io.github.entropy63.medreminder.reminders;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;

import io.github.entropy63.medreminder.data.AppDatabase;

/** Alarms are cleared on reboot and can shift on time changes, so rebuild them. */
public class BootReceiver extends BroadcastReceiver {
    @Override
    public void onReceive(Context context, Intent intent) {
        Context app = context.getApplicationContext();
        PendingResult result = goAsync();
        AppDatabase.IO.execute(() -> {
            try {
                ReminderScheduler.rescheduleAll(app);
            } finally {
                result.finish();
            }
        });
    }
}

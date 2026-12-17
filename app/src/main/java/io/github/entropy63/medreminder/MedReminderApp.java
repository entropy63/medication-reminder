package io.github.entropy63.medreminder;

import android.app.Application;

import io.github.entropy63.medreminder.reminders.NotificationHelper;
import io.github.entropy63.medreminder.reminders.ReminderScheduler;

public class MedReminderApp extends Application {
    @Override
    public void onCreate() {
        super.onCreate();
        NotificationHelper.createChannel(this);
        // Make sure alarms exist even if the app was force-stopped or updated.
        ReminderScheduler.rescheduleAllAsync(this);
    }
}

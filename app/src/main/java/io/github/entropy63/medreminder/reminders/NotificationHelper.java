package io.github.entropy63.medreminder.reminders;

import android.Manifest;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.media.AudioAttributes;
import android.media.RingtoneManager;
import android.os.Build;

import androidx.core.app.NotificationCompat;
import androidx.core.app.NotificationManagerCompat;
import androidx.core.content.ContextCompat;

import java.text.DateFormat;
import java.util.Date;

import io.github.entropy63.medreminder.R;
import io.github.entropy63.medreminder.data.Medication;
import io.github.entropy63.medreminder.ui.MainActivity;

public final class NotificationHelper {
    public static final String CHANNEL_ID = "dose_reminders";

    private NotificationHelper() {}

    public static void createChannel(Context context) {
        NotificationChannel channel = new NotificationChannel(CHANNEL_ID,
                context.getString(R.string.channel_name), NotificationManager.IMPORTANCE_HIGH);
        channel.setDescription(context.getString(R.string.channel_description));
        channel.enableVibration(true);
        channel.setSound(RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION),
                new AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_NOTIFICATION_EVENT)
                        .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                        .build());
        context.getSystemService(NotificationManager.class).createNotificationChannel(channel);
    }

    public static boolean canPost(Context context) {
        if (Build.VERSION.SDK_INT >= 33 && ContextCompat.checkSelfPermission(context,
                Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) {
            return false;
        }
        return NotificationManagerCompat.from(context).areNotificationsEnabled();
    }

    public static void showDoseReminder(Context context, Medication med, long scheduledAt) {
        if (!canPost(context)) return;
        int id = ReminderScheduler.requestCode(med.id, scheduledAt);

        PendingIntent open = PendingIntent.getActivity(context, id,
                new Intent(context, MainActivity.class)
                        .setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TOP),
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);

        String time = DateFormat.getTimeInstance(DateFormat.SHORT).format(new Date(scheduledAt));
        String title = context.getString(R.string.notif_title, med.name);
        String text = context.getString(R.string.notif_text, med.getDoseLabel(), time);
        if (!med.notes.isEmpty()) text = text + "\n" + med.notes;

        NotificationCompat.Builder b = new NotificationCompat.Builder(context, CHANNEL_ID)
                .setSmallIcon(R.drawable.ic_pill)
                .setContentTitle(title)
                .setContentText(text)
                .setStyle(new NotificationCompat.BigTextStyle().bigText(text))
                .setPriority(NotificationCompat.PRIORITY_HIGH)
                .setCategory(NotificationCompat.CATEGORY_REMINDER)
                .setContentIntent(open)
                .setAutoCancel(true)
                .setOnlyAlertOnce(false)
                .addAction(R.drawable.ic_check, context.getString(R.string.action_taken),
                        DoseActionReceiver.pending(context, DoseActionReceiver.ACTION_TAKEN, med.id, scheduledAt))
                .addAction(R.drawable.ic_snooze, context.getString(R.string.action_snooze),
                        DoseActionReceiver.pending(context, DoseActionReceiver.ACTION_SNOOZE, med.id, scheduledAt))
                .addAction(R.drawable.ic_close, context.getString(R.string.action_skip),
                        DoseActionReceiver.pending(context, DoseActionReceiver.ACTION_SKIP, med.id, scheduledAt));

        try {
            NotificationManagerCompat.from(context).notify(id, b.build());
        } catch (SecurityException ignored) {
            // Permission revoked between the check and the call.
        }
    }

    public static void cancel(Context context, long medicationId, long scheduledAt) {
        NotificationManagerCompat.from(context)
                .cancel(ReminderScheduler.requestCode(medicationId, scheduledAt));
    }
}

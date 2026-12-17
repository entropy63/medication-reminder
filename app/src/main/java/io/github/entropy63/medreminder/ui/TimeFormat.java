package io.github.entropy63.medreminder.ui;

import android.content.Context;

import java.util.Date;

import io.github.entropy63.medreminder.util.TimeUtils;

/** Formats a time of day in the user's 12h/24h preference. */
final class TimeFormat {
    private TimeFormat() {}

    static String format(Context context, int minuteOfDay) {
        long at = TimeUtils.atMinuteOfDay(System.currentTimeMillis(), minuteOfDay);
        return android.text.format.DateFormat.getTimeFormat(context).format(new Date(at));
    }
}

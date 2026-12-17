package io.github.entropy63.medreminder.util;

import java.util.ArrayList;
import java.util.Calendar;
import java.util.Collections;
import java.util.List;
import java.util.Locale;
import java.util.TreeSet;

/** Pure time helpers, kept free of Android classes so they can be unit tested. */
public final class TimeUtils {
    private TimeUtils() {}

    /** Parses "480,1200" into sorted, de-duplicated minutes after midnight. Ignores bad entries. */
    public static List<Integer> parseTimes(String csv) {
        TreeSet<Integer> set = new TreeSet<>();
        if (csv != null) {
            for (String part : csv.split(",")) {
                String s = part.trim();
                if (s.isEmpty()) continue;
                try {
                    int m = Integer.parseInt(s);
                    if (m >= 0 && m < 24 * 60) set.add(m);
                } catch (NumberFormatException ignored) {
                    // skip invalid entry
                }
            }
        }
        return new ArrayList<>(set);
    }

    public static String joinTimes(List<Integer> minutes) {
        List<Integer> sorted = new ArrayList<>(new TreeSet<>(minutes));
        StringBuilder sb = new StringBuilder();
        for (int m : sorted) {
            if (sb.length() > 0) sb.append(',');
            sb.append(m);
        }
        return sb.toString();
    }

    /** Epoch millis for the given minute-of-day on the same calendar day as {@code dayMillis}. */
    public static long atMinuteOfDay(long dayMillis, int minuteOfDay) {
        Calendar c = Calendar.getInstance();
        c.setTimeInMillis(dayMillis);
        c.set(Calendar.HOUR_OF_DAY, minuteOfDay / 60);
        c.set(Calendar.MINUTE, minuteOfDay % 60);
        c.set(Calendar.SECOND, 0);
        c.set(Calendar.MILLISECOND, 0);
        return c.getTimeInMillis();
    }

    /** The next time strictly after {@code now} that falls on {@code minuteOfDay}. */
    public static long nextOccurrence(long now, int minuteOfDay) {
        long today = atMinuteOfDay(now, minuteOfDay);
        if (today > now) return today;
        Calendar c = Calendar.getInstance();
        c.setTimeInMillis(today);
        c.add(Calendar.DAY_OF_MONTH, 1); // handles daylight-saving changes correctly
        return atMinuteOfDay(c.getTimeInMillis(), minuteOfDay);
    }

    public static long startOfDay(long millis) {
        return atMinuteOfDay(millis, 0);
    }

    public static long startOfNextDay(long millis) {
        Calendar c = Calendar.getInstance();
        c.setTimeInMillis(startOfDay(millis));
        c.add(Calendar.DAY_OF_MONTH, 1);
        return c.getTimeInMillis();
    }

    /** Formats minutes after midnight as 24-hour "HH:mm" (used as a fallback and in tests). */
    public static String format24h(int minuteOfDay) {
        return String.format(Locale.US, "%02d:%02d", minuteOfDay / 60, minuteOfDay % 60);
    }

    public static List<Integer> sortedCopy(List<Integer> in) {
        List<Integer> out = new ArrayList<>(in);
        Collections.sort(out);
        return out;
    }
}

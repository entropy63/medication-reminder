package io.github.entropy63.medreminder;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import org.junit.After;
import org.junit.Before;
import org.junit.Test;

import java.util.Arrays;
import java.util.Calendar;
import java.util.List;
import java.util.TimeZone;

import io.github.entropy63.medreminder.util.TimeUtils;

public class TimeUtilsTest {
    private TimeZone original;

    @Before
    public void setUp() {
        original = TimeZone.getDefault();
        TimeZone.setDefault(TimeZone.getTimeZone("America/New_York"));
    }

    @After
    public void tearDown() {
        TimeZone.setDefault(original);
    }

    private static long at(int y, int mon, int d, int h, int min) {
        Calendar c = Calendar.getInstance();
        c.clear();
        c.set(y, mon - 1, d, h, min, 0);
        return c.getTimeInMillis();
    }

    @Test
    public void parseTimes_sortsDedupesAndSkipsInvalid() {
        assertEquals(Arrays.asList(480, 1200), TimeUtils.parseTimes("1200, 480,abc,,480,9999,-5"));
        assertTrue(TimeUtils.parseTimes("").isEmpty());
        assertTrue(TimeUtils.parseTimes(null).isEmpty());
    }

    @Test
    public void joinTimes_roundTrips() {
        List<Integer> times = Arrays.asList(1200, 480, 480);
        assertEquals("480,1200", TimeUtils.joinTimes(times));
        assertEquals(Arrays.asList(480, 1200), TimeUtils.parseTimes(TimeUtils.joinTimes(times)));
    }

    @Test
    public void nextOccurrence_laterToday() {
        long now = at(2026, 6, 10, 7, 30);
        assertEquals(at(2026, 6, 10, 8, 0), TimeUtils.nextOccurrence(now, 8 * 60));
    }

    @Test
    public void nextOccurrence_exactlyNowGoesToTomorrow() {
        long now = at(2026, 6, 10, 8, 0);
        assertEquals(at(2026, 6, 11, 8, 0), TimeUtils.nextOccurrence(now, 8 * 60));
    }

    @Test
    public void nextOccurrence_alreadyPassedGoesToTomorrow() {
        long now = at(2026, 12, 31, 22, 0);
        assertEquals(at(2027, 1, 1, 8, 0), TimeUtils.nextOccurrence(now, 8 * 60));
    }

    @Test
    public void nextOccurrence_keepsWallClockTimeAcrossDaylightSaving() {
        // US clocks spring forward on 8 March 2026: still 8:00 local time, only 23 hours later.
        long now = at(2026, 3, 7, 9, 0);
        long next = TimeUtils.nextOccurrence(now, 8 * 60);
        assertEquals(at(2026, 3, 8, 8, 0), next);
        Calendar c = Calendar.getInstance();
        c.setTimeInMillis(next);
        assertEquals(8, c.get(Calendar.HOUR_OF_DAY));
    }

    @Test
    public void dayBounds() {
        long now = at(2026, 6, 10, 15, 45);
        assertEquals(at(2026, 6, 10, 0, 0), TimeUtils.startOfDay(now));
        assertEquals(at(2026, 6, 11, 0, 0), TimeUtils.startOfNextDay(now));
    }

    @Test
    public void format24h() {
        assertEquals("08:05", TimeUtils.format24h(485));
        assertEquals("23:59", TimeUtils.format24h(1439));
    }
}

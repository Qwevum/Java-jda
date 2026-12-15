package Qwevum.television.util;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class TimeFormatTest {

    @Test
    void formatsShortTracks() {
        assertEquals("00:03:25", TimeFormat.format(205_000));
    }

    @Test
    void wrapsMinutesAfterAnHour() {
        // 1h 5m 7s used to show as 01:65:07
        assertEquals("01:05:07", TimeFormat.format(3_907_000));
    }

    @Test
    void humanFormatSkipsEmptyUnits() {
        assertEquals("45s", TimeFormat.human(45_000));
        assertEquals("3m 3s", TimeFormat.human(183_000));
        assertEquals("1h 5m 7s", TimeFormat.human(3_907_000));
    }

    @Test
    void parsesSecondsMinutesAndHours() {
        assertEquals(90_000, TimeFormat.parse("90"));
        assertEquals(90_000, TimeFormat.parse("1:30"));
        assertEquals(3_723_000, TimeFormat.parse("1:02:03"));
        assertEquals(0, TimeFormat.parse("0:00"));
    }

    @Test
    void rejectsInvalidTimes() {
        assertEquals(-1, TimeFormat.parse(null));
        assertEquals(-1, TimeFormat.parse(""));
        assertEquals(-1, TimeFormat.parse("abc"));
        assertEquals(-1, TimeFormat.parse("1:75"));
        assertEquals(-1, TimeFormat.parse("1:2:3:4"));
        assertEquals(-1, TimeFormat.parse("-5"));
        assertEquals(-1, TimeFormat.parse("1:"));
    }
}

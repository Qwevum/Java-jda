package Qwevum.television.music.lavaplayer;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class TrackRangeTest {
    private static final List<Integer> SONGS = List.of(1, 2, 3, 4, 5, 6, 7, 8, 9, 10);

    @Test
    void readsARange() {
        assertEquals(new TrackRange(13, 30), TrackRange.parse("13-30"));
        assertEquals(new TrackRange(13, 30), TrackRange.parse("13 - 30"));
    }

    @Test
    void aSingleNumberMeansFromThereOn() {
        assertEquals(new TrackRange(5, Integer.MAX_VALUE), TrackRange.parse("5"));
    }

    @Test
    void rejectsNonsense() {
        assertNull(TrackRange.parse("0"));
        assertNull(TrackRange.parse("30-13"));
        assertNull(TrackRange.parse("songs"));
        assertNull(TrackRange.parse("5-"));
    }

    @Test
    void picksTheSongs() {
        assertEquals(List.of(3, 4, 5), TrackRange.parse("3-5").apply(SONGS));
        assertEquals(List.of(8, 9, 10), TrackRange.parse("8").apply(SONGS));
        assertEquals(List.of(9, 10), TrackRange.parse("9-50").apply(SONGS));
        assertTrue(TrackRange.parse("11-20").apply(SONGS).isEmpty());
    }
}

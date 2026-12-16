package Qwevum.television.music.lavaplayer;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

class SkipToOrderTest {
    private static final List<String> QUEUE = List.of("a", "b", "c", "d");

    @Test
    void dropsTheSkippedSongs() {
        assertEquals(List.of("c", "d"), TrackScheduler.reorderForSkip(QUEUE, 3, null, false));
    }

    @Test
    void whileLoopingSkippedSongsGoToTheBack() {
        assertEquals(List.of("c", "d", "now", "a", "b"), TrackScheduler.reorderForSkip(QUEUE, 3, "now", true));
    }

    @Test
    void skippingToTheFirstKeepsTheOrder() {
        assertEquals(QUEUE, TrackScheduler.reorderForSkip(QUEUE, 1, null, false));
    }
}

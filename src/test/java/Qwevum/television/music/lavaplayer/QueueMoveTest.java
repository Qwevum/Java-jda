package Qwevum.television.music.lavaplayer;

import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class QueueMoveTest {

    private static List<String> queue() {
        return new ArrayList<>(List.of("a", "b", "c", "d", "e"));
    }

    @Test
    void movesToTheFront() {
        final List<String> items = queue();

        assertTrue(TrackScheduler.moveItem(items, 4, 0));
        assertEquals(List.of("e", "a", "b", "c", "d"), items);
    }

    @Test
    void movesLaterInTheQueue() {
        final List<String> items = queue();

        assertTrue(TrackScheduler.moveItem(items, 0, 2));
        assertEquals(List.of("b", "c", "a", "d", "e"), items);
    }

    @Test
    void clampsATargetPastTheEnd() {
        final List<String> items = queue();

        assertTrue(TrackScheduler.moveItem(items, 1, 99));
        assertEquals(List.of("a", "c", "d", "e", "b"), items);
    }

    @Test
    void refusesAPositionThatIsNotQueued() {
        final List<String> items = queue();

        assertFalse(TrackScheduler.moveItem(items, 5, 0));
        assertFalse(TrackScheduler.moveItem(items, -1, 0));
        assertEquals(queue(), items);
    }
}

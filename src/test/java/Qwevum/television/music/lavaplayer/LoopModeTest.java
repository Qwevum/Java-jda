package Qwevum.television.music.lavaplayer;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

class LoopModeTest {

    @Test
    void theButtonCyclesOffSongQueue() {
        assertEquals(LoopMode.SONG, LoopMode.OFF.next());
        assertEquals(LoopMode.QUEUE, LoopMode.SONG.next());
        assertEquals(LoopMode.OFF, LoopMode.QUEUE.next());
    }

    @Test
    void readsTheWordsPeopleUse() {
        assertEquals(LoopMode.OFF, LoopMode.parse("off"));
        assertEquals(LoopMode.SONG, LoopMode.parse("Track"));
        assertEquals(LoopMode.QUEUE, LoopMode.parse("ALL"));
        assertEquals(LoopMode.QUEUE, LoopMode.parse(LoopMode.QUEUE.name()));
        assertNull(LoopMode.parse("sometimes"));
    }
}

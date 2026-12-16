package Qwevum.television.music;

import Qwevum.television.music.lavaplayer.TrackRange;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

class PlayCommandSplitTest {
    private static final String LINK = "https://youtube.com/playlist?list=abc";

    @Test
    void aRangeAfterALinkIsSplitOff() {
        final PlayCommand.Request request = PlayCommand.split(List.of(LINK, "13-30"));

        assertEquals(List.of(LINK), request.words());
        assertEquals(new TrackRange(13, 30), request.range());
    }

    @Test
    void searchesKeepTheirNumbers() {
        final PlayCommand.Request request = PlayCommand.split(List.of("blink", "182"));

        assertEquals(List.of("blink", "182"), request.words());
        assertNull(request.range());
    }

    @Test
    void wordsAfterALinkAreNotARange() {
        assertNull(PlayCommand.split(List.of(LINK, "please")).range());
    }
}

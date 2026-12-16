package Qwevum.television.music.lyrics;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class LyricsTest {

    private static Lyrics lyrics(String text) {
        return new Lyrics("Song", "Artist", text, false);
    }

    @Test
    void syncedLyricsLoseTheirTimestamps() {
        assertEquals("First line\nSecond line", Lyrics.fromSynced("[00:12.34] First line\n[00:15.00] Second line"));
    }

    @Test
    void shortLyricsAreOnePage() {
        assertEquals(List.of("one\n\ntwo"), lyrics("one\n\ntwo").pages(100));
    }

    @Test
    void pagesBreakBetweenVerses() {
        final String verse = "x".repeat(30);
        final List<String> pages = lyrics(verse + "\n\n" + verse + "\n\n" + verse).pages(70);

        assertEquals(List.of(verse + "\n\n" + verse, verse), pages);
    }

    @Test
    void noPageIsTooLong() {
        final String text = ("a line of the song\n".repeat(200) + "\n").repeat(3) + "z".repeat(500);

        for (String page : lyrics(text).pages(100)) {
            assertTrue(page.length() <= 100, page.length() + " characters");
        }
    }
}

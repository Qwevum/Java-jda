package Qwevum.television.music.lyrics;

import net.dv8tion.jda.api.utils.data.DataArray;
import net.dv8tion.jda.api.utils.data.DataObject;
import org.junit.jupiter.api.Test;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class LyricsClientTest {

    @Test
    void prefersTheResultWithTheSameLength() {
        final DataArray results = DataArray.fromJson("""
                [{"trackName":"Live","artistName":"A","duration":300,"plainLyrics":"live version"},
                 {"trackName":"Studio","artistName":"A","duration":212.0,"plainLyrics":"studio version"}]""");

        assertEquals("studio version", LyricsClient.pick(results, 213).orElseThrow().text());
    }

    @Test
    void fallsBackToTheFirstWithLyrics() {
        final DataArray results = DataArray.fromJson("""
                [{"trackName":"Empty","duration":10,"plainLyrics":null},
                 {"trackName":"Song","duration":300,"plainLyrics":"words"}]""");

        assertEquals("words", LyricsClient.pick(results, 100).orElseThrow().text());
    }

    @Test
    void usesSyncedLyricsWhenThereAreNoPlainOnes() {
        final Optional<Lyrics> lyrics = LyricsClient.toLyrics(DataObject.fromJson(
                "{\"trackName\":\"S\",\"artistName\":\"A\",\"plainLyrics\":\"\",\"syncedLyrics\":\"[00:01.00] hi\"}"));

        assertEquals("hi", lyrics.orElseThrow().text());
    }

    @Test
    void instrumentalsCount() {
        assertTrue(LyricsClient.toLyrics(DataObject.fromJson("{\"trackName\":\"S\",\"instrumental\":true}"))
                .orElseThrow().instrumental());
    }

    @Test
    void nothingWithoutLyrics() {
        assertTrue(LyricsClient.pick(DataArray.fromJson("[{\"trackName\":\"S\"}]"), 0).isEmpty());
    }
}

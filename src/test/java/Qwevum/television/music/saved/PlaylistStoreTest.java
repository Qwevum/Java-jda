package Qwevum.television.music.saved;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Path;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class PlaylistStoreTest {
    private static final long SERVER = 111L;
    private static final SavedTrack SONG = new SavedTrack("QAAA", "https://youtu.be/x", "Song", "Artist", 1000, 42L);
    private static final SavedTrack AUTOPLAY_SONG = new SavedTrack(null, "https://youtu.be/y", "Other", "Band", 2000, null);

    @TempDir
    Path dir;

    @Test
    void savedTracksSurviveJson() {
        assertEquals(SONG, SavedTrack.fromJson(SONG.toJson()));
        assertEquals(AUTOPLAY_SONG, SavedTrack.fromJson(AUTOPLAY_SONG.toJson()));
    }

    @Test
    void playlistsSurviveARestart() throws Exception {
        final Path file = dir.resolve("playlists.json");
        final PlaylistStore store = PlaylistStore.load(file);

        store.put(SERVER, new PlaylistStore.Playlist("Road Trip", 7L, List.of(SONG, AUTOPLAY_SONG)));

        final PlaylistStore.Playlist loaded = PlaylistStore.load(file).get(SERVER, "road trip");
        assertEquals("Road Trip", loaded.name());
        assertEquals(7L, loaded.owner());
        assertEquals(List.of(SONG, AUTOPLAY_SONG), loaded.tracks());
    }

    @Test
    void deleting() throws Exception {
        final Path file = dir.resolve("playlists.json");
        final PlaylistStore store = PlaylistStore.load(file);

        store.put(SERVER, new PlaylistStore.Playlist("Mix", 7L, List.of(SONG)));

        assertTrue(store.delete(SERVER, "MIX"));
        assertFalse(store.delete(SERVER, "mix"));
        assertTrue(PlaylistStore.load(file).list(SERVER).isEmpty());
    }

    @Test
    void namesAreChecked() {
        assertTrue(PlaylistStore.isValidName("road trip 2"));
        assertFalse(PlaylistStore.isValidName(" "));
        assertFalse(PlaylistStore.isValidName("x".repeat(33)));
        assertFalse(PlaylistStore.isValidName("@everyone"));
    }
}

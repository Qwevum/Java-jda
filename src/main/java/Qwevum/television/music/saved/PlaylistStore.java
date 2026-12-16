package Qwevum.television.music.saved;

import Qwevum.television.util.JsonFiles;
import net.dv8tion.jda.api.utils.data.DataArray;
import net.dv8tion.jda.api.utils.data.DataObject;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * Each server's saved playlists, kept in a JSON file:
 * <pre>{"guilds": {"server id": [{"name": "...", "owner": "user id", "tracks": [ ... ]}]}}</pre>
 * Names are matched without caring about upper and lower case.
 */
public final class PlaylistStore {
    private static final Logger LOGGER = LoggerFactory.getLogger(PlaylistStore.class);
    public static final int MAX_PLAYLISTS = 25;
    public static final int MAX_TRACKS = 200;
    public static final int MAX_NAME_LENGTH = 32;

    public record Playlist(String name, long owner, List<SavedTrack> tracks) {}

    private final Path file;
    private final Map<Long, Map<String, Playlist>> guilds = new HashMap<>();

    private PlaylistStore(Path file) {
        this.file = file;
    }

    public static PlaylistStore load(Path file) {
        final PlaylistStore store = new PlaylistStore(file);
        final DataObject guilds = JsonFiles.read(file).optObject("guilds").orElseGet(DataObject::empty);

        try {
            for (String guildId : guilds.keys()) {
                final DataArray playlists = guilds.getArray(guildId);
                final Map<String, Playlist> byName = new LinkedHashMap<>();

                for (int i = 0; i < playlists.length(); i++) {
                    final DataObject json = playlists.getObject(i);
                    final DataArray tracksJson = json.getArray("tracks");
                    final List<SavedTrack> tracks = new ArrayList<>();

                    for (int t = 0; t < tracksJson.length(); t++) {
                        tracks.add(SavedTrack.fromJson(tracksJson.getObject(t)));
                    }

                    final Playlist playlist = new Playlist(json.getString("name"), Long.parseLong(json.getString("owner")), tracks);
                    byName.put(key(playlist.name()), playlist);
                }

                store.guilds.put(Long.parseLong(guildId), byName);
            }
        } catch (Exception e) {
            LOGGER.error("Some saved playlists in {} couldn't be read and were skipped", file, e);
        }

        return store;
    }

    /** Whether a name is allowed: 1 to 32 characters, without characters that would break messages. */
    public static boolean isValidName(String name) {
        return !name.isBlank() && name.strip().length() <= MAX_NAME_LENGTH && !name.matches(".*[`@*_~|\\\\<>#].*");
    }

    public synchronized Playlist get(long guildId, String name) {
        return this.guilds.getOrDefault(guildId, Map.of()).get(key(name));
    }

    /** The server's playlists, sorted by name. */
    public synchronized List<Playlist> list(long guildId) {
        return this.guilds.getOrDefault(guildId, Map.of()).values().stream()
                .sorted(Comparator.comparing((Playlist playlist) -> key(playlist.name())))
                .toList();
    }

    /** Adds a playlist, or replaces one with the same name, and saves the file. */
    public synchronized void put(long guildId, Playlist playlist) throws IOException {
        this.guilds.computeIfAbsent(guildId, (id) -> new LinkedHashMap<>()).put(key(playlist.name()), playlist);
        save();
    }

    /** Removes a playlist and saves the file. Returns false if there was none by that name. */
    public synchronized boolean delete(long guildId, String name) throws IOException {
        final Map<String, Playlist> byName = this.guilds.get(guildId);

        if (byName == null || byName.remove(key(name)) == null) {
            return false;
        }

        if (byName.isEmpty()) {
            this.guilds.remove(guildId);
        }

        save();
        return true;
    }

    private void save() throws IOException {
        final DataObject guilds = DataObject.empty();

        this.guilds.forEach((guildId, byName) -> {
            final DataArray playlists = DataArray.empty();

            for (Playlist playlist : byName.values()) {
                final DataArray tracks = DataArray.empty();
                playlist.tracks().forEach((track) -> tracks.add(track.toJson()));

                playlists.add(DataObject.empty()
                        .put("name", playlist.name())
                        .put("owner", Long.toString(playlist.owner()))
                        .put("tracks", tracks));
            }

            guilds.put(Long.toString(guildId), playlists);
        });

        JsonFiles.write(this.file, DataObject.empty().put("guilds", guilds).toString());
    }

    private static String key(String name) {
        return name.strip().toLowerCase(Locale.ROOT);
    }
}

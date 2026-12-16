package Qwevum.television.music.lyrics;

import Qwevum.television.Config;
import Qwevum.television.util.Http;
import net.dv8tion.jda.api.utils.data.DataArray;
import net.dv8tion.jda.api.utils.data.DataObject;

import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.CompletableFuture;

/**
 * Looks lyrics up on LRCLIB (lrclib.net), a free lyrics database that needs no API key. LRCLIB asks every app to
 * name itself in its requests; LYRICS_CONTACT in .env adds a link or email address to that name.
 */
public final class LyricsClient {
    private static final String BASE = "https://lrclib.net/api/";
    private static final int CACHE_SIZE = 100;
    // How far a search result's length may be from the song's, in seconds, to count as the same recording
    private static final int CLOSE_DURATION = 5;

    private static final LyricsClient INSTANCE = new LyricsClient(Config.get("LYRICS_CONTACT", ""));

    private final String userAgent;
    // Several people often ask for the same song's lyrics; remember recent answers, found or not
    private final Map<String, Optional<Lyrics>> cache = new LinkedHashMap<>(16, 0.75f, true) {
        @Override
        protected boolean removeEldestEntry(Map.Entry<String, Optional<Lyrics>> eldest) {
            return size() > CACHE_SIZE;
        }
    };

    LyricsClient(String contact) {
        this.userAgent = contact.isBlank() ? "Television Discord bot" : "Television Discord bot (" + contact.strip() + ")";
    }

    public static LyricsClient getInstance() {
        return INSTANCE;
    }

    /**
     * Lyrics for a playing song. Tries LRCLIB's exact match on artist, title and length first, then searches by
     * artist and title, then by keywords.
     *
     * @param durationSeconds the song's length, or 0 if unknown (a live stream)
     */
    public CompletableFuture<Optional<Lyrics>> forSong(SongTitle song, int durationSeconds) {
        final String key = song.searchText() + "|" + durationSeconds;
        final Optional<Lyrics> cached = cached(key);

        if (cached != null) {
            return CompletableFuture.completedFuture(cached);
        }

        return exactMatch(song, durationSeconds)
                .thenCompose((found) -> found.isPresent() || song.artist().isBlank() ? done(found)
                        : search("track_name=" + encode(song.track()) + "&artist_name=" + encode(song.artist()), durationSeconds))
                .thenCompose((found) -> found.isPresent() ? done(found) : search("q=" + encode(song.searchText()), durationSeconds))
                .thenApply((found) -> remember(key, found));
    }

    /** Lyrics for whatever someone typed, like "bohemian rhapsody queen". */
    public CompletableFuture<Optional<Lyrics>> search(String query) {
        final String key = "q|" + query.strip().toLowerCase(java.util.Locale.ROOT);
        final Optional<Lyrics> cached = cached(key);

        if (cached != null) {
            return CompletableFuture.completedFuture(cached);
        }

        return search("q=" + encode(query.strip()), 0).thenApply((found) -> remember(key, found));
    }

    private CompletableFuture<Optional<Lyrics>> exactMatch(SongTitle song, int durationSeconds) {
        if (song.artist().isBlank() || song.track().isBlank()) {
            return done(Optional.empty());
        }

        String url = BASE + "get?artist_name=" + encode(song.artist()) + "&track_name=" + encode(song.track());

        // LRCLIB only accepts lengths from 1 second to an hour
        if (durationSeconds >= 1 && durationSeconds <= 3600) {
            url += "&duration=" + durationSeconds;
        }

        return Http.get(url, this.userAgent)
                .thenApply((body) -> toLyrics(DataObject.fromJson(body)))
                // 404 means no match; the searches come next
                .exceptionally((error) -> {
                    if (Http.statusOf(error) == 404) {
                        return Optional.empty();
                    }
                    throw rethrow(error);
                });
    }

    private CompletableFuture<Optional<Lyrics>> search(String query, int durationSeconds) {
        return Http.get(BASE + "search?" + query, this.userAgent)
                .thenApply((body) -> pick(DataArray.fromJson(body), durationSeconds));
    }

    /**
     * The best search result: one with lyrics whose length is within a few seconds of the song's, or else the first
     * one with lyrics. Instrumental results count, so "it's instrumental" can be shown.
     */
    static Optional<Lyrics> pick(DataArray results, int durationSeconds) {
        Optional<Lyrics> first = Optional.empty();

        for (int i = 0; i < results.length(); i++) {
            final DataObject result = results.getObject(i);
            final Optional<Lyrics> lyrics = toLyrics(result);

            if (lyrics.isEmpty()) {
                continue;
            }

            if (durationSeconds <= 0) {
                return lyrics;
            }

            if (Math.abs(result.getDouble("duration", 0) - durationSeconds) <= CLOSE_DURATION) {
                return lyrics;
            }

            if (first.isEmpty()) {
                first = lyrics;
            }
        }

        return first;
    }

    /** A record's lyrics, preferring the plain text; empty when it has neither plain nor synced lyrics. */
    static Optional<Lyrics> toLyrics(DataObject record) {
        final String track = record.getString("trackName", record.getString("name", ""));
        final String artist = record.getString("artistName", "");

        if (record.getBoolean("instrumental", false)) {
            return Optional.of(new Lyrics(track, artist, "", true));
        }

        final String plain = record.getString("plainLyrics", null);
        final String synced = record.getString("syncedLyrics", null);
        final String text = plain != null && !plain.isBlank() ? plain.strip()
                : synced != null && !synced.isBlank() ? Lyrics.fromSynced(synced) : null;

        return text == null || text.isEmpty() ? Optional.empty() : Optional.of(new Lyrics(track, artist, text, false));
    }

    private Optional<Lyrics> cached(String key) {
        synchronized (this.cache) {
            return this.cache.get(key);
        }
    }

    private Optional<Lyrics> remember(String key, Optional<Lyrics> found) {
        synchronized (this.cache) {
            this.cache.put(key, found);
        }
        return found;
    }

    private static CompletableFuture<Optional<Lyrics>> done(Optional<Lyrics> value) {
        return CompletableFuture.completedFuture(value);
    }

    private static String encode(String text) {
        return URLEncoder.encode(text, StandardCharsets.UTF_8);
    }

    private static RuntimeException rethrow(Throwable error) {
        return error instanceof RuntimeException e ? e : new RuntimeException(error);
    }
}

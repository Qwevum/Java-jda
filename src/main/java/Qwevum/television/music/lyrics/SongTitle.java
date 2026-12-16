package Qwevum.television.music.lyrics;

import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * The artist and song name to look lyrics up by. YouTube titles carry extras like "Artist - Song (Official Video)
 * [4K]", which lyrics sites don't have, so those are taken off.
 */
public record SongTitle(String artist, String track) {
    // A part in brackets: (Official Video), [Lyrics], 【MV】
    private static final Pattern BRACKETS = Pattern.compile("\\s*[(\\[【]([^)\\]】]*)[)\\]】]");
    // Words that mark a bracketed part as an extra rather than part of the song's name
    private static final Pattern EXTRA = Pattern.compile(
            "official|video|audio|lyric|visuali[sz]er|\\bhd\\b|\\bhq\\b|\\b4k\\b|\\d{3,4}p|remaster|\\bm/?v\\b"
                    + "|explicit|\\bclean\\b|feat\\.?|\\bft\\.?|featuring|\\blive\\b|performance|color coded",
            Pattern.CASE_INSENSITIVE);
    private static final Pattern FEATURING = Pattern.compile("\\s+(feat\\.?|ft\\.?|featuring)\\s+.*$", Pattern.CASE_INSENSITIVE);
    private static final Pattern ARTIST_SEPARATOR = Pattern.compile("\\s+[-–—]\\s+");
    private static final Pattern TOPIC_CHANNEL = Pattern.compile("\\s*-\\s*Topic$|VEVO$|\\s+Official$", Pattern.CASE_INSENSITIVE);

    /** Works out the artist and song from a track's title and its uploader or artist. */
    public static SongTitle of(String title, String author) {
        String text = removeExtras(title == null ? "" : title);

        // "Song | Album" and "Song // Something" keep only the song
        text = text.split("\\s+(\\||//)\\s+", 2)[0].trim();

        String artist = author == null ? "" : TOPIC_CHANNEL.matcher(author.trim()).replaceAll("").trim();
        String track = text;
        final Matcher separator = ARTIST_SEPARATOR.matcher(text);

        // "Artist - Song": the title names the artist, which is better than the uploading channel
        if (separator.find()) {
            artist = text.substring(0, separator.start()).trim();
            track = text.substring(separator.end()).trim();
        }

        track = FEATURING.matcher(track).replaceAll("").trim();
        artist = FEATURING.matcher(artist).replaceAll("").trim();

        return new SongTitle(artist, stripQuotes(track));
    }

    private static String removeExtras(String title) {
        final Matcher matcher = BRACKETS.matcher(title);
        final StringBuilder kept = new StringBuilder();

        while (matcher.find()) {
            matcher.appendReplacement(kept, EXTRA.matcher(matcher.group(1)).find() ? "" : Matcher.quoteReplacement(matcher.group()));
        }

        matcher.appendTail(kept);
        return kept.toString().replaceAll("\\s{2,}", " ").trim();
    }

    private static String stripQuotes(String text) {
        if (text.length() > 2 && (text.startsWith("\"") && text.endsWith("\"") || text.startsWith("'") && text.endsWith("'"))) {
            return text.substring(1, text.length() - 1);
        }

        return text;
    }

    /** "artist song", for a plain keyword search. */
    public String searchText() {
        return (this.artist + " " + this.track).trim().toLowerCase(Locale.ROOT);
    }
}

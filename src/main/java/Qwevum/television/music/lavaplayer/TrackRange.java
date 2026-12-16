package Qwevum.television.music.lavaplayer;

import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Which songs of a playlist to queue, as 1-based positions: "13-30" is songs 13 to 30, and "5" is song 5 to the end.
 */
public record TrackRange(int from, int to) {
    private static final Pattern RANGE = Pattern.compile("(\\d{1,5})(?:\\s*-\\s*(\\d{1,5}))?");

    /** Reads "13-30" or "5", or returns null if the text isn't a range or the range is backwards or starts at 0. */
    public static TrackRange parse(String text) {
        final Matcher matcher = RANGE.matcher(text.trim());

        if (!matcher.matches()) {
            return null;
        }

        final int from = Integer.parseInt(matcher.group(1));
        final int to = matcher.group(2) == null ? Integer.MAX_VALUE : Integer.parseInt(matcher.group(2));

        return from < 1 || to < from ? null : new TrackRange(from, to);
    }

    /** The part of the list inside the range, which is empty when the list is shorter than where it starts. */
    public <T> List<T> apply(List<T> items) {
        if (this.from > items.size()) {
            return List.of();
        }

        return items.subList(this.from - 1, Math.min(this.to, items.size()));
    }

    /** "songs 13-30" or "songs 5 onwards", for messages. */
    public String describe() {
        return this.to == Integer.MAX_VALUE ? "songs " + this.from + " onwards" : "songs " + this.from + "-" + this.to;
    }
}

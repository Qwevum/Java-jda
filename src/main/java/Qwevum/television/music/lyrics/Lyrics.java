package Qwevum.television.music.lyrics;

import java.util.ArrayList;
import java.util.List;
import java.util.regex.Pattern;

/** A song's lyrics from LRCLIB. {@code text} is empty when the song is instrumental. */
public record Lyrics(String track, String artist, String text, boolean instrumental) {
    // "[01:23.45] " at the start of a line of synced lyrics
    private static final Pattern TIMESTAMP = Pattern.compile("(?m)^\\[\\d{1,2}:\\d{2}(?:[.:]\\d{1,3})?]\\s?");

    /** Turns synced (LRC) lyrics into plain text by taking off each line's timestamp. */
    public static String fromSynced(String synced) {
        return TIMESTAMP.matcher(synced).replaceAll("").strip();
    }

    /**
     * Splits the lyrics into pages of at most {@code maxLength} characters, breaking between verses where it can
     * and otherwise between lines.
     */
    public List<String> pages(int maxLength) {
        final List<String> pages = new ArrayList<>();
        final StringBuilder page = new StringBuilder();

        for (String verse : this.text.strip().split("\\n\\s*\\n")) {
            for (String piece : fit(verse.strip(), maxLength)) {
                final int needed = page.isEmpty() ? piece.length() : page.length() + 2 + piece.length();

                if (needed > maxLength) {
                    pages.add(page.toString());
                    page.setLength(0);
                }

                if (!page.isEmpty()) {
                    page.append("\n\n");
                }

                page.append(piece);
            }
        }

        if (!page.isEmpty() || pages.isEmpty()) {
            pages.add(page.toString());
        }

        return pages;
    }

    /** A verse too long for one page, cut between lines (and inside a line only if it's that long). */
    private static List<String> fit(String verse, int maxLength) {
        if (verse.length() <= maxLength) {
            return List.of(verse);
        }

        final List<String> pieces = new ArrayList<>();
        final StringBuilder piece = new StringBuilder();

        for (String line : verse.split("\\n")) {
            String rest = line;

            while (rest.length() > maxLength) {
                if (!piece.isEmpty()) {
                    pieces.add(piece.toString());
                    piece.setLength(0);
                }

                pieces.add(rest.substring(0, maxLength));
                rest = rest.substring(maxLength);
            }

            if (!piece.isEmpty() && piece.length() + 1 + rest.length() > maxLength) {
                pieces.add(piece.toString());
                piece.setLength(0);
            }

            if (!piece.isEmpty()) {
                piece.append('\n');
            }

            piece.append(rest);
        }

        if (!piece.isEmpty()) {
            pieces.add(piece.toString());
        }

        return pieces;
    }
}

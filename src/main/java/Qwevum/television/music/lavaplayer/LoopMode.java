package Qwevum.television.music.lavaplayer;

import java.util.Locale;

/** What happens when a song ends: move on, play it again, or send it to the back of the queue. */
public enum LoopMode {
    OFF("Off", "🔁"),
    SONG("Song", "🔂"),
    QUEUE("Queue", "🔁");

    private final String label;
    private final String emoji;

    LoopMode(String label, String emoji) {
        this.label = label;
        this.emoji = emoji;
    }

    public String label() {
        return label;
    }

    public String emoji() {
        return emoji;
    }

    /** The mode the panel's Loop button switches to: off, then song, then queue, then off again. */
    public LoopMode next() {
        return values()[(ordinal() + 1) % values().length];
    }

    /** Reads "off", "song" or "queue" (and a few other words people use), or returns null. */
    public static LoopMode parse(String text) {
        return switch (text.toLowerCase(Locale.ROOT)) {
            case "off", "none", "stop", "disable" -> OFF;
            case "song", "track", "one", "single", "current" -> SONG;
            case "queue", "all", "playlist" -> QUEUE;
            default -> null;
        };
    }
}

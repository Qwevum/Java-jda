package Qwevum.television.command;

/** The sections of {@code !help}, in the order they're shown. */
public enum HelpCategory {
    PLAYING("🎵", "Playing music"),
    QUEUE("📜", "Queue"),
    SONG_INFO("🎤", "Song info"),
    FUN("🎲", "Fun"),
    SETTINGS("⚙️", "Server settings (changing them needs Manage Server)"),
    INFO("🛠️", "Bot info"),
    /** For commands that don't name a section, so they still show up in {@code !help}. */
    OTHER("📦", "Other");

    private final String emoji;
    private final String title;

    HelpCategory(String emoji, String title) {
        this.emoji = emoji;
        this.title = title;
    }

    public String emoji() {
        return emoji;
    }

    public String title() {
        return title;
    }

    /** The section's heading, like "🎵 Playing music". */
    public String heading() {
        return emoji + " " + title;
    }
}

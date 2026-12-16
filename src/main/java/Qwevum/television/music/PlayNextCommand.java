package Qwevum.television.music;

import Qwevum.television.Config;
import Qwevum.television.command.HelpCategory;

import java.util.List;

/** {@code !playnext}: like {@code !play}, but the song goes to the front of the queue. */
public class PlayNextCommand extends PlayCommand {
    public PlayNextCommand() {
        super(true);
    }

    @Override
    public String getName() {
        return "playnext";
    }

    @Override
    public List<String> getAliases() {
        return List.of("pn", "playtop");
    }

    @Override
    public String getHelp() {
        return "Works like `" + Config.prefix() + "play`, but puts the song at the front of the queue, so it plays after the current one. "
                + "A playlist goes to the front in its own order. If I'm not in a voice channel, I join yours.";
    }

    @Override
    public String getSummary() {
        return "Like " + Config.prefix() + "play, but the song plays next";
    }

    @Override
    public HelpCategory getCategory() {
        return HelpCategory.PLAYING;
    }

    @Override
    public List<String> getUsage() {
        return List.of("playnext <link or search>");
    }

    @Override
    public List<String> getExamples() {
        return List.of("playnext bohemian rhapsody", "playnext https://open.spotify.com/track/...");
    }
}

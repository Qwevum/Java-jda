package Qwevum.television.music;

import Qwevum.television.command.CommandContext;
import Qwevum.television.command.HelpCategory;
import Qwevum.television.command.ICommand;
import Qwevum.television.music.lavaplayer.GuildMusicManager;
import Qwevum.television.music.lavaplayer.PlayerManager;

/** {@code !shuffle}: the panel's Shuffle button as a command. */
public class ShuffleCommand implements ICommand {
    @Override
    public void handle(CommandContext ctx) {
        if (!VoiceChecks.inSameChannel(ctx)) {
            return;
        }

        final GuildMusicManager musicManager = PlayerManager.getInstance().getMusicManager(ctx.getGuild());
        final int size = musicManager.scheduler.shuffle();

        if (size < 2) {
            ctx.getChannel().sendMessageEmbeds(MusicEmbeds.error("There need to be at least 2 songs in the queue to shuffle.")).queue();
            return;
        }

        musicManager.panel.refresh();
        ctx.getChannel().sendMessageEmbeds(MusicEmbeds.info("🔀 Shuffled `" + size + "` songs in the queue.")).queue();
    }

    @Override
    public String getName() {
        return "shuffle";
    }

    @Override
    public String getHelp() {
        return "Puts the songs waiting in the queue in a random order. The current song keeps playing.";
    }

    @Override
    public String getSummary() {
        return "Puts the queue in a random order";
    }

    @Override
    public HelpCategory getCategory() {
        return HelpCategory.QUEUE;
    }
}

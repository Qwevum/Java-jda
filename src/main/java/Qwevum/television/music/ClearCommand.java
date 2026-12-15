package Qwevum.television.music;

import Qwevum.television.command.CommandContext;
import Qwevum.television.command.HelpCategory;
import Qwevum.television.command.ICommand;
import Qwevum.television.music.lavaplayer.GuildMusicManager;
import Qwevum.television.music.lavaplayer.PlayerManager;

public class ClearCommand implements ICommand {
    @Override
    public void handle(CommandContext ctx) {
        if (!VoiceChecks.inSameChannel(ctx)) {
            return;
        }

        final GuildMusicManager musicManager = PlayerManager.getInstance().getMusicManager(ctx.getGuild());
        final int removed = musicManager.scheduler.clearQueue();

        if (removed == 0) {
            ctx.getChannel().sendMessageEmbeds(MusicEmbeds.error("The queue is already empty.")).queue();
            return;
        }

        musicManager.panel.refresh();
        ctx.getChannel().sendMessageEmbeds(MusicEmbeds.info("🧹 Cleared `" + removed + "` "
                + (removed == 1 ? "song" : "songs") + " from the queue. The current song keeps playing.")).queue();
    }

    @Override
    public String getName() {
        return "clear";
    }

    @Override
    public String getHelp() {
        return "Empties the queue but keeps the current song playing.";
    }

    @Override
    public String getSummary() {
        return "Empties the queue but keeps the current song playing";
    }

    @Override
    public HelpCategory getCategory() {
        return HelpCategory.QUEUE;
    }
}

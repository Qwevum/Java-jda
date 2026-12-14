package Qwevum.television.music;

import Qwevum.television.Config;
import Qwevum.television.command.CommandContext;
import Qwevum.television.command.ICommand;
import Qwevum.television.music.lavaplayer.GuildMusicManager;
import Qwevum.television.music.lavaplayer.PlayerManager;
import com.sedmelluq.discord.lavaplayer.track.AudioTrack;

import java.util.List;

public class RemoveCommand implements ICommand {
    @Override
    public void handle(CommandContext ctx) {
        if (!VoiceChecks.inSameChannel(ctx)) {
            return;
        }

        final int position = QueueArgs.position(ctx.getArgs(), 0);

        if (position < 1) {
            ctx.getChannel().sendMessageEmbeds(MusicEmbeds.error("Give the song's number from `" + Config.prefix()
                    + "queue`, like `" + Config.prefix() + "remove 3`.")).queue();
            return;
        }

        final GuildMusicManager musicManager = PlayerManager.getInstance().getMusicManager(ctx.getGuild());
        final AudioTrack removed = musicManager.scheduler.remove(position);

        if (removed == null) {
            ctx.getChannel().sendMessageEmbeds(MusicEmbeds.error(QueueArgs.noSuchPosition(musicManager, position))).queue();
            return;
        }

        musicManager.panel.refresh();
        ctx.getChannel().sendMessageEmbeds(MusicEmbeds.info("🗑️ Removed " + MusicEmbeds.link(removed.getInfo())
                + " from the queue.")).queue();
    }

    @Override
    public String getName() {
        return "remove";
    }

    @Override
    public List<String> getAliases() {
        return List.of("rm");
    }

    @Override
    public String getHelp() {
        return "removes a song from the queue.\n" +
                "Usage: `" + Config.prefix() + "remove [number from " + Config.prefix() + "queue]`";
    }
}

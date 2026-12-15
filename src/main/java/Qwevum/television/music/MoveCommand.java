package Qwevum.television.music;

import Qwevum.television.Config;
import Qwevum.television.command.CommandContext;
import Qwevum.television.command.HelpCategory;
import Qwevum.television.command.ICommand;
import Qwevum.television.music.lavaplayer.GuildMusicManager;
import Qwevum.television.music.lavaplayer.PlayerManager;
import com.sedmelluq.discord.lavaplayer.track.AudioTrack;

import java.util.List;

public class MoveCommand implements ICommand {
    @Override
    public void handle(CommandContext ctx) {
        if (!VoiceChecks.inSameChannel(ctx)) {
            return;
        }

        final int from = QueueArgs.position(ctx.getArgs(), 0);
        final int to = QueueArgs.position(ctx.getArgs(), 1);

        if (from < 1 || to < 1 || ctx.getArgs().size() != 2) {
            ctx.getChannel().sendMessageEmbeds(MusicEmbeds.error("Give the song's number and where to put it, like `"
                    + Config.prefix() + "move 5 1` to play song 5 next.")).queue();
            return;
        }

        final GuildMusicManager musicManager = PlayerManager.getInstance().getMusicManager(ctx.getGuild());
        final AudioTrack moved = musicManager.scheduler.move(from, to);

        if (moved == null) {
            ctx.getChannel().sendMessageEmbeds(MusicEmbeds.error(QueueArgs.noSuchPosition(musicManager, from))).queue();
            return;
        }

        final int newPosition = Math.min(to, musicManager.scheduler.queue.size());

        musicManager.panel.refresh();
        ctx.getChannel().sendMessageEmbeds(MusicEmbeds.info("↕️ Moved " + MusicEmbeds.link(moved.getInfo())
                + " to position `#" + newPosition + "`.")).queue();
    }

    @Override
    public String getName() {
        return "move";
    }

    @Override
    public String getHelp() {
        return "Moves a song to another place in the queue, using the numbers from `" + Config.prefix() + "queue`. Moving a song to 1 plays it next.";
    }

    @Override
    public String getSummary() {
        return "Changes the order of the queue";
    }

    @Override
    public HelpCategory getCategory() {
        return HelpCategory.QUEUE;
    }

    @Override
    public List<String> getUsage() {
        return List.of("move <from> <to>");
    }

    @Override
    public List<String> getExamples() {
        return List.of("move 5 1");
    }
}

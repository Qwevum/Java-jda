package Qwevum.television.music;

import Qwevum.television.Config;
import Qwevum.television.command.CommandContext;
import Qwevum.television.command.HelpCategory;
import Qwevum.television.command.ICommand;
import Qwevum.television.music.lavaplayer.GuildMusicManager;
import Qwevum.television.music.lavaplayer.LoopMode;
import Qwevum.television.music.lavaplayer.PlayerManager;
import com.sedmelluq.discord.lavaplayer.track.AudioTrack;

import java.util.List;

/** {@code !skipto <number>}: jumps straight to a song in the queue. */
public class SkipToCommand implements ICommand {
    @Override
    public void handle(CommandContext ctx) {
        if (!VoiceChecks.inSameChannel(ctx)) {
            return;
        }

        final GuildMusicManager musicManager = PlayerManager.getInstance().getMusicManager(ctx.getGuild());
        final int position = QueueArgs.position(ctx.getArgs(), 0);

        if (position == -1) {
            ctx.getChannel().sendMessageEmbeds(MusicEmbeds.error(
                    "Tell me which song to jump to, using its number from `" + Config.prefix() + "queue`, like `" + Config.prefix() + "skipto 3`.")).queue();
            return;
        }

        final boolean looping = musicManager.scheduler.loop == LoopMode.QUEUE;
        final AudioTrack target = musicManager.scheduler.skipTo(position);

        if (target == null) {
            ctx.getChannel().sendMessageEmbeds(MusicEmbeds.error(QueueArgs.noSuchPosition(musicManager, position))).queue();
            return;
        }

        final String skipped = position == 1 ? "" : looping
                ? " The " + (position - 1) + " songs before it went to the back of the queue."
                : " Skipped the " + (position - 1) + " songs before it.";

        ctx.getChannel().sendMessageEmbeds(MusicEmbeds.info("⏭️ Jumped to " + MusicEmbeds.link(target.getInfo()) + "." + skipped)).queue();
    }

    @Override
    public String getName() {
        return "skipto";
    }

    @Override
    public List<String> getAliases() {
        return List.of("jump");
    }

    @Override
    public String getHelp() {
        return "Jumps straight to a song in the queue, using its number from `" + Config.prefix() + "queue`. The songs before it are "
                + "skipped, or sent to the back of the queue while `" + Config.prefix() + "loop queue` is on.";
    }

    @Override
    public String getSummary() {
        return "Jumps to a song in the queue";
    }

    @Override
    public HelpCategory getCategory() {
        return HelpCategory.QUEUE;
    }

    @Override
    public List<String> getUsage() {
        return List.of("skipto <number>");
    }

    @Override
    public List<String> getExamples() {
        return List.of("skipto 3");
    }
}

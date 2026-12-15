package Qwevum.television.music;

import Qwevum.television.Config;
import Qwevum.television.command.CommandContext;
import Qwevum.television.command.HelpCategory;
import Qwevum.television.command.ICommand;
import Qwevum.television.music.lavaplayer.GuildMusicManager;
import Qwevum.television.music.lavaplayer.PlayerManager;
import Qwevum.television.util.TimeFormat;
import com.sedmelluq.discord.lavaplayer.track.AudioTrack;

import java.util.List;

public class SeekCommand implements ICommand {
    @Override
    public void handle(CommandContext ctx) {
        if (!VoiceChecks.inSameChannel(ctx)) {
            return;
        }

        final GuildMusicManager musicManager = PlayerManager.getInstance().getMusicManager(ctx.getGuild());
        final AudioTrack track = musicManager.audioPlayer.getPlayingTrack();

        if (track == null) {
            ctx.getChannel().sendMessageEmbeds(MusicEmbeds.error("There is no track playing currently.")).queue();
            return;
        }

        if (!track.isSeekable()) {
            ctx.getChannel().sendMessageEmbeds(MusicEmbeds.error("This track can't be skipped through, like a live stream.")).queue();
            return;
        }

        final String p = Config.prefix();
        final String arg = ctx.getArgs().size() == 1 ? ctx.getArgs().get(0) : "";
        // "+30" and "-1:00" jump forward or back from where the song is now
        final boolean relative = arg.startsWith("+") || arg.startsWith("-");
        final long amount = TimeFormat.parse(relative ? arg.substring(1) : arg);

        if (amount < 0) {
            ctx.getChannel().sendMessageEmbeds(MusicEmbeds.error("Give a time, like `" + p + "seek 1:30`, or jump with `"
                    + p + "seek +30` and `" + p + "seek -10`.")).queue();
            return;
        }

        long target = relative ? track.getPosition() + (arg.startsWith("-") ? -amount : amount) : amount;
        target = Math.max(0, target);

        if (target >= track.getDuration()) {
            ctx.getChannel().sendMessageEmbeds(MusicEmbeds.error("That's past the end of the song, which is `"
                    + TimeFormat.format(track.getDuration()) + "` long. Use `" + p + "skip` to skip it.")).queue();
            return;
        }

        track.setPosition(target);
        ctx.getChannel().sendMessageEmbeds(MusicEmbeds.info("⏩ Jumped to `" + TimeFormat.format(target) + "` in "
                + MusicEmbeds.link(track.getInfo()) + ".")).queue();
    }

    @Override
    public String getName() {
        return "seek";
    }

    @Override
    public String getHelp() {
        return "Jumps to a time in the current song. Give a time like `1:30`, or `+30` / `-10` to jump forward or back that many seconds.";
    }

    @Override
    public String getSummary() {
        return "Jumps to a time in the song";
    }

    @Override
    public HelpCategory getCategory() {
        return HelpCategory.PLAYING;
    }

    @Override
    public List<String> getUsage() {
        return List.of("seek <time>");
    }

    @Override
    public List<String> getExamples() {
        return List.of("seek 1:30", "seek +30", "seek -10");
    }
}

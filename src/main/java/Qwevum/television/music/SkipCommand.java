package Qwevum.television.music;

import Qwevum.television.command.CommandContext;
import Qwevum.television.command.HelpCategory;
import Qwevum.television.command.ICommand;
import Qwevum.television.music.lavaplayer.GuildMusicManager;
import Qwevum.television.music.lavaplayer.PlayerManager;
import com.sedmelluq.discord.lavaplayer.track.AudioTrack;

public class SkipCommand implements ICommand {
    @Override
    public void handle(CommandContext ctx) {
        if (!VoiceChecks.inSameChannel(ctx)) {
            return;
        }

        final GuildMusicManager musicManager = PlayerManager.getInstance().getMusicManager(ctx.getGuild());

        if (musicManager.audioPlayer.getPlayingTrack() == null) {
            ctx.getChannel().sendMessageEmbeds(MusicEmbeds.error("There is no track playing currently.")).queue();
            return;
        }

        final AudioTrack skipped = musicManager.audioPlayer.getPlayingTrack();

        musicManager.scheduler.skip();
        ctx.getChannel().sendMessageEmbeds(MusicEmbeds.info("⏭️ Skipped " + MusicEmbeds.link(skipped.getInfo()))).queue();
    }

    @Override
    public String getName() {
        return "skip";
    }

    @Override
    public String getHelp() {
        return "Skips the current song and plays the next one in the queue.";
    }

    @Override
    public String getSummary() {
        return "Skips to the next song";
    }

    @Override
    public HelpCategory getCategory() {
        return HelpCategory.PLAYING;
    }
}

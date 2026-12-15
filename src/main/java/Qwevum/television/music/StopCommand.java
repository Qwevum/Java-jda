package Qwevum.television.music;

import Qwevum.television.Config;
import Qwevum.television.command.CommandContext;
import Qwevum.television.command.HelpCategory;
import Qwevum.television.command.ICommand;
import Qwevum.television.music.lavaplayer.GuildMusicManager;
import Qwevum.television.music.lavaplayer.PlayerManager;


public class StopCommand implements ICommand {

    @Override
    public void handle(CommandContext ctx) {
        if (!VoiceChecks.inSameChannel(ctx)) {
            return;
        }

        final GuildMusicManager musicManager = PlayerManager.getInstance().getMusicManager(ctx.getGuild());

        musicManager.stop("⏹️ The music was stopped by " + ctx.getAuthor().getAsMention() + ".");

        ctx.getChannel().sendMessageEmbeds(MusicEmbeds.info("⏹️ The player has been stopped and the queue has been cleared.")).queue();
    }

    @Override
    public String getName() {
        return "stop";
    }

    @Override
    public String getHelp() {
        return "Stops the music and empties the queue. I stay in the voice channel; use `" + Config.prefix() + "leave` to make me go.";
    }

    @Override
    public String getSummary() {
        return "Stops the music and empties the queue";
    }

    @Override
    public HelpCategory getCategory() {
        return HelpCategory.PLAYING;
    }
}

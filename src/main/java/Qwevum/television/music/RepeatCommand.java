package Qwevum.television.music;

import Qwevum.television.Config;
import Qwevum.television.command.CommandContext;
import Qwevum.television.command.HelpCategory;
import Qwevum.television.command.ICommand;
import Qwevum.television.music.lavaplayer.GuildMusicManager;
import Qwevum.television.music.lavaplayer.LoopMode;
import Qwevum.television.music.lavaplayer.PlayerManager;

/** {@code !repeat}: a shortcut that turns song loop on or off. {@code !loop} has the other modes. */
public class RepeatCommand implements ICommand {
    @Override
    public void handle(CommandContext ctx) {
        if (!VoiceChecks.inSameChannel(ctx)) {
            return;
        }

        final GuildMusicManager musicManager = PlayerManager.getInstance().getMusicManager(ctx.getGuild());

        LoopCommand.set(ctx, musicManager, musicManager.scheduler.loop == LoopMode.SONG ? LoopMode.OFF : LoopMode.SONG);
    }

    @Override
    public String getName() {
        return "repeat";
    }

    @Override
    public String getHelp() {
        return "Turns song loop on or off. While it's on, the current song starts again when it ends. "
                + "Use `" + Config.prefix() + "loop queue` to repeat the whole queue instead.";
    }

    @Override
    public String getSummary() {
        return "Repeats the current song";
    }

    @Override
    public HelpCategory getCategory() {
        return HelpCategory.PLAYING;
    }
}

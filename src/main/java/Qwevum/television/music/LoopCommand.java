package Qwevum.television.music;

import Qwevum.television.Config;
import Qwevum.television.command.CommandContext;
import Qwevum.television.command.HelpCategory;
import Qwevum.television.command.ICommand;
import Qwevum.television.music.lavaplayer.GuildMusicManager;
import Qwevum.television.music.lavaplayer.LoopMode;
import Qwevum.television.music.lavaplayer.PlayerManager;

import java.util.List;

/** {@code !loop [off|song|queue]}: sets the loop mode, or moves to the next one like the panel's button. */
public class LoopCommand implements ICommand {
    @Override
    public void handle(CommandContext ctx) {
        if (!VoiceChecks.inSameChannel(ctx)) {
            return;
        }

        final GuildMusicManager musicManager = PlayerManager.getInstance().getMusicManager(ctx.getGuild());
        final LoopMode mode;

        if (ctx.getArgs().isEmpty()) {
            mode = musicManager.scheduler.loop.next();
        } else {
            mode = LoopMode.parse(ctx.getArgs().get(0));

            if (mode == null) {
                ctx.getChannel().sendMessageEmbeds(MusicEmbeds.error(
                        "Pick `off`, `song` or `queue`, like `" + Config.prefix() + "loop queue`.")).queue();
                return;
            }
        }

        set(ctx, musicManager, mode);
    }

    static void set(CommandContext ctx, GuildMusicManager musicManager, LoopMode mode) {
        musicManager.scheduler.loop = mode;
        musicManager.panel.refresh();
        ctx.getChannel().sendMessageEmbeds(MusicEmbeds.info(mode.emoji() + " " + describe(mode))).queue();
    }

    static String describe(LoopMode mode) {
        return switch (mode) {
            case OFF -> "Loop is **off**. Songs play once.";
            case SONG -> "Looping the **current song**.";
            case QUEUE -> "Looping the **whole queue**: each song goes to the back when it ends.";
        };
    }

    @Override
    public String getName() {
        return "loop";
    }

    @Override
    public String getHelp() {
        return "Sets what happens when a song ends. `song` plays the same song again, `queue` sends each song to the "
                + "back of the queue so the whole queue repeats, and `off` plays each song once. Without a word, it "
                + "moves to the next mode, like the panel's Loop button.";
    }

    @Override
    public String getSummary() {
        return "Loops the song or the whole queue";
    }

    @Override
    public HelpCategory getCategory() {
        return HelpCategory.PLAYING;
    }

    @Override
    public List<String> getUsage() {
        return List.of("loop [off|song|queue]");
    }

    @Override
    public List<String> getExamples() {
        return List.of("loop queue", "loop off");
    }
}

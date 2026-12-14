package Qwevum.television.music;

import Qwevum.television.Config;
import Qwevum.television.command.CommandContext;
import Qwevum.television.command.ICommand;
import Qwevum.television.music.lavaplayer.GuildMusicManager;
import Qwevum.television.music.lavaplayer.PlayerManager;

import java.util.List;

public class VolumeCommand implements ICommand {
    @Override
    public void handle(CommandContext ctx) {
        final GuildMusicManager musicManager = PlayerManager.getInstance().getMusicManager(ctx.getGuild());
        final List<String> args = ctx.getArgs();

        if (args.isEmpty()) {
            ctx.getChannel().sendMessageEmbeds(MusicEmbeds.info("🔊 The volume is `" + musicManager.audioPlayer.getVolume()
                    + "%`. Change it with `" + Config.prefix() + "volume [0-" + MusicPanel.MAX_VOLUME + "]`.")).queue();
            return;
        }

        if (!VoiceChecks.inSameChannel(ctx)) {
            return;
        }

        final String arg = args.get(0).endsWith("%") ? args.get(0).substring(0, args.get(0).length() - 1) : args.get(0);
        final int volume = args.size() == 1 && arg.matches("\\d{1,3}") ? Integer.parseInt(arg) : -1;

        if (volume < 0 || volume > MusicPanel.MAX_VOLUME) {
            ctx.getChannel().sendMessageEmbeds(MusicEmbeds.error("Give a volume from `0` to `" + MusicPanel.MAX_VOLUME
                    + "`, like `" + Config.prefix() + "volume 50`.")).queue();
            return;
        }

        musicManager.audioPlayer.setVolume(volume);
        musicManager.panel.refresh();
        ctx.getChannel().sendMessageEmbeds(MusicEmbeds.info((volume == 0 ? "🔇" : "🔊") + " Set the volume to `" + volume + "%`.")).queue();
    }

    @Override
    public String getName() {
        return "volume";
    }

    @Override
    public List<String> getAliases() {
        return List.of("vol");
    }

    @Override
    public String getHelp() {
        return "shows or changes the music volume.\n" +
                "Usage: `" + Config.prefix() + "volume [0-" + MusicPanel.MAX_VOLUME + "]`";
    }
}

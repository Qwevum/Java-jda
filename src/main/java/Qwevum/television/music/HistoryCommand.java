package Qwevum.television.music;

import Qwevum.television.Config;
import Qwevum.television.command.CommandContext;
import Qwevum.television.command.HelpCategory;
import Qwevum.television.command.ICommand;
import Qwevum.television.music.lavaplayer.PlayerManager;
import com.sedmelluq.discord.lavaplayer.track.AudioTrack;
import net.dv8tion.jda.api.entities.MessageEmbed;

import java.util.List;

public class HistoryCommand implements ICommand {
    @Override
    public void handle(CommandContext ctx) {
        final List<AudioTrack> history = PlayerManager.getInstance().getMusicManager(ctx.getGuild()).scheduler.history();

        if (history.isEmpty()) {
            ctx.getChannel().sendMessageEmbeds(MusicEmbeds.info("Nothing has been played yet. Start with `"
                    + Config.prefix() + "play`.")).queue();
            return;
        }

        final StringBuilder description = new StringBuilder();
        int shown = 0;

        for (AudioTrack track : history) {
            final String requester = track.getUserData() instanceof Long id ? "<@" + id + ">" : "AutoPlay";
            final String line = String.format("`%d.` %s • %s\n", shown + 1, MusicEmbeds.link(track.getInfo()), requester);

            // Leave room under Discord's description limit for the "more" line
            if (description.length() + line.length() > MessageEmbed.DESCRIPTION_MAX_LENGTH - 50) {
                break;
            }

            description.append(line);
            shown++;
        }

        if (history.size() > shown) {
            description.append("And `").append(history.size() - shown).append("` more...");
        }

        ctx.getChannel().sendMessageEmbeds(MusicEmbeds.base()
                .setAuthor("Recently played")
                .setDescription(description)
                .setFooter("Newest first • play one again with " + Config.prefix() + "play <link>")
                .build()).queue();
    }

    @Override
    public String getName() {
        return "history";
    }

    @Override
    public List<String> getAliases() {
        return List.of("recent");
    }

    @Override
    public String getHelp() {
        return "Shows the last 25 songs played, newest first, and who asked for each. The list stays after `" + Config.prefix() + "stop`.";
    }

    @Override
    public String getSummary() {
        return "The last 25 songs and who requested them";
    }

    @Override
    public HelpCategory getCategory() {
        return HelpCategory.SONG_INFO;
    }
}

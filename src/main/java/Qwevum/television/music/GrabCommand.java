package Qwevum.television.music;

import Qwevum.television.command.CommandContext;
import Qwevum.television.command.HelpCategory;
import Qwevum.television.command.ICommand;
import Qwevum.television.music.lavaplayer.PlayerManager;
import com.sedmelluq.discord.lavaplayer.track.AudioTrack;
import com.sedmelluq.discord.lavaplayer.track.AudioTrackInfo;
import net.dv8tion.jda.api.entities.MessageEmbed;
import net.dv8tion.jda.api.entities.User;
import net.dv8tion.jda.api.events.interaction.component.ButtonInteractionEvent;
import net.dv8tion.jda.api.requests.RestAction;

import java.util.List;

/** {@code !grab}: sends you the current song in a private message, so you can find it again later. */
public class GrabCommand implements ICommand {
    @Override
    public void handle(CommandContext ctx) {
        final AudioTrack playing = PlayerManager.getInstance().getMusicManager(ctx.getGuild()).audioPlayer.getPlayingTrack();

        if (playing == null) {
            ctx.getChannel().sendMessageEmbeds(MusicEmbeds.error("There is no track playing currently.")).queue();
            return;
        }

        final MessageEmbed embed = embed(playing);
        final String server = ctx.getGuild().getName();

        sendDm(ctx.getAuthor(), server, embed)
                .queue((sent) -> ctx.getChannel().sendMessageEmbeds(MusicEmbeds.info(
                                "📬 " + ctx.getAuthor().getAsMention() + ", I sent you the song in a private message.")).queue(),
                        (error) -> ctx.getChannel().sendMessageEmbeds(MusicEmbeds.error(
                                "I couldn't send you a private message. Your DMs may be closed for this server; "
                                        + "the 📌 Save song button on the music panel shows the link just to you instead.")).queue());
    }

    /**
     * For the panel's 📌 Save song button: DMs the song like {@code !grab}, and tells only the clicker it was sent.
     * If their DMs are closed, shows them the song privately instead.
     */
    static void sendFromPanel(ButtonInteractionEvent event, AudioTrack playing) {
        final MessageEmbed embed = embed(playing);

        // Opening the DM can take longer than Discord's 3 seconds to answer a click
        event.deferReply(true).queue();

        sendDm(event.getUser(), event.getGuild() == null ? "a server" : event.getGuild().getName(), embed)
                .queue((sent) -> event.getHook().sendMessageEmbeds(MusicEmbeds.info("📬 I sent you the song in a private message."))
                                .setEphemeral(true).queue(),
                        (error) -> event.getHook().sendMessage("I couldn't send you a private message (your DMs may be closed "
                                        + "for this server), so here it is, just for you:")
                                .setEmbeds(embed).setEphemeral(true).queue());
    }

    private static RestAction<?> sendDm(User user, String server, MessageEmbed embed) {
        return user.openPrivateChannel()
                .flatMap((dm) -> dm.sendMessage("🎵 A song you saved in **" + server + "**:").setEmbeds(embed));
    }

    /** The song's title, link, artist and length. */
    static MessageEmbed embed(AudioTrack track) {
        final AudioTrackInfo info = track.getInfo();

        return MusicEmbeds.base()
                .setAuthor("📌 Saved song")
                .setDescription(MusicEmbeds.link(info) + (info.uri != null ? "\n" + info.uri : ""))
                .addField("Music Author", MusicEmbeds.code(info.author), true)
                .addField("Music Duration", MusicEmbeds.code(MusicEmbeds.duration(track)), true)
                .setThumbnail(info.artworkUrl)
                .build();
    }

    @Override
    public String getName() {
        return "grab";
    }

    @Override
    public List<String> getAliases() {
        return List.of("save");
    }

    @Override
    public String getHelp() {
        return "Sends you the current song's name and link in a private message, so you can find it later. "
                + "The 📌 Save song button on the music panel does the same without posting in the channel.";
    }

    @Override
    public String getSummary() {
        return "Sends you the current song in a DM";
    }

    @Override
    public HelpCategory getCategory() {
        return HelpCategory.SONG_INFO;
    }
}

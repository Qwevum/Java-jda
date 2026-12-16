package Qwevum.television.music;

import Qwevum.television.music.lavaplayer.PlayerManager;
import Qwevum.television.settings.GuildSettings;
import net.dv8tion.jda.api.Permission;
import net.dv8tion.jda.api.entities.Guild;
import net.dv8tion.jda.api.entities.Message;
import net.dv8tion.jda.api.entities.MessageEmbed;
import net.dv8tion.jda.api.entities.channel.middleman.GuildMessageChannel;
import net.dv8tion.jda.api.events.message.MessageReceivedEvent;

import java.time.Duration;
import java.util.Arrays;
import java.util.OptionalLong;
import java.util.concurrent.TimeUnit;

/**
 * A song request channel: every message in it that isn't a command is played like {@code !play}. The bot
 * deletes the request and its own replies after a short while, so the channel only keeps the music panel.
 */
public final class SongRequests {
    /** How long the bot's replies in the request channel stay before deleting themselves. */
    public static final Duration REPLY_LIFETIME = Duration.ofSeconds(15);

    private final GuildSettings settings;

    public SongRequests(GuildSettings settings) {
        this.settings = settings;
    }

    /** Plays the message if it was sent in the server's request channel. Returns true when it was handled. */
    public boolean handle(MessageReceivedEvent event, String prefix) {
        final Guild guild = event.getGuild();
        final OptionalLong channelId = this.settings.musicChannel(guild.getIdLong());
        final Message message = event.getMessage();
        final String text = message.getContentRaw().trim();

        // Commands still work normally in the request channel
        if (channelId.isEmpty() || channelId.getAsLong() != event.getChannel().getIdLong() || text.startsWith(prefix)) {
            return false;
        }

        final GuildMessageChannel channel = event.getGuildChannel();

        if (guild.getSelfMember().hasPermission(channel, Permission.MESSAGE_MANAGE)) {
            message.delete().queue(null, (error) -> {});
        }

        // Images, stickers and the like have no text to search for
        if (text.isEmpty()) {
            return true;
        }

        if (!DaveSupport.isAvailable()) {
            reply(channel, MusicEmbeds.error(DaveSupport.unavailableMessage()));
            return true;
        }

        final PlayerManager playerManager = PlayerManager.getInstance();
        final PlayCommand.Request request = PlayCommand.split(Arrays.asList(text.split("\\s+")));
        final String identifier = PlayCommand.toIdentifier(request.words(), playerManager.isYoutubeReady() ? "ytsearch:" : "scsearch:");

        if (identifier == null) {
            reply(channel, MusicEmbeds.error(event.getAuthor().getAsMention() + ", tell me what to search for after the colon."));
            return true;
        }

        if (identifier.startsWith("spsearch:") && !playerManager.isSpotifySearchReady()) {
            reply(channel, MusicEmbeds.error("Spotify search isn't set up on this bot, but Spotify links work."));
            return true;
        }

        final String problem = VoiceChecks.joinProblem(guild, event.getMember());

        if (problem != null) {
            reply(channel, MusicEmbeds.error(event.getAuthor().getAsMention() + ", " + lowerFirst(problem)));
            return true;
        }

        playerManager.loadAndPlay(channel, guild, identifier, event.getAuthor().getIdLong(),
                new PlayerManager.PlayOptions(false, request.range(), REPLY_LIFETIME));
        return true;
    }

    private static void reply(GuildMessageChannel channel, MessageEmbed embed) {
        channel.sendMessageEmbeds(embed).queue((sent) -> sent.delete()
                .queueAfter(REPLY_LIFETIME.toMillis(), TimeUnit.MILLISECONDS, null, (error) -> {}));
    }

    private static String lowerFirst(String text) {
        return text.isEmpty() ? text : Character.toLowerCase(text.charAt(0)) + text.substring(1);
    }
}

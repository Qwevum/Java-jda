package Qwevum.television.music;

import Qwevum.television.Config;
import Qwevum.television.command.CommandContext;
import Qwevum.television.command.HelpCategory;
import Qwevum.television.command.ICommand;
import Qwevum.television.settings.GuildSettings;
import Qwevum.television.util.Embeds;
import net.dv8tion.jda.api.Permission;
import net.dv8tion.jda.api.entities.Guild;
import net.dv8tion.jda.api.entities.Member;
import net.dv8tion.jda.api.entities.channel.middleman.StandardGuildMessageChannel;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.util.List;
import java.util.OptionalLong;

/** Lets server admins pick a song request channel, where any message is played like !play. */
public class MusicChannelCommand implements ICommand {
    private static final Logger LOGGER = LoggerFactory.getLogger(MusicChannelCommand.class);

    private final GuildSettings settings;

    public MusicChannelCommand(GuildSettings settings) {
        this.settings = settings;
    }

    @Override
    public void handle(CommandContext ctx) {
        final Guild guild = ctx.getGuild();
        final List<String> args = ctx.getArgs();

        if (args.isEmpty()) {
            reply(ctx, describe(guild) + "\nAdmins can change this with " + usage());
            return;
        }

        final Member member = ctx.getMember();

        if (member == null || !member.hasPermission(Permission.MANAGE_SERVER)) {
            reply(ctx, "You need the **Manage Server** permission to change the song request channel.");
            return;
        }

        final StandardGuildMessageChannel channel;

        switch (args.get(0).toLowerCase()) {
            case "off" -> channel = null;
            case "here" -> {
                if (!(ctx.getChannel() instanceof StandardGuildMessageChannel here)) {
                    reply(ctx, "The song request channel has to be a normal text channel, not a thread or voice chat.");
                    return;
                }

                channel = here;
            }
            default -> {
                final List<StandardGuildMessageChannel> mentioned =
                        ctx.getMessage().getMentions().getChannels(StandardGuildMessageChannel.class);

                if (mentioned.isEmpty()) {
                    reply(ctx, "Usage: " + usage());
                    return;
                }

                channel = mentioned.get(0);
            }
        }

        if (channel != null && !channel.canTalk()) {
            reply(ctx, "I can't send messages in " + channel.getAsMention() + ". Give me permission there first.");
            return;
        }

        try {
            this.settings.setMusicChannel(guild.getIdLong(),
                    channel == null ? OptionalLong.empty() : OptionalLong.of(channel.getIdLong()));
        } catch (IOException e) {
            LOGGER.error("Couldn't save the song request channel for {}", guild.getId(), e);
            reply(ctx, "Changed, but I couldn't save it, so it will be forgotten when I restart. "
                    + "The bot's console has the details.");
            return;
        }

        if (channel == null) {
            reply(ctx, "Done. The song request channel is **off**.");
            return;
        }

        final boolean canDelete = guild.getSelfMember().hasPermission(channel, Permission.MESSAGE_MANAGE);

        reply(ctx, "Done. Song requests now go in " + channel.getAsMention() + "."
                + (canDelete ? "" : "\n⚠️ I don't have **Manage Messages** there, so I can't remove requests "
                + "after playing them. Give me that permission to keep the channel tidy."));

        channel.sendMessageEmbeds(Embeds.defaultEmbed()
                .setTitle("🎵 Song requests")
                .setDescription("Type a song name or paste a link here, and I'll play it in your voice channel.\n\n"
                        + "Search somewhere else with `yt:`, `sc:`, `sp:` or `am:`, like `am: blinding lights`.\n"
                        + "Commands like `" + Config.prefix() + "skip` and `" + Config.prefix() + "queue` still work here.")
                .build()).queue();
    }

    private String describe(Guild guild) {
        final OptionalLong channelId = this.settings.musicChannel(guild.getIdLong());

        if (channelId.isEmpty()) {
            return "There is no song request channel.";
        }

        final StandardGuildMessageChannel channel = guild.getChannelById(StandardGuildMessageChannel.class, channelId.getAsLong());

        return channel == null
                ? "The song request channel was deleted, so requests are off."
                : "Song requests go in " + channel.getAsMention() + ".";
    }

    private static String usage() {
        final String p = Config.prefix();
        return "`" + p + "musicchannel here`, `" + p + "musicchannel #channel` or `" + p + "musicchannel off`.";
    }

    private static void reply(CommandContext ctx, String text) {
        ctx.getChannel().sendMessage(text).queue();
    }

    @Override
    public String getName() {
        return "musicchannel";
    }

    @Override
    public String getHelp() {
        return "Shows or sets the song request channel. In that channel, any message that isn't a command is played as a song, and I join the sender's voice channel by myself. Changing it needs Manage Server, and I need Manage Messages there to clear away the requests.";
    }

    @Override
    public String getSummary() {
        return "Picks the song request channel";
    }

    @Override
    public HelpCategory getCategory() {
        return HelpCategory.SETTINGS;
    }

    @Override
    public List<String> getUsage() {
        return List.of("musicchannel", "musicchannel here", "musicchannel #channel", "musicchannel off");
    }
}

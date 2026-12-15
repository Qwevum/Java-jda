package Qwevum.television.command.commands;

import Qwevum.television.Config;
import Qwevum.television.command.CommandContext;
import Qwevum.television.command.HelpCategory;
import Qwevum.television.command.ICommand;
import Qwevum.television.settings.GuildSettings;
import Qwevum.television.settings.WelcomeChannel;
import net.dv8tion.jda.api.Permission;
import net.dv8tion.jda.api.entities.Guild;
import net.dv8tion.jda.api.entities.Member;
import net.dv8tion.jda.api.entities.channel.middleman.GuildMessageChannel;
import net.dv8tion.jda.api.entities.channel.middleman.StandardGuildMessageChannel;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.util.List;

/** Lets server admins choose where welcome and goodbye messages go, or turn them off. */
public class WelcomeCommand implements ICommand {
    private static final Logger LOGGER = LoggerFactory.getLogger(WelcomeCommand.class);

    private final GuildSettings settings;

    public WelcomeCommand(GuildSettings settings) {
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
            reply(ctx, "You need the **Manage Server** permission to change where welcome messages go.");
            return;
        }

        final WelcomeChannel choice;

        switch (args.get(0).toLowerCase()) {
            case "off" -> choice = WelcomeChannel.OFF;
            case "reset" -> choice = WelcomeChannel.GENERAL;
            case "here" -> {
                if (!(ctx.getChannel() instanceof StandardGuildMessageChannel here)) {
                    reply(ctx, "Welcome messages can only go to a normal text channel, not a thread or voice chat.");
                    return;
                }

                choice = chosen(ctx, here);
            }
            default -> {
                final List<StandardGuildMessageChannel> mentioned =
                        ctx.getMessage().getMentions().getChannels(StandardGuildMessageChannel.class);

                if (mentioned.isEmpty()) {
                    reply(ctx, "Usage: " + usage());
                    return;
                }

                choice = chosen(ctx, mentioned.get(0));
            }
        }

        if (choice == null) {
            return;
        }

        try {
            this.settings.setWelcomeChannel(guild.getIdLong(), choice);
        } catch (IOException e) {
            LOGGER.error("Couldn't save the welcome channel for {}", guild.getId(), e);
            reply(ctx, "Changed, but I couldn't save it, so it will be forgotten when I restart. "
                    + "The bot's console has the details.");
            return;
        }

        reply(ctx, "Done. " + describe(guild));
    }

    /** Checks the bot can post in the channel. Returns null, after telling the user, when it can't. */
    private static WelcomeChannel chosen(CommandContext ctx, StandardGuildMessageChannel channel) {
        if (!channel.canTalk()) {
            reply(ctx, "I can't send messages in " + channel.getAsMention() + ". Give me permission there first.");
            return null;
        }

        return WelcomeChannel.chosen(channel.getIdLong());
    }

    /** The server's channel for welcome messages, or null when they're off or the channel is gone. */
    public static GuildMessageChannel resolve(Guild guild, WelcomeChannel setting) {
        return switch (setting) {
            case WelcomeChannel.Off _ -> null;
            case WelcomeChannel.Chosen chosen -> guild.getChannelById(StandardGuildMessageChannel.class, chosen.channelId());
            case WelcomeChannel.General _ -> {
                final var channels = guild.getTextChannelsByName("general", true);
                yield channels.isEmpty() ? null : channels.get(0);
            }
        };
    }

    private String describe(Guild guild) {
        final WelcomeChannel setting = this.settings.welcomeChannel(guild.getIdLong());
        final GuildMessageChannel channel = resolve(guild, setting);

        return switch (setting) {
            case WelcomeChannel.Off _ -> "Welcome and goodbye messages are **off**.";
            case WelcomeChannel.Chosen _ -> channel == null
                    ? "Welcome messages were set to a channel that no longer exists, so none are sent."
                    : "Welcome and goodbye messages go to " + channel.getAsMention() + ".";
            case WelcomeChannel.General _ -> channel == null
                    ? "No welcome channel is set, and this server has no #general, so none are sent."
                    : "Welcome and goodbye messages go to " + channel.getAsMention() + " (the default).";
        };
    }

    private static String usage() {
        final String p = Config.prefix();
        return "`" + p + "welcome here`, `" + p + "welcome #channel`, `" + p + "welcome off` or `" + p + "welcome reset`.";
    }

    private static void reply(CommandContext ctx, String text) {
        ctx.getChannel().sendMessage(text).queue();
    }

    @Override
    public String getName() {
        return "welcome";
    }

    @Override
    public String getHelp() {
        return "Shows where welcome and goodbye messages go. People with Manage Server can change it: `here` uses this channel, `off` turns them off, and `reset` goes back to the default, a channel named #general.";
    }

    @Override
    public String getSummary() {
        return "Picks where welcome and goodbye messages go";
    }

    @Override
    public HelpCategory getCategory() {
        return HelpCategory.SETTINGS;
    }

    @Override
    public List<String> getUsage() {
        return List.of("welcome", "welcome here", "welcome #channel", "welcome off", "welcome reset");
    }
}

package Qwevum.television.music;

import Qwevum.television.Config;
import Qwevum.television.command.CommandContext;
import Qwevum.television.command.HelpCategory;
import Qwevum.television.command.ICommand;
import Qwevum.television.settings.GuildSettings;
import net.dv8tion.jda.api.Permission;
import net.dv8tion.jda.api.entities.Guild;
import net.dv8tion.jda.api.entities.Member;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.util.List;

/** 24/7 mode: the bot stays in its voice channel when everyone leaves, and rejoins it after a restart. */
public class AlwaysOnCommand implements ICommand {
    private static final Logger LOGGER = LoggerFactory.getLogger(AlwaysOnCommand.class);

    private final GuildSettings settings;
    private final EmptyChannelWatcher watcher;

    public AlwaysOnCommand(GuildSettings settings, EmptyChannelWatcher watcher) {
        this.settings = settings;
        this.watcher = watcher;
    }

    @Override
    public void handle(CommandContext ctx) {
        final Guild guild = ctx.getGuild();
        final List<String> args = ctx.getArgs();
        final boolean on = this.settings.isAlwaysOn(guild.getIdLong());

        if (args.isEmpty()) {
            reply(ctx, MusicEmbeds.info("24/7 mode is **" + (on ? "on" : "off") + "**. "
                    + (on ? "I stay in my voice channel when everyone leaves, and come back to it after a restart."
                    : "I leave the voice channel " + EmptyChannelWatcher.LEAVE_AFTER.toMinutes()
                    + " minutes after everyone leaves.")
                    + "\nSomeone with Manage Server can change this with `" + Config.prefix() + "247 on` or `" + Config.prefix() + "247 off`."));
            return;
        }

        final Boolean turnOn = switch (args.get(0).toLowerCase()) {
            case "on", "yes", "enable" -> true;
            case "off", "no", "disable" -> false;
            default -> null;
        };

        if (turnOn == null) {
            reply(ctx, MusicEmbeds.error("Usage: `" + Config.prefix() + "247 on` or `" + Config.prefix() + "247 off`"));
            return;
        }

        final Member member = ctx.getMember();

        if (member == null || !member.hasPermission(Permission.MANAGE_SERVER)) {
            reply(ctx, MusicEmbeds.error("You need the **Manage Server** permission to change 24/7 mode."));
            return;
        }

        try {
            this.settings.setAlwaysOn(guild.getIdLong(), turnOn);
        } catch (IOException e) {
            LOGGER.error("Couldn't save 24/7 mode for {}", guild.getId(), e);
            reply(ctx, MusicEmbeds.error("Changed, but I couldn't save it, so it will be forgotten when I restart. "
                    + "The bot's console has the details."));
            this.watcher.alwaysOnChanged(guild);
            return;
        }

        this.watcher.alwaysOnChanged(guild);

        reply(ctx, MusicEmbeds.info(turnOn
                ? "🌙 24/7 mode is **on**. I'll stay in my voice channel even when it's empty, and come back to it after a restart."
                : "24/7 mode is **off**. I'll leave the voice channel " + EmptyChannelWatcher.LEAVE_AFTER.toMinutes()
                + " minutes after everyone leaves."));
    }

    private static void reply(CommandContext ctx, net.dv8tion.jda.api.entities.MessageEmbed embed) {
        ctx.getChannel().sendMessageEmbeds(embed).queue();
    }

    @Override
    public String getName() {
        return "247";
    }

    @Override
    public List<String> getAliases() {
        return List.of("24/7", "alwayson");
    }

    @Override
    public String getHelp() {
        return "Shows or changes 24/7 mode. When it's on, I stay in my voice channel when everyone leaves (the music still pauses until someone comes back), and I rejoin it after a restart. Changing it needs Manage Server.";
    }

    @Override
    public String getSummary() {
        return "Keeps me in the voice channel when it's empty";
    }

    @Override
    public HelpCategory getCategory() {
        return HelpCategory.SETTINGS;
    }

    @Override
    public List<String> getUsage() {
        return List.of("247", "247 on", "247 off");
    }
}

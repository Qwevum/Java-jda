package Qwevum.television.command.commands;

import Qwevum.television.command.CommandContext;
import Qwevum.television.command.HelpCategory;
import Qwevum.television.command.ICommand;
import Qwevum.television.util.Embeds;
import Qwevum.television.util.TimeFormat;
import net.dv8tion.jda.api.JDA;
import net.dv8tion.jda.api.managers.AudioManager;

import java.lang.management.ManagementFactory;

/** Shows how the bot is doing: uptime, servers, ping, memory and voice connections. */
public class StatusCommand implements ICommand {
    private static final long MB = 1024 * 1024;

    @Override
    public void handle(CommandContext ctx) {
        final JDA jda = ctx.getJDA();

        jda.getRestPing().queue((restPing) -> {
            final Runtime runtime = Runtime.getRuntime();
            final long usedMb = (runtime.totalMemory() - runtime.freeMemory()) / MB;
            final long maxMb = runtime.maxMemory() / MB;
            final long voice = jda.getAudioManagers().stream().filter(AudioManager::isConnected).count();

            ctx.getChannel().sendMessageEmbeds(Embeds.defaultEmbed()
                    .setAuthor(jda.getSelfUser().getName() + " status", null, jda.getSelfUser().getEffectiveAvatarUrl())
                    .addField("⏱️ Uptime", TimeFormat.human(ManagementFactory.getRuntimeMXBean().getUptime()), true)
                    .addField("🏠 Servers", String.valueOf(jda.getGuildCache().size()), true)
                    .addField("🎵 Playing in", voice + (voice == 1 ? " voice channel" : " voice channels"), true)
                    .addField("📶 Ping", "Gateway " + jda.getGatewayPing() + " ms\nAPI " + restPing + " ms", true)
                    .addField("🧮 Memory", usedMb + " MB of " + maxMb + " MB", true)
                    .addField("☕ Java", Runtime.version().feature() + "", true)
                    .build()).queue();
        });
    }

    @Override
    public String getName() {
        return "status";
    }

    @Override
    public String getHelp() {
        return "Shows my uptime, how many servers and voice channels I'm in, my ping and memory use.";
    }

    @Override
    public String getSummary() {
        return "Uptime, servers, ping and memory";
    }

    @Override
    public HelpCategory getCategory() {
        return HelpCategory.INFO;
    }
}

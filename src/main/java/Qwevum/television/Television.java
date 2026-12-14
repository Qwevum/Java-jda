package Qwevum.television;

import Qwevum.television.monitoring.DiscordAlerts;
import Qwevum.television.monitoring.Heartbeat;
import Qwevum.television.music.DaveSupport;
import Qwevum.television.settings.GuildSettings;
import net.dv8tion.jda.api.JDA;
import net.dv8tion.jda.api.JDABuilder;
import net.dv8tion.jda.api.entities.Activity;
import net.dv8tion.jda.api.entities.Message;
import net.dv8tion.jda.api.exceptions.InvalidTokenException;
import net.dv8tion.jda.api.requests.GatewayIntent;
import net.dv8tion.jda.api.utils.MemberCachePolicy;
import net.dv8tion.jda.api.utils.cache.CacheFlag;
import net.dv8tion.jda.api.utils.messages.MessageRequest;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.nio.file.Path;
import java.util.EnumSet;

public class Television {
    private static final Logger LOGGER = LoggerFactory.getLogger(Television.class);

    private Television() {}

    public static void main(String[] args) {
        // Optional: post errors to a Discord channel (see .env.example). First, so startup errors are sent too.
        DiscordAlerts.install(Config.get("ALERT_WEBHOOK_URL"));

        String token = Config.get("TOKEN");

        if (token == null || token.isBlank()) {
            LOGGER.error("No TOKEN found. Put TOKEN=your-bot-token in a .env file next to the jar.");
            System.exit(1);
        }

        // Never let the bot ping @everyone, roles or users unless a message explicitly allows it
        MessageRequest.setDefaultMentions(EnumSet.noneOf(Message.MentionType.class));

        try {
            start(token);
        } catch (InvalidTokenException e) {
            LOGGER.error("Discord rejected the TOKEN in your .env file. Copy a fresh one from the Developer Portal.");
            System.exit(1);
        }
    }

    private static void start(String token) {
        // Settings admins change with commands (like !welcome), kept next to the jar so they survive restarts
        final GuildSettings settings = GuildSettings.load(Path.of("data", "guild-settings.json"));

        // createLight keeps memory use low; only voice states (needed for music) are cached
        final JDA jda = JDABuilder.createLight(token,
                        GatewayIntent.GUILD_MEMBERS,
                        GatewayIntent.GUILD_MESSAGES,
                        GatewayIntent.MESSAGE_CONTENT,
                        GatewayIntent.GUILD_MESSAGE_REACTIONS,
                        GatewayIntent.GUILD_VOICE_STATES)
                .enableCache(CacheFlag.VOICE_STATE)
                .setMemberCachePolicy(MemberCachePolicy.VOICE)
                .setAudioModuleConfig(DaveSupport.audioModuleConfig())
                .addEventListeners(new Listener(settings))
                .setActivity(Activity.watching("Breaking Bad"))
                .build();

        // Optional: lets an uptime monitor alert you when the bot goes down (see .env.example)
        Heartbeat.start(jda, Config.get("HEARTBEAT_URL"));
    }
}

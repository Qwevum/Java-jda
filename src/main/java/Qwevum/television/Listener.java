package Qwevum.television;

import Qwevum.television.command.commands.TriviaCommand;
import Qwevum.television.command.commands.WelcomeCommand;
import Qwevum.television.monitoring.DiscordAlerts;
import Qwevum.television.music.EmptyChannelWatcher;
import Qwevum.television.music.LyricsCommand;
import Qwevum.television.music.MusicButtons;
import Qwevum.television.music.SongRequests;
import Qwevum.television.music.saved.MusicSessions;
import Qwevum.television.music.lavaplayer.PlayerManager;
import Qwevum.television.settings.GuildSettings;
import net.dv8tion.jda.api.entities.Guild;
import net.dv8tion.jda.api.entities.User;
import net.dv8tion.jda.api.entities.channel.middleman.GuildMessageChannel;
import net.dv8tion.jda.api.events.guild.member.GuildMemberJoinEvent;
import net.dv8tion.jda.api.events.guild.member.GuildMemberRemoveEvent;
import net.dv8tion.jda.api.events.guild.voice.GuildVoiceUpdateEvent;
import net.dv8tion.jda.api.events.interaction.component.ButtonInteractionEvent;
import net.dv8tion.jda.api.events.message.MessageReceivedEvent;
import net.dv8tion.jda.api.events.session.ReadyEvent;
import net.dv8tion.jda.api.hooks.ListenerAdapter;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import javax.annotation.Nonnull;


public class Listener extends ListenerAdapter {

    private static final Logger LOGGER = LoggerFactory.getLogger(Listener.class);
    private final GuildSettings settings;
    private final CommandManager manager;
    private final SongRequests songRequests;
    private final EmptyChannelWatcher emptyChannelWatcher;

    public Listener(GuildSettings settings) {
        this.settings = settings;
        this.emptyChannelWatcher = new EmptyChannelWatcher(settings);
        this.manager = new CommandManager(settings, this.emptyChannelWatcher);
        this.songRequests = new SongRequests(settings);
    }

    @Override
    public void onReady(@Nonnull ReadyEvent event) {
        LOGGER.info("{} is ready in {} servers", event.getJDA().getSelfUser().getName(), event.getGuildTotalCount());
        DiscordAlerts.notice("🟢 **" + event.getJDA().getSelfUser().getName() + " is online** in "
                + event.getGuildTotalCount() + " servers.");
        // Rejoins voice channels and picks up the music from before a restart
        MusicSessions.start(event.getJDA(), this.settings);
    }

    @Override
    public void onGuildMemberJoin(@Nonnull GuildMemberJoinEvent event) {
        sendWelcome(event.getGuild(), String.format("Welcome %s to %s",
                event.getUser().getName(), event.getGuild().getName()));
    }

    @Override
    public void onGuildMemberRemove(@Nonnull GuildMemberRemoveEvent event) {
        sendWelcome(event.getGuild(), String.format("Goodbye %s", event.getUser().getName()));
    }

    /** Posts in the channel picked with !welcome, or #general when none was picked. */
    private void sendWelcome(Guild guild, String message) {
        final GuildMessageChannel channel = WelcomeCommand.resolve(guild, this.settings.welcomeChannel(guild.getIdLong()));

        if (channel == null || !channel.canTalk()) {
            return;
        }

        channel.sendMessage(message).queue();
    }

    @Override
    public void onGuildVoiceUpdate(@Nonnull GuildVoiceUpdateEvent event) {
        this.emptyChannelWatcher.check(event.getGuild());
    }

    @Override
    public void onButtonInteraction(@Nonnull ButtonInteractionEvent event) {
        // Each handler ignores buttons that aren't its own
        MusicButtons.handle(event);
        TriviaCommand.handleButton(event);
        LyricsCommand.handleButton(event);
    }

    @Override
    public void onMessageReceived(@Nonnull MessageReceivedEvent event) {
        User user = event.getAuthor();

        if (user.isBot() || event.isWebhookMessage() || !event.isFromGuild()) {
            return;
        }

        String prefix = Config.prefix();
        String raw = event.getMessage().getContentRaw();

        if (raw.equalsIgnoreCase(prefix + "shutdown")
                && user.getId().equals(Config.get("owner_id"))) {
            LOGGER.info("Shutdown requested by owner");
            // Remember what was playing, so it picks up after the restart
            MusicSessions.saveNow();
            event.getJDA().shutdown();
            PlayerManager.getInstance().shutdown();
            return;
        }

        if (songRequests.handle(event, prefix)) {
            return;
        }

        manager.handle(event, prefix);
    }
}

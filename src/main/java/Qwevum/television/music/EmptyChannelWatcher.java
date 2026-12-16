package Qwevum.television.music;

import Qwevum.television.music.lavaplayer.GuildMusicManager;
import Qwevum.television.music.lavaplayer.PlayerManager;
import Qwevum.television.settings.GuildSettings;
import com.sedmelluq.discord.lavaplayer.player.AudioPlayer;
import net.dv8tion.jda.api.JDA;
import net.dv8tion.jda.api.entities.Guild;
import net.dv8tion.jda.api.entities.GuildVoiceState;
import net.dv8tion.jda.api.entities.channel.middleman.AudioChannel;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.time.Duration;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.ScheduledFuture;
import java.util.concurrent.TimeUnit;

/**
 * Pauses the music when everyone leaves the bot's voice channel, resumes it if someone comes back,
 * and leaves the channel if nobody does within {@link #LEAVE_AFTER}. With 24/7 on ({@code !247}) it still pauses
 * and resumes, but never leaves.
 */
public final class EmptyChannelWatcher {
    private static final Logger LOGGER = LoggerFactory.getLogger(EmptyChannelWatcher.class);
    public static final Duration LEAVE_AFTER = Duration.ofMinutes(3);

    private final ScheduledExecutorService timer = Executors.newSingleThreadScheduledExecutor((runnable) -> {
        final Thread thread = new Thread(runnable, "empty-voice-channel-timer");
        thread.setDaemon(true);
        return thread;
    });
    // Guilds where the bot is alone, with the timer that makes it leave
    private final Map<Long, Pending> pending = new ConcurrentHashMap<>();
    private final GuildSettings settings;

    /**
     * @param leave      the timer that makes the bot leave, or null while 24/7 is on
     * @param pausedByUs whether the bot paused the music itself, so it only resumes music it paused
     */
    private record Pending(ScheduledFuture<?> leave, boolean pausedByUs) {}

    public EmptyChannelWatcher(GuildSettings settings) {
        this.settings = settings;
    }

    /** Call on every voice update in a guild: someone joined, left or moved. */
    public void check(Guild guild) {
        final AudioChannel channel = selfChannel(guild);

        if (channel == null) {
            cancel(guild.getIdLong());
            return;
        }

        if (hasListeners(channel)) {
            welcomeBack(guild);
        } else {
            startTimer(guild);
        }
    }

    private void startTimer(Guild guild) {
        final long guildId = guild.getIdLong();
        final JDA jda = guild.getJDA();

        this.pending.computeIfAbsent(guildId, (id) -> {
            final GuildMusicManager musicManager = PlayerManager.getInstance().getMusicManager(guild);
            final AudioPlayer player = musicManager.audioPlayer;
            final boolean pause = player.getPlayingTrack() != null && !player.isPaused();

            final boolean alwaysOn = this.settings.isAlwaysOn(guildId);

            if (pause) {
                player.setPaused(true);
                musicManager.panel.refresh();
                musicManager.panel.notice(MusicEmbeds.info("⏸️ Everyone left the voice channel, so I paused the music. "
                        + (alwaysOn ? "24/7 is on, so I'll stay here and play again when someone joins."
                        : "I'll leave in " + LEAVE_AFTER.toMinutes() + " minutes unless someone joins.")));
            }

            return new Pending(scheduleLeave(jda, guildId), pause);
        });
    }

    /** Starts the leave timer, or returns null while 24/7 is on. */
    private ScheduledFuture<?> scheduleLeave(JDA jda, long guildId) {
        if (this.settings.isAlwaysOn(guildId)) {
            return null;
        }

        return this.timer.schedule(() -> leaveIfStillAlone(jda, guildId), LEAVE_AFTER.toMillis(), TimeUnit.MILLISECONDS);
    }

    /** Call after 24/7 is turned on or off, to stop or start the leave timer. */
    public void alwaysOnChanged(Guild guild) {
        final long guildId = guild.getIdLong();
        final Pending old = this.pending.remove(guildId);

        if (old != null && old.leave() != null) {
            old.leave().cancel(false);
        }

        final AudioChannel channel = selfChannel(guild);

        if (channel == null || hasListeners(channel)) {
            return;
        }

        if (old == null) {
            startTimer(guild);
        } else {
            this.pending.put(guildId, new Pending(scheduleLeave(guild.getJDA(), guildId), old.pausedByUs()));
        }
    }

    private void welcomeBack(Guild guild) {
        final Pending removed = this.pending.remove(guild.getIdLong());

        if (removed == null) {
            return;
        }

        if (removed.leave() != null) {
            removed.leave().cancel(false);
        }

        final GuildMusicManager musicManager = PlayerManager.getInstance().getMusicManager(guild);

        if (removed.pausedByUs() && musicManager.audioPlayer.getPlayingTrack() != null && musicManager.audioPlayer.isPaused()) {
            musicManager.audioPlayer.setPaused(false);
            musicManager.panel.refresh();
            musicManager.panel.notice(MusicEmbeds.info("▶️ Welcome back! The music is playing again."));
        }
    }

    private void leaveIfStillAlone(JDA jda, long guildId) {
        try {
            final Guild guild = jda.getGuildById(guildId);
            final AudioChannel channel = guild == null ? null : selfChannel(guild);

            // 24/7 was turned on after the timer started
            if (this.settings.isAlwaysOn(guildId)) {
                return;
            }

            this.pending.remove(guildId);

            // Someone came back, or the bot already left, between the timer firing and now
            if (guild == null || channel == null || hasListeners(channel)) {
                return;
            }

            LOGGER.info("Leaving the voice channel in {} because nobody was listening", guild.getName());
            PlayerManager.getInstance().getMusicManager(guild)
                    .stop("👋 Nobody was listening for " + LEAVE_AFTER.toMinutes() + " minutes, so I left the voice channel.");
            guild.getAudioManager().closeAudioConnection();
        } catch (RuntimeException e) {
            // An exception would silently end this run of the timer; log it instead
            LOGGER.warn("Could not leave an empty voice channel", e);
        }
    }

    private void cancel(long guildId) {
        final Pending removed = this.pending.remove(guildId);

        if (removed != null && removed.leave() != null) {
            removed.leave().cancel(false);
        }
    }

    private static AudioChannel selfChannel(Guild guild) {
        final GuildVoiceState state = guild.getSelfMember().getVoiceState();
        return state == null ? null : state.getChannel();
    }

    /** Other bots don't count as listeners. */
    private static boolean hasListeners(AudioChannel channel) {
        return channel.getMembers().stream().anyMatch((member) -> !member.getUser().isBot());
    }
}

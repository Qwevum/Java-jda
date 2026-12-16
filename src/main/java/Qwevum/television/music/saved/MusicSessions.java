package Qwevum.television.music.saved;

import Qwevum.television.music.DaveSupport;
import Qwevum.television.music.MusicEmbeds;
import Qwevum.television.music.lavaplayer.GuildMusicManager;
import Qwevum.television.music.lavaplayer.LoopMode;
import Qwevum.television.music.lavaplayer.PlayerManager;
import Qwevum.television.settings.GuildSettings;
import Qwevum.television.util.JsonFiles;
import com.sedmelluq.discord.lavaplayer.track.AudioTrack;
import net.dv8tion.jda.api.JDA;
import net.dv8tion.jda.api.Permission;
import net.dv8tion.jda.api.entities.Guild;
import net.dv8tion.jda.api.entities.GuildVoiceState;
import net.dv8tion.jda.api.entities.channel.middleman.AudioChannel;
import net.dv8tion.jda.api.utils.data.DataArray;
import net.dv8tion.jda.api.utils.data.DataObject;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.ScheduledFuture;
import java.util.concurrent.TimeUnit;

/**
 * Keeps what each server is listening to in {@code data/music-sessions.json}, so the music picks up where it
 * left off after the bot restarts: the voice channel, the song and how far into it, the queue, volume, loop and
 * AutoPlay. It saves a few seconds after the music changes, every 30 seconds (for the song's position) and on
 * {@code !shutdown}.
 */
public final class MusicSessions {
    private static final Logger LOGGER = LoggerFactory.getLogger(MusicSessions.class);
    private static final Path FILE = Path.of("data", "music-sessions.json");
    private static final int MAX_QUEUE = 500;
    private static final long CHANGE_DELAY_MS = 3_000;
    private static final long SAVE_EVERY_MS = 30_000;

    private static final ScheduledExecutorService TIMER = Executors.newSingleThreadScheduledExecutor((runnable) -> {
        final Thread thread = new Thread(runnable, "music-session-saver");
        thread.setDaemon(true);
        return thread;
    });

    private static volatile JDA jda;
    private static volatile GuildSettings settings;
    private static ScheduledFuture<?> pendingSave;
    private static String lastWritten;
    private static boolean started;

    private MusicSessions() {}

    /**
     * Resumes the saved sessions and starts saving. Call once JDA is ready; later calls (after a reconnect) do
     * nothing.
     */
    public static synchronized void start(JDA readyJda, GuildSettings guildSettings) {
        if (started) {
            return;
        }

        started = true;
        jda = readyJda;
        settings = guildSettings;

        resumeAll();
        TIMER.scheduleWithFixedDelay(MusicSessions::saveQuietly, SAVE_EVERY_MS, SAVE_EVERY_MS, TimeUnit.MILLISECONDS);
    }

    /** Saves a few seconds from now, so a burst of changes (a playlist being queued) is written once. */
    public static synchronized void changed() {
        if (jda == null || (pendingSave != null && !pendingSave.isDone())) {
            return;
        }

        pendingSave = TIMER.schedule(MusicSessions::saveQuietly, CHANGE_DELAY_MS, TimeUnit.MILLISECONDS);
    }

    /** Saves right away, for {@code !shutdown}. */
    public static void saveNow() {
        saveQuietly();
    }

    private static void saveQuietly() {
        try {
            save();
        } catch (Exception e) {
            // An exception would stop the 30-second saves; log it instead
            LOGGER.warn("Couldn't save the music sessions", e);
        }
    }

    private static synchronized void save() throws Exception {
        final JDA current = jda;

        // While reconnecting, the bot looks like it's in no voice channels; saving then would forget everything
        if (current == null || current.getStatus() != JDA.Status.CONNECTED) {
            return;
        }

        final DataArray sessions = DataArray.empty();

        for (GuildMusicManager musicManager : PlayerManager.getInstance().musicManagers()) {
            final DataObject session = snapshot(current, musicManager);

            if (session != null) {
                sessions.add(session);
            }
        }

        final String json = DataObject.empty().put("sessions", sessions).toString();

        if (!json.equals(lastWritten)) {
            JsonFiles.write(FILE, json);
            lastWritten = json;
        }
    }

    private static DataObject snapshot(JDA current, GuildMusicManager musicManager) {
        final Guild guild = current.getGuildById(musicManager.guildId);
        final AudioChannel voice = guild == null ? null : selfChannel(guild);

        if (voice == null) {
            return null;
        }

        final AudioTrack playing = musicManager.audioPlayer.getPlayingTrack();
        final boolean alwaysOn = settings != null && settings.isAlwaysOn(guild.getIdLong());

        if (playing == null && musicManager.scheduler.queue.isEmpty() && !alwaysOn) {
            return null;
        }

        final PlayerManager playerManager = PlayerManager.getInstance();
        final DataArray queue = DataArray.empty();
        int count = 0;

        for (AudioTrack track : musicManager.scheduler.queue) {
            if (count++ >= MAX_QUEUE) {
                break;
            }
            queue.add(playerManager.save(track).toJson());
        }

        final DataObject session = DataObject.empty()
                .put("guild", guild.getId())
                .put("voice_channel", voice.getId())
                .put("text_channel", Long.toString(musicManager.panel.channelId()))
                .put("volume", musicManager.audioPlayer.getVolume())
                .put("loop", musicManager.scheduler.loop.name())
                .put("autoplay", musicManager.scheduler.autoPlay)
                .put("paused", musicManager.audioPlayer.isPaused())
                .put("queue", queue);

        if (playing != null) {
            session.put("current", playerManager.save(playing).toJson());
            session.put("position", playing.isSeekable() ? playing.getPosition() : 0);
        }

        return session;
    }

    private static void resumeAll() {
        final DataArray sessions = JsonFiles.read(FILE).optArray("sessions").orElseGet(DataArray::empty);

        for (int i = 0; i < sessions.length(); i++) {
            try {
                resume(sessions.getObject(i));
            } catch (Exception e) {
                LOGGER.warn("Couldn't pick up a saved music session", e);
            }
        }
    }

    private static void resume(DataObject session) {
        final Guild guild = jda.getGuildById(session.getString("guild"));

        if (guild == null) {
            return;
        }

        final AudioChannel voice = guild.getChannelById(AudioChannel.class, session.getString("voice_channel"));
        final boolean alwaysOn = settings != null && settings.isAlwaysOn(guild.getIdLong());

        // Nobody to play for: don't rejoin unless the server asked the bot to stay
        if (voice == null || !DaveSupport.isAvailable()
                || (!alwaysOn && voice.getMembers().stream().noneMatch((member) -> !member.getUser().isBot()))
                || !guild.getSelfMember().hasPermission(voice, Permission.VOICE_CONNECT, Permission.VOICE_SPEAK)) {
            return;
        }

        final PlayerManager playerManager = PlayerManager.getInstance();
        final GuildMusicManager musicManager = playerManager.getMusicManager(guild);
        final List<SavedTrack> saved = new ArrayList<>();
        final DataArray queue = session.getArray("queue");
        final long position = session.getLong("position", 0);
        final boolean hasCurrent = session.hasKey("current") && !session.isNull("current");

        if (hasCurrent) {
            saved.add(SavedTrack.fromJson(session.getObject("current")));
        }
        for (int i = 0; i < queue.length(); i++) {
            saved.add(SavedTrack.fromJson(queue.getObject(i)));
        }

        guild.getAudioManager().openAudioConnection(voice);
        musicManager.panel.setChannel(Long.parseLong(session.getString("text_channel", "0")));
        musicManager.audioPlayer.setVolume(session.getInt("volume", 100));

        final LoopMode loop = LoopMode.parse(session.getString("loop", "OFF"));
        musicManager.scheduler.loop = loop == null ? LoopMode.OFF : loop;
        musicManager.scheduler.autoPlay = session.getBoolean("autoplay", false);

        if (saved.isEmpty()) {
            LOGGER.info("Rejoined the voice channel in {} (24/7 is on)", guild.getName());
            return;
        }

        playerManager.restore(musicManager, saved).thenAccept((tracks) -> {
            if (tracks.isEmpty()) {
                return;
            }

            final AudioTrack first = tracks.get(0);

            if (hasCurrent && position > 0 && first.isSeekable()) {
                first.setPosition(position);
            }

            musicManager.audioPlayer.setPaused(session.getBoolean("paused", false));
            musicManager.scheduler.queueAll(new ArrayList<>(tracks), false);
            musicManager.panel.notice(MusicEmbeds.info("🔄 I restarted, so I picked up where we left off with `"
                    + tracks.size() + "` songs."));
            LOGGER.info("Picked up the music in {} with {} songs", guild.getName(), tracks.size());
        }).exceptionally((error) -> {
            LOGGER.warn("Couldn't load the saved songs for {}", guild.getName(), error);
            return null;
        });
    }

    private static AudioChannel selfChannel(Guild guild) {
        final GuildVoiceState state = guild.getSelfMember().getVoiceState();
        return state == null ? null : state.getChannel();
    }
}

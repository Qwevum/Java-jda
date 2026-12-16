package Qwevum.television.settings;

import Qwevum.television.util.JsonFiles;
import net.dv8tion.jda.api.utils.data.DataObject;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.OptionalLong;
import java.util.Set;

/**
 * Per-server settings that admins change with commands, kept in a small JSON file so they survive restarts:
 * <pre>{"guilds": {"server id": {"welcome": "channel id" or "off", "music": "channel id", "always_on": true}}}</pre>
 * Servers that never changed anything aren't in the file.
 */
public final class GuildSettings {
    private static final Logger LOGGER = LoggerFactory.getLogger(GuildSettings.class);
    private static final String OFF = "off";

    private final Path file;
    private final Map<Long, WelcomeChannel> welcome = new HashMap<>();
    // The song request channel of each server that set one
    private final Map<Long, Long> music = new HashMap<>();
    // Servers with 24/7 mode on: the bot stays in voice when it's empty and rejoins after a restart
    private final Set<Long> alwaysOn = new HashSet<>();

    private GuildSettings(Path file) {
        this.file = file;
    }

    /**
     * Reads the settings file. A missing file means nothing has been set yet. A file that can't be read is
     * copied to "*.broken" so it isn't lost, and the bot starts with defaults.
     */
    public static GuildSettings load(Path file) {
        final GuildSettings settings = new GuildSettings(file);

        if (!Files.exists(file)) {
            return settings;
        }

        try {
            final DataObject guilds = DataObject.fromJson(Files.readString(file))
                    .optObject("guilds").orElseGet(DataObject::empty);

            for (String guildId : guilds.keys()) {
                final DataObject guild = guilds.getObject(guildId);
                final String welcome = guild.getString("welcome", null);
                final String music = guild.getString("music", null);

                if (welcome != null) {
                    settings.welcome.put(Long.parseLong(guildId),
                            welcome.equals(OFF) ? WelcomeChannel.OFF : WelcomeChannel.chosen(Long.parseLong(welcome)));
                }

                if (music != null) {
                    settings.music.put(Long.parseLong(guildId), Long.parseLong(music));
                }

                if (guild.getBoolean("always_on", false)) {
                    settings.alwaysOn.add(Long.parseLong(guildId));
                }
            }

            LOGGER.info("Loaded settings for {} servers from {}", guilds.keys().size(), file);
        } catch (Exception e) {
            settings.welcome.clear();
            settings.music.clear();
            settings.alwaysOn.clear();
            final Path backup = file.resolveSibling(file.getFileName() + ".broken");
            LOGGER.error("Couldn't read {}, starting with default settings. The old file was copied to {}",
                    file, backup, e);

            try {
                Files.copy(file, backup, StandardCopyOption.REPLACE_EXISTING);
            } catch (IOException copyError) {
                LOGGER.error("Couldn't copy {} to {}", file, backup, copyError);
            }
        }

        return settings;
    }

    public synchronized WelcomeChannel welcomeChannel(long guildId) {
        return this.welcome.getOrDefault(guildId, WelcomeChannel.GENERAL);
    }

    /** Changes a server's welcome channel and saves the file. The change is kept in memory even if saving fails. */
    public synchronized void setWelcomeChannel(long guildId, WelcomeChannel channel) throws IOException {
        if (channel instanceof WelcomeChannel.General) {
            this.welcome.remove(guildId);
        } else {
            this.welcome.put(guildId, channel);
        }

        save();
    }

    /** The server's song request channel, if it set one. */
    public synchronized OptionalLong musicChannel(long guildId) {
        final Long channelId = this.music.get(guildId);
        return channelId == null ? OptionalLong.empty() : OptionalLong.of(channelId);
    }

    /** Sets the server's song request channel, or turns it off with an empty value, and saves the file. */
    public synchronized void setMusicChannel(long guildId, OptionalLong channelId) throws IOException {
        if (channelId.isPresent()) {
            this.music.put(guildId, channelId.getAsLong());
        } else {
            this.music.remove(guildId);
        }

        save();
    }

    /** Whether the server has 24/7 mode on. */
    public synchronized boolean isAlwaysOn(long guildId) {
        return this.alwaysOn.contains(guildId);
    }

    /** Turns 24/7 mode on or off for the server and saves the file. */
    public synchronized void setAlwaysOn(long guildId, boolean on) throws IOException {
        if (on) {
            this.alwaysOn.add(guildId);
        } else {
            this.alwaysOn.remove(guildId);
        }

        save();
    }

    private void save() throws IOException {
        final DataObject guilds = DataObject.empty();
        final Set<Long> guildIds = new HashSet<>(this.welcome.keySet());

        guildIds.addAll(this.music.keySet());
        guildIds.addAll(this.alwaysOn);

        for (long guildId : guildIds) {
            final DataObject guild = DataObject.empty();
            final WelcomeChannel welcome = this.welcome.get(guildId);
            final Long music = this.music.get(guildId);

            if (welcome != null) {
                guild.put("welcome", welcome instanceof WelcomeChannel.Chosen chosen ? Long.toString(chosen.channelId()) : OFF);
            }

            if (music != null) {
                guild.put("music", Long.toString(music));
            }

            if (this.alwaysOn.contains(guildId)) {
                guild.put("always_on", true);
            }

            guilds.put(Long.toString(guildId), guild);
        }

        // Written to a temporary file first, so a crash halfway through never leaves a half-written settings file
        JsonFiles.write(this.file, DataObject.empty().put("guilds", guilds).toPrettyString());
    }
}

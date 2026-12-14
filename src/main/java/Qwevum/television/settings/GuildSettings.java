package Qwevum.television.settings;

import net.dv8tion.jda.api.utils.data.DataObject;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.HashMap;
import java.util.Map;

/**
 * Per-server settings that admins change with commands, kept in a small JSON file so they survive restarts:
 * <pre>{"guilds": {"server id": {"welcome": "channel id" or "off"}}}</pre>
 * Servers that never changed anything aren't in the file.
 */
public final class GuildSettings {
    private static final Logger LOGGER = LoggerFactory.getLogger(GuildSettings.class);
    private static final String OFF = "off";

    private final Path file;
    private final Map<Long, WelcomeChannel> welcome = new HashMap<>();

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
                final String value = guilds.getObject(guildId).getString("welcome", null);

                if (value == null) {
                    continue;
                }

                settings.welcome.put(Long.parseLong(guildId),
                        value.equals(OFF) ? WelcomeChannel.OFF : WelcomeChannel.chosen(Long.parseLong(value)));
            }

            LOGGER.info("Loaded settings for {} servers from {}", settings.welcome.size(), file);
        } catch (Exception e) {
            settings.welcome.clear();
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

    private void save() throws IOException {
        final DataObject guilds = DataObject.empty();

        this.welcome.forEach((guildId, channel) -> guilds.put(Long.toString(guildId), DataObject.empty().put("welcome",
                channel instanceof WelcomeChannel.Chosen chosen ? Long.toString(chosen.channelId()) : OFF)));

        final Path parent = this.file.toAbsolutePath().getParent();

        if (parent != null) {
            Files.createDirectories(parent);
        }

        // Write a temporary file first, so a crash halfway through never leaves a half-written settings file
        final Path temp = this.file.resolveSibling(this.file.getFileName() + ".tmp");
        Files.writeString(temp, DataObject.empty().put("guilds", guilds).toPrettyString());

        try {
            Files.move(temp, this.file, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
        } catch (AtomicMoveNotSupportedException e) {
            Files.move(temp, this.file, StandardCopyOption.REPLACE_EXISTING);
        }
    }
}

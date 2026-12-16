package Qwevum.television.settings;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.OptionalLong;

import static org.junit.jupiter.api.Assertions.*;

class GuildSettingsTest {
    private static final long SERVER = 111L;
    private static final long OTHER_SERVER = 222L;

    @TempDir
    Path dir;

    @Test
    void defaultsToGeneralWhenNothingWasSet() {
        GuildSettings settings = GuildSettings.load(dir.resolve("settings.json"));

        assertEquals(WelcomeChannel.GENERAL, settings.welcomeChannel(SERVER));
    }

    @Test
    void choicesSurviveARestart() throws Exception {
        Path file = dir.resolve("data").resolve("settings.json");
        GuildSettings settings = GuildSettings.load(file);

        settings.setWelcomeChannel(SERVER, WelcomeChannel.chosen(333L));
        settings.setWelcomeChannel(OTHER_SERVER, WelcomeChannel.OFF);

        GuildSettings reloaded = GuildSettings.load(file);
        assertEquals(WelcomeChannel.chosen(333L), reloaded.welcomeChannel(SERVER));
        assertEquals(WelcomeChannel.OFF, reloaded.welcomeChannel(OTHER_SERVER));
        assertFalse(Files.exists(dir.resolve("data").resolve("settings.json.tmp")));
    }

    @Test
    void resetGoesBackToGeneral() throws Exception {
        Path file = dir.resolve("settings.json");
        GuildSettings settings = GuildSettings.load(file);

        settings.setWelcomeChannel(SERVER, WelcomeChannel.OFF);
        settings.setWelcomeChannel(SERVER, WelcomeChannel.GENERAL);

        assertEquals(WelcomeChannel.GENERAL, GuildSettings.load(file).welcomeChannel(SERVER));
    }

    @Test
    void brokenFileIsKeptAndDefaultsAreUsed() throws Exception {
        Path file = dir.resolve("settings.json");
        Files.writeString(file, "{ this is not json");

        GuildSettings settings = GuildSettings.load(file);

        assertEquals(WelcomeChannel.GENERAL, settings.welcomeChannel(SERVER));
        assertEquals("{ this is not json", Files.readString(dir.resolve("settings.json.broken")));
    }

    @Test
    void musicChannelIsSavedAlongsideTheWelcomeChannel() throws Exception {
        Path file = dir.resolve("settings.json");
        GuildSettings settings = GuildSettings.load(file);

        assertEquals(OptionalLong.empty(), settings.musicChannel(SERVER));

        settings.setWelcomeChannel(SERVER, WelcomeChannel.chosen(333L));
        settings.setMusicChannel(SERVER, OptionalLong.of(444L));
        settings.setMusicChannel(OTHER_SERVER, OptionalLong.of(555L));

        GuildSettings reloaded = GuildSettings.load(file);
        assertEquals(WelcomeChannel.chosen(333L), reloaded.welcomeChannel(SERVER));
        assertEquals(OptionalLong.of(444L), reloaded.musicChannel(SERVER));
        assertEquals(OptionalLong.of(555L), reloaded.musicChannel(OTHER_SERVER));
        assertEquals(WelcomeChannel.GENERAL, reloaded.welcomeChannel(OTHER_SERVER));
    }

    @Test
    void turningTheMusicChannelOffForgetsIt() throws Exception {
        Path file = dir.resolve("settings.json");
        GuildSettings settings = GuildSettings.load(file);

        settings.setMusicChannel(SERVER, OptionalLong.of(444L));
        settings.setMusicChannel(SERVER, OptionalLong.empty());

        assertEquals(OptionalLong.empty(), GuildSettings.load(file).musicChannel(SERVER));
    }

    @Test
    void alwaysOnSurvivesARestart() throws Exception {
        Path file = dir.resolve("settings.json");
        GuildSettings settings = GuildSettings.load(file);

        assertFalse(settings.isAlwaysOn(SERVER));
        settings.setAlwaysOn(SERVER, true);

        GuildSettings reloaded = GuildSettings.load(file);
        assertTrue(reloaded.isAlwaysOn(SERVER));
        assertFalse(reloaded.isAlwaysOn(OTHER_SERVER));

        reloaded.setAlwaysOn(SERVER, false);
        assertFalse(GuildSettings.load(file).isAlwaysOn(SERVER));
    }
}

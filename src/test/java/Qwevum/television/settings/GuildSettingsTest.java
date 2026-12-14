package Qwevum.television.settings;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Files;
import java.nio.file.Path;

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
}

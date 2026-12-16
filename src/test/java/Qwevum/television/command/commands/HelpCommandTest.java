package Qwevum.television.command.commands;

import Qwevum.television.CommandManager;
import Qwevum.television.command.HelpCategory;
import Qwevum.television.command.ICommand;
import Qwevum.television.settings.GuildSettings;
import net.dv8tion.jda.api.entities.MessageEmbed;
import org.junit.jupiter.api.Test;

import java.nio.file.Path;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class HelpCommandTest {
    private static final List<ICommand> COMMANDS =
            new CommandManager(GuildSettings.load(Path.of("no-such-dir", "settings.json"))).getCommands();

    @Test
    void everyCommandHasASectionSummaryAndUsage() {
        for (ICommand command : COMMANDS) {
            final String name = command.getName();

            assertNotEquals(HelpCategory.OTHER, command.getCategory(), name + " has no !help section");
            assertFalse(command.getSummary().isBlank(), name + " has no summary");
            assertFalse(command.getHelp().isBlank(), name + " has no description");
            assertFalse(command.getUsage().isEmpty(), name + " has no usage");

            // Usage and examples start with the command's name; !help adds the prefix itself
            for (String line : command.getUsage()) {
                assertTrue(line.startsWith(name), name + " usage doesn't start with its name: " + line);
            }
            for (String line : command.getExamples()) {
                assertTrue(line.startsWith(name), name + " example doesn't start with its name: " + line);
            }
        }
    }

    @Test
    void overviewListsEveryCommandWithinDiscordsLimits() {
        // Building the embed throws if a field is over 1024 characters
        final MessageEmbed embed = HelpCommand.overview(COMMANDS, "!", "Television");

        assertTrue(embed.isSendable(), "the !help embed is over Discord's 6000 character limit");

        final String text = embed.getFields().stream().map(MessageEmbed.Field::getValue).reduce("", String::concat);
        for (ICommand command : COMMANDS) {
            assertTrue(text.contains("`!" + command.getUsage().get(0) + "`"), command.getName() + " is missing from !help");
        }
    }

    @Test
    void overviewGroupsCommandsBySectionInOrder() {
        final List<String> headings = HelpCommand.overview(COMMANDS, "!", "Television").getFields().stream()
                .map(MessageEmbed.Field::getName)
                .toList();

        assertEquals(List.of(
                HelpCategory.PLAYING.heading(),
                HelpCategory.QUEUE.heading(),
                HelpCategory.SONG_INFO.heading(),
                "🎛️ Music features",
                HelpCategory.FUN.heading(),
                HelpCategory.SETTINGS.heading(),
                HelpCategory.INFO.heading()), headings);
    }

    @Test
    void overviewUsesTheConfiguredPrefix() {
        final MessageEmbed embed = HelpCommand.overview(COMMANDS, "tv!", "Television");

        assertTrue(String.valueOf(embed.getDescription()).contains("`tv!help <command>`"));
        assertTrue(String.valueOf(embed.getFields().get(0).getValue()).contains("`tv!play <link or search>`"));
    }

    @Test
    void detailsShowUsageExamplesAndAliases() {
        for (ICommand command : COMMANDS) {
            assertTrue(HelpCommand.details(command, "!").isSendable(), command.getName());
        }

        final MessageEmbed remove = HelpCommand.details(command("remove"), "!");

        assertEquals("📜 !remove  ·  Queue", remove.getTitle());
        assertEquals(List.of("Usage", "Examples", "Also works as"),
                remove.getFields().stream().map(MessageEmbed.Field::getName).toList());
        assertEquals("`!remove 3`", remove.getFields().get(1).getValue());
        assertEquals("`!rm`", remove.getFields().get(2).getValue());
    }

    @Test
    void suggestsCommandsForTypos() {
        assertEquals(List.of("play"), HelpCommand.suggest("plya", COMMANDS));
        assertEquals(List.of("volume"), HelpCommand.suggest("volum", COMMANDS));
        assertEquals(List.of("musicchannel"), HelpCommand.suggest("music", COMMANDS));
        assertTrue(HelpCommand.suggest("pizza", COMMANDS).isEmpty());
    }

    @Test
    void countsSwappedLettersAsOneTypo() {
        assertEquals(0, HelpCommand.distance("skip", "skip"));
        assertEquals(1, HelpCommand.distance("sikp", "skip"));
        assertEquals(1, HelpCommand.distance("ski", "skip"));
        assertEquals(3, HelpCommand.distance("abc", ""));
    }

    private static ICommand command(String name) {
        return COMMANDS.stream().filter((it) -> it.getName().equals(name)).findFirst().orElseThrow();
    }
}

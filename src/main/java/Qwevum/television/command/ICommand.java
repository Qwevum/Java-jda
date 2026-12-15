package Qwevum.television.command;

import java.util.List;

public interface ICommand {
    void handle(CommandContext ctx);

    String getName();

    /** What the command does, in full sentences. {@code !help <command>} shows it. */
    String getHelp();

    /** One short line for the {@code !help} list. Defaults to the first line of {@link #getHelp()}. */
    default String getSummary() {
        return getHelp().lines().findFirst().orElse("");
    }

    /** The {@code !help} section the command is listed in. */
    default HelpCategory getCategory() {
        return HelpCategory.OTHER;
    }

    /**
     * The ways to type the command, without the prefix, like {@code "play <link or search>"}. The first one is
     * shown in the {@code !help} list. {@code <...>} is needed and {@code [...]} is optional.
     */
    default List<String> getUsage() {
        return List.of(getName());
    }

    /** Example uses, without the prefix, like {@code "move 5 1"}. */
    default List<String> getExamples() {
        return List.of();
    }

    default List<String> getAliases() {
        return List.of();
    }
}

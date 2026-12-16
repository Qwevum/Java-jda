package Qwevum.television.command.commands;

import Qwevum.television.CommandManager;
import Qwevum.television.Config;
import Qwevum.television.command.CommandContext;
import Qwevum.television.command.HelpCategory;
import Qwevum.television.command.ICommand;
import Qwevum.television.music.MusicEmbeds;
import net.dv8tion.jda.api.EmbedBuilder;
import net.dv8tion.jda.api.entities.MessageEmbed;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.stream.Collectors;
import java.util.stream.Stream;

/** {@code !help}: what the bot can do, grouped by topic, or how to use one command. */
public class HelpCommand implements ICommand {
    /** How many letters a typo may be off by and still be suggested. */
    private static final int MAX_TYPO_DISTANCE = 2;

    private final CommandManager manager;

    public HelpCommand(CommandManager manager) {
        this.manager = manager;
    }

    @Override
    public void handle(CommandContext ctx) {
        final String prefix = Config.prefix();

        if (ctx.getArgs().isEmpty()) {
            final String botName = ctx.getJDA().getSelfUser().getName();
            ctx.getChannel().sendMessageEmbeds(overview(this.manager.getCommands(), prefix, botName)).queue();
            return;
        }

        // Accept "!help !play" as well as "!help play"
        String search = ctx.getArgs().get(0);
        if (search.startsWith(prefix)) {
            search = search.substring(prefix.length());
        }

        final ICommand command = this.manager.getCommand(search);

        if (command != null) {
            ctx.getChannel().sendMessageEmbeds(details(command, prefix)).queue();
            return;
        }

        final List<String> suggestions = suggest(search, this.manager.getCommands());
        final StringBuilder text = new StringBuilder("There's no command called `").append(search).append("`.");

        if (!suggestions.isEmpty()) {
            text.append(" Did you mean ")
                    .append(suggestions.stream().map((name) -> "`" + prefix + name + "`").collect(Collectors.joining(" or ")))
                    .append("?");
        }

        text.append("\nType `").append(prefix).append("help` to see everything I can do.");
        ctx.getChannel().sendMessageEmbeds(MusicEmbeds.error(text.toString())).queue();
    }

    /** The full {@code !help} list: one field per section, plus what the music player does by itself. */
    static MessageEmbed overview(List<ICommand> commands, String prefix, String botName) {
        final EmbedBuilder embed = MusicEmbeds.base()
                .setTitle("📺 " + botName + ": what I can do")
                .setDescription("I play music in voice channels, run trivia games, post jokes and memes, "
                        + "and welcome new members.\nType `" + prefix + "help <command>` to see how to use any command.");

        for (HelpCategory category : HelpCategory.values()) {
            final String lines = commands.stream()
                    .filter((command) -> command.getCategory() == category)
                    .map((command) -> "`" + prefix + command.getUsage().get(0) + "` – " + command.getSummary())
                    .collect(Collectors.joining("\n"));

            if (!lines.isEmpty()) {
                embed.addField(category.heading(), lines, false);
            }

            // The things the music player does without a command go right after the music commands
            if (category == HelpCategory.SONG_INFO) {
                embed.addField("🎛️ Music features", musicFeatures(prefix), false);
            }
        }

        return embed.build();
    }

    private static String musicFeatures(String prefix) {
        return "• **Music panel**: every song gets a panel with buttons for pause, skip, back, shuffle, loop "
                + "(song or whole queue), volume, stop and the playlist. 🎤 Lyrics shows them just to you, "
                + "and 📌 Save song sends the song to your DMs\n"
                + "• **AutoPlay**: when the queue runs out, I keep playing similar songs\n"
                + "• **Song request channel**: in the channel set with `" + prefix + "musicchannel`, "
                + "just type a song name. No command needed\n"
                + "• **Saved playlists**: `" + prefix + "playlist save` keeps the queue to play again any time\n"
                + "• **Picks up after a restart**: the song, queue and position come back when I do\n"
                + "• If everyone leaves, I pause. If nobody comes back within 3 minutes, I leave, unless `"
                + prefix + "247` is on, which also brings me back to the channel after a restart";
    }

    /** {@code !help <command>}: what one command does, how to type it, and examples. */
    static MessageEmbed details(ICommand command, String prefix) {
        final HelpCategory category = command.getCategory();
        final EmbedBuilder embed = MusicEmbeds.base()
                .setTitle(category.emoji() + " " + prefix + command.getName() + "  ·  " + category.title())
                .setDescription(command.getHelp());

        embed.addField("Usage", code(command.getUsage(), prefix), false);

        if (!command.getExamples().isEmpty()) {
            embed.addField("Examples", code(command.getExamples(), prefix), false);
        }

        if (!command.getAliases().isEmpty()) {
            embed.addField("Also works as", command.getAliases().stream()
                    .map((alias) -> "`" + prefix + alias + "`")
                    .collect(Collectors.joining(", ")), false);
        }

        embed.setFooter("<...> is needed, [...] is optional");
        return embed.build();
    }

    private static String code(List<String> lines, String prefix) {
        return lines.stream().map((line) -> "`" + prefix + line + "`").collect(Collectors.joining("\n"));
    }

    /**
     * Command names close to a mistyped one: names that start with it, or are at most a couple of letters
     * off from it or from one of their aliases. Only the closest matches, at most three.
     */
    static List<String> suggest(String search, List<ICommand> commands) {
        final String typed = search.toLowerCase(Locale.ROOT);
        final List<Suggestion> found = new ArrayList<>();

        for (ICommand command : commands) {
            final int distance = Stream.concat(Stream.of(command.getName()), command.getAliases().stream())
                    .mapToInt((name) -> name.startsWith(typed) && typed.length() >= 2 ? 1 : distance(typed, name))
                    .min()
                    .orElse(Integer.MAX_VALUE);

            if (distance <= MAX_TYPO_DISTANCE) {
                found.add(new Suggestion(command.getName(), distance));
            }
        }

        // Only the closest matches, so short aliases like "pl" don't crowd out the obvious one
        final int closest = found.stream().mapToInt(Suggestion::distance).min().orElse(0);

        return found.stream()
                .filter((suggestion) -> suggestion.distance() == closest)
                .limit(3)
                .map(Suggestion::name)
                .toList();
    }

    private record Suggestion(String name, int distance) {}

    /** How many letters to add, remove, change or swap to turn one word into the other. */
    static int distance(String a, String b) {
        final int[][] d = new int[a.length() + 1][b.length() + 1];

        for (int i = 0; i <= a.length(); i++) {
            d[i][0] = i;
        }
        for (int j = 0; j <= b.length(); j++) {
            d[0][j] = j;
        }

        for (int i = 1; i <= a.length(); i++) {
            for (int j = 1; j <= b.length(); j++) {
                final int cost = a.charAt(i - 1) == b.charAt(j - 1) ? 0 : 1;
                d[i][j] = Math.min(Math.min(d[i - 1][j] + 1, d[i][j - 1] + 1), d[i - 1][j - 1] + cost);

                // Two letters typed the wrong way round, like "plya"
                if (i > 1 && j > 1 && a.charAt(i - 1) == b.charAt(j - 2) && a.charAt(i - 2) == b.charAt(j - 1)) {
                    d[i][j] = Math.min(d[i][j], d[i - 2][j - 2] + 1);
                }
            }
        }

        return d[a.length()][b.length()];
    }

    @Override
    public String getName() {
        return "help";
    }

    @Override
    public String getHelp() {
        return "Shows what I can do, grouped by topic. Name a command to see what it does, how to type it, "
                + "and examples.";
    }

    @Override
    public String getSummary() {
        return "This list, or details on one command";
    }

    @Override
    public HelpCategory getCategory() {
        return HelpCategory.INFO;
    }

    @Override
    public List<String> getUsage() {
        return List.of("help [command]");
    }

    @Override
    public List<String> getExamples() {
        return List.of("help play");
    }

    @Override
    public List<String> getAliases() {
        return List.of("commands", "cmds", "commandlist");
    }
}

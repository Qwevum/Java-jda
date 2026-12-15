package Qwevum.television.command.commands;

import Qwevum.television.command.CommandContext;
import Qwevum.television.command.HelpCategory;
import Qwevum.television.command.ICommand;
import Qwevum.television.util.Embeds;
import Qwevum.television.util.Http;
import net.dv8tion.jda.api.entities.MessageEmbed;
import net.dv8tion.jda.api.entities.channel.middleman.MessageChannel;
import net.dv8tion.jda.api.utils.data.DataObject;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class JokeCommand implements ICommand {
    private static final Logger LOGGER = LoggerFactory.getLogger(JokeCommand.class);
    // JokeAPI (jokeapi.dev): safe mode plus every content flag blocked keeps jokes server-friendly
    private static final String URL = "https://v2.jokeapi.dev/joke/Any"
            + "?blacklistFlags=nsfw,religious,political,racist,sexist,explicit&safe-mode";

    @Override
    public void handle(CommandContext ctx) {
        final MessageChannel channel = ctx.getChannel();

        Http.getJson(URL).thenAccept((json) -> channel.sendMessageEmbeds(toEmbed(json)).queue())
                .exceptionally((error) -> {
                    LOGGER.warn("Joke API request failed: {}", error.toString());
                    channel.sendMessage("I couldn't get a joke right now, try again later.").queue();
                    return null;
                });
    }

    /** Turns a JokeAPI answer into an embed. A two-part joke hides its punchline behind a spoiler. */
    static MessageEmbed toEmbed(DataObject json) {
        if (json.getBoolean("error", true)) {
            throw new IllegalStateException("JokeAPI returned an error: " + json.getString("message", "no message"));
        }

        final String text = json.getString("type", "").equals("twopart")
                ? json.getString("setup") + "\n\n||" + json.getString("delivery") + "||"
                : json.getString("joke");

        return Embeds.defaultEmbed()
                .setTitle("😂 " + json.getString("category", "Joke") + " joke")
                .setDescription(text)
                .build();
    }

    @Override
    public String getName() {
        return "joke";
    }

    @Override
    public String getHelp() {
        return "Tells a random joke from JokeAPI, with safe mode on. Two-part jokes hide the punchline behind a spoiler.";
    }

    @Override
    public String getSummary() {
        return "A random clean joke (the punchline is a spoiler)";
    }

    @Override
    public HelpCategory getCategory() {
        return HelpCategory.FUN;
    }
}

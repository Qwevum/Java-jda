package Qwevum.television.command.commands;

import Qwevum.television.Config;
import Qwevum.television.command.CommandContext;
import Qwevum.television.command.HelpCategory;
import Qwevum.television.command.ICommand;
import Qwevum.television.util.Embeds;
import Qwevum.television.util.Http;
import net.dv8tion.jda.api.entities.MessageEmbed;
import net.dv8tion.jda.api.entities.channel.middleman.MessageChannel;
import net.dv8tion.jda.api.utils.data.DataArray;
import net.dv8tion.jda.api.utils.data.DataObject;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.List;

public class MemeCommand implements ICommand {
    private static final Logger LOGGER = LoggerFactory.getLogger(MemeCommand.class);
    // meme-api.com picks random top posts from meme subreddits. Ask for several so NSFW and spoiler posts can be skipped.
    private static final String URL = "https://meme-api.com/gimme/";
    private static final int CANDIDATES = 10;

    @Override
    public void handle(CommandContext ctx) {
        final MessageChannel channel = ctx.getChannel();
        final List<String> args = ctx.getArgs();
        final String subreddit = args.isEmpty() ? null : args.get(0).replaceFirst("^/?r/", "");

        // Reddit names are 2-21 letters, numbers or underscores; anything else would break the URL
        if (subreddit != null && !subreddit.matches("\\w{2,21}")) {
            channel.sendMessage("That isn't a subreddit name. Try `" + Config.prefix() + "meme wholesomememes`.").queue();
            return;
        }

        final String url = URL + (subreddit == null ? "" : subreddit + "/") + CANDIDATES;

        Http.getJson(url).thenAccept((json) -> {
            final MessageEmbed embed = pickSafe(json);

            if (embed == null) {
                channel.sendMessage("I couldn't find a safe-for-work meme there, try again.").queue();
            } else {
                channel.sendMessageEmbeds(embed).queue();
            }
        }).exceptionally((error) -> {
            final int status = Http.statusOf(error);

            // meme-api answers 400/404 for subreddits that don't exist, are private or banned
            if (subreddit != null && (status == 400 || status == 403 || status == 404)) {
                channel.sendMessage("I couldn't get memes from r/" + subreddit + ". Check the name, or leave it out.").queue();
            } else {
                LOGGER.warn("Meme API request failed: {}", error.toString());
                channel.sendMessage("I couldn't get a meme right now, try again later.").queue();
            }
            return null;
        });
    }

    /** The first meme that isn't marked NSFW or a spoiler, as an embed, or null if there is none. */
    static MessageEmbed pickSafe(DataObject json) {
        final DataArray memes = json.optArray("memes").orElse(DataArray.empty());

        for (int i = 0; i < memes.length(); i++) {
            final DataObject meme = memes.getObject(i);

            if (meme.getBoolean("nsfw", true) || meme.getBoolean("spoiler", true) || meme.isNull("url")) {
                continue;
            }

            return Embeds.defaultEmbed()
                    .setTitle(shorten(meme.getString("title", "Meme")), meme.getString("postLink", null))
                    .setImage(meme.getString("url"))
                    .setFooter("r/" + meme.getString("subreddit", "memes") + " • 👍 " + meme.getInt("ups", 0))
                    .build();
        }

        return null;
    }

    private static String shorten(String title) {
        return title.length() <= MessageEmbed.TITLE_MAX_LENGTH ? title : title.substring(0, MessageEmbed.TITLE_MAX_LENGTH - 1) + "…";
    }

    @Override
    public String getName() {
        return "meme";
    }

    @Override
    public String getHelp() {
        return "Posts a random meme from Reddit, from the popular meme subreddits or the one you name. NSFW and spoiler posts are skipped.";
    }

    @Override
    public String getSummary() {
        return "A random meme, optionally from a subreddit";
    }

    @Override
    public HelpCategory getCategory() {
        return HelpCategory.FUN;
    }

    @Override
    public List<String> getUsage() {
        return List.of("meme [subreddit]");
    }

    @Override
    public List<String> getExamples() {
        return List.of("meme", "meme wholesomememes");
    }
}

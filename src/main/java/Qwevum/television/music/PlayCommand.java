package Qwevum.television.music;

import Qwevum.television.Config;
import Qwevum.television.command.CommandContext;
import Qwevum.television.command.HelpCategory;
import Qwevum.television.command.ICommand;
import Qwevum.television.music.lavaplayer.PlayerManager;
import Qwevum.television.music.lavaplayer.TrackRange;
import Qwevum.television.util.Urls;

import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public class PlayCommand implements ICommand {
    private static final String USAGE = "`" + Config.prefix() + "play <link or search>` or `" + Config.prefix() + "play <yt:|sc:|sp:|am:> <search>`";
    // "sp: never gonna give you up" picks where to search; the colon keeps titles like "am i wrong" a normal search
    private static final Pattern SOURCE_PREFIX = Pattern.compile("^(\\w+):\\s*(.*)$", Pattern.DOTALL);

    private static final Map<String, String> SEARCH_PREFIXES = Map.of(
            "yt", "ytsearch:", "youtube", "ytsearch:",
            "sc", "scsearch:", "soundcloud", "scsearch:",
            "sp", "spsearch:", "spotify", "spsearch:",
            "am", "amsearch:", "apple", "amsearch:", "applemusic", "amsearch:");

    /** Whether songs go to the front of the queue, for {@code !playnext}. */
    private final boolean next;

    public PlayCommand() {
        this(false);
    }

    protected PlayCommand(boolean next) {
        this.next = next;
    }

    /** What to play, and for a playlist link, which of its songs. */
    record Request(List<String> words, TrackRange range) {}

    /** Splits "!play <playlist link> 13-30" into the link and the range. Anything else has no range. */
    static Request split(List<String> args) {
        if (args.size() >= 2 && Urls.isHttpUrl(args.get(0))) {
            final TrackRange range = TrackRange.parse(String.join(" ", args.subList(1, args.size())));

            if (range != null) {
                return new Request(List.of(args.get(0)), range);
            }
        }

        return new Request(args, null);
    }

    @Override
    public void handle(CommandContext ctx) {
        if (ctx.getArgs().isEmpty()) {
            ctx.getChannel().sendMessageEmbeds(MusicEmbeds.error("Correct usage is " + USAGE)).queue();
            return;
        }

        if (!DaveSupport.isAvailable()) {
            ctx.getChannel().sendMessageEmbeds(MusicEmbeds.error(DaveSupport.unavailableMessage())).queue();
            return;
        }

        final PlayerManager playerManager = PlayerManager.getInstance();
        // SoundCloud streams currently fail in LavaPlayer (it can't decode their new AAC format), so plain
        // searches use YouTube whenever it works
        final Request request = split(ctx.getArgs());
        final String identifier = toIdentifier(request.words(), playerManager.isYoutubeReady() ? "ytsearch:" : "scsearch:");

        if (identifier == null) {
            ctx.getChannel().sendMessageEmbeds(MusicEmbeds.error("Tell me what to search for, like `" + Config.prefix() + "play yt: never gonna give you up`")).queue();
            return;
        }

        if (identifier.startsWith("spsearch:") && !playerManager.isSpotifySearchReady()) {
            ctx.getChannel().sendMessageEmbeds(MusicEmbeds.error("Spotify search isn't set up on this bot, but Spotify links work. "
                    + "The bot owner can add `SPOTIFY_CLIENT_ID` and `SPOTIFY_CLIENT_SECRET` to enable it (see the README).")).queue();
            return;
        }

        // Joins the author's voice channel when the bot isn't in one yet
        final String problem = VoiceChecks.joinProblem(ctx.getGuild(), ctx.getMember());

        if (problem != null) {
            ctx.getChannel().sendMessageEmbeds(MusicEmbeds.error(problem)).queue();
            return;
        }

        playerManager.loadAndPlay(ctx.getChannel(), ctx.getGuild(), identifier, ctx.getAuthor().getIdLong(),
                new PlayerManager.PlayOptions(this.next, request.range(), null));
    }

    /**
     * Turns the command's words into something LavaPlayer can load: links are kept as they are, and searches
     * go to the source named before a colon, or else the default search (like "ytsearch:").
     * Returns null when only a source was given without anything to search for.
     */
    static String toIdentifier(List<String> args, String defaultSearch) {
        final String text = String.join(" ", args).trim();

        if (Urls.isHttpUrl(text)) {
            return text;
        }

        final Matcher matcher = SOURCE_PREFIX.matcher(text);
        final String prefix = matcher.matches() ? SEARCH_PREFIXES.get(matcher.group(1).toLowerCase(Locale.ROOT)) : null;

        if (prefix != null) {
            final String query = matcher.group(2).trim();
            return query.isEmpty() ? null : prefix + query;
        }

        return defaultSearch + text;
    }

    @Override
    public String getName() {
        return "play";
    }

    @Override
    public String getHelp() {
        return "Plays a song, playlist or album from YouTube, SoundCloud, Spotify or Apple Music, or searches YouTube. If I'm not in a voice channel, I join yours.\n"
                + "Start a search with `yt:` (YouTube), `sc:` (SoundCloud), `sp:` (Spotify) or `am:` (Apple Music) to pick where to search.\n"
                + "After a playlist link, add `13-30` to queue only songs 13 to 30, or `5` to start from song 5.";
    }

    @Override
    public String getSummary() {
        return "Plays from YouTube, Spotify, Apple Music or SoundCloud, and joins your voice channel if I'm not in one";
    }

    @Override
    public HelpCategory getCategory() {
        return HelpCategory.PLAYING;
    }

    @Override
    public List<String> getUsage() {
        return List.of("play <link or search>", "play <yt:|sc:|sp:|am:> <search>", "play <playlist link> <from>-<to>");
    }

    @Override
    public List<String> getExamples() {
        return List.of("play never gonna give you up", "play am: blinding lights", "play https://open.spotify.com/track/...",
                "play https://youtube.com/playlist?list=... 13-30");
    }
}

package Qwevum.television.music;

import Qwevum.television.Config;
import Qwevum.television.command.CommandContext;
import Qwevum.television.command.HelpCategory;
import Qwevum.television.command.ICommand;
import Qwevum.television.music.lavaplayer.PlayerManager;
import Qwevum.television.music.lyrics.Lyrics;
import Qwevum.television.music.lyrics.LyricsClient;
import Qwevum.television.music.lyrics.SongTitle;
import Qwevum.television.util.Http;
import com.sedmelluq.discord.lavaplayer.track.AudioTrack;
import com.sedmelluq.discord.lavaplayer.track.AudioTrackInfo;
import net.dv8tion.jda.api.components.actionrow.ActionRow;
import net.dv8tion.jda.api.components.buttons.Button;
import net.dv8tion.jda.api.entities.MessageEmbed;
import net.dv8tion.jda.api.events.interaction.component.ButtonInteractionEvent;
import net.dv8tion.jda.api.utils.MarkdownSanitizer;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.atomic.AtomicLong;

/** {@code !lyrics [song]}: the current song's lyrics, or any song's, from LRCLIB, with buttons to turn pages. */
public class LyricsCommand implements ICommand {
    private static final Logger LOGGER = LoggerFactory.getLogger(LyricsCommand.class);
    public static final String BUTTON_PREFIX = "lyrics:";
    private static final int PAGE_LENGTH = 2000;
    // Lyrics messages whose page buttons still work; older ones say they've expired
    private static final int KEPT = 200;
    private static final Map<Long, Lyrics> SHOWN = new LinkedHashMap<>(16, 0.75f, true) {
        @Override
        protected boolean removeEldestEntry(Map.Entry<Long, Lyrics> eldest) {
            return size() > KEPT;
        }
    };
    private static final AtomicLong NEXT_ID = new AtomicLong();

    @Override
    public void handle(CommandContext ctx) {
        final CompletableFuture<Optional<Lyrics>> lookup;
        final String asked;

        if (ctx.getArgs().isEmpty()) {
            final AudioTrack playing = PlayerManager.getInstance().getMusicManager(ctx.getGuild()).audioPlayer.getPlayingTrack();

            if (playing == null) {
                ctx.getChannel().sendMessageEmbeds(MusicEmbeds.error(
                        "Nothing is playing. Name a song instead, like `" + Config.prefix() + "lyrics bohemian rhapsody`.")).queue();
                return;
            }

            lookup = forTrack(playing);
            asked = MusicEmbeds.link(playing.getInfo());
        } else {
            final String query = String.join(" ", ctx.getArgs());
            lookup = LyricsClient.getInstance().search(query);
            asked = "**" + MarkdownSanitizer.escape(query) + "**";
        }

        lookup.whenComplete((found, error) -> {
            if (error != null) {
                ctx.getChannel().sendMessageEmbeds(MusicEmbeds.error(failure(error))).queue();
            } else if (found.isEmpty()) {
                ctx.getChannel().sendMessageEmbeds(MusicEmbeds.error(notFound(asked))).queue();
            } else {
                final Lyrics lyrics = found.get();
                ctx.getChannel().sendMessageEmbeds(page(lyrics, 0)).setComponents(pageButtons(lyrics, 0)).queue();
            }
        });
    }

    /** The panel's Lyrics button: the same lyrics, shown only to the person who pressed it. */
    static void showForPanel(ButtonInteractionEvent event, AudioTrack playing) {
        if (playing == null) {
            event.replyEmbeds(MusicEmbeds.error("There is no track playing currently.")).setEphemeral(true).queue();
            return;
        }

        event.deferReply(true).queue();
        forTrack(playing).whenComplete((found, error) -> {
            if (error != null) {
                event.getHook().sendMessageEmbeds(MusicEmbeds.error(failure(error))).setEphemeral(true).queue();
            } else if (found.isEmpty()) {
                event.getHook().sendMessageEmbeds(MusicEmbeds.error(notFound(MusicEmbeds.link(playing.getInfo())))).setEphemeral(true).queue();
            } else {
                final Lyrics lyrics = found.get();
                event.getHook().sendMessageEmbeds(page(lyrics, 0)).setComponents(pageButtons(lyrics, 0)).setEphemeral(true).queue();
            }
        });
    }

    /** Page buttons: "lyrics:<id>:<page>". */
    public static void handleButton(ButtonInteractionEvent event) {
        final String id = event.getComponentId();

        if (!id.startsWith(BUTTON_PREFIX)) {
            return;
        }

        final String[] parts = id.substring(BUTTON_PREFIX.length()).split(":");
        final Lyrics lyrics;

        synchronized (SHOWN) {
            lyrics = parts.length == 2 ? SHOWN.get(Long.parseLong(parts[0])) : null;
        }

        if (lyrics == null) {
            event.replyEmbeds(MusicEmbeds.error("These lyrics have expired. Ask for them again with `" + Config.prefix() + "lyrics`."))
                    .setEphemeral(true).queue();
            return;
        }

        final int pageNumber = Integer.parseInt(parts[1]);
        event.editMessageEmbeds(page(lyrics, pageNumber)).setComponents(pageButtons(lyrics, pageNumber)).queue();
    }

    private static CompletableFuture<Optional<Lyrics>> forTrack(AudioTrack track) {
        final AudioTrackInfo info = track.getInfo();
        final int seconds = info.isStream ? 0 : (int) Math.round(track.getDuration() / 1000.0);

        return LyricsClient.getInstance().forSong(SongTitle.of(info.title, info.author), seconds);
    }

    private static MessageEmbed page(Lyrics lyrics, int pageNumber) {
        final String title = "🎤 " + lyrics.track() + (lyrics.artist().isBlank() ? "" : " — " + lyrics.artist());

        if (lyrics.instrumental()) {
            return MusicEmbeds.base().setTitle(cut(title, MessageEmbed.TITLE_MAX_LENGTH))
                    .setDescription("🎻 This song is instrumental, so it has no lyrics.")
                    .setFooter("Lyrics from LRCLIB").build();
        }

        final List<String> pages = lyrics.pages(PAGE_LENGTH);
        final int shown = Math.max(0, Math.min(pageNumber, pages.size() - 1));

        return MusicEmbeds.base()
                .setTitle(cut(title, MessageEmbed.TITLE_MAX_LENGTH))
                .setDescription(MarkdownSanitizer.escape(pages.get(shown)))
                .setFooter("Lyrics from LRCLIB" + (pages.size() > 1 ? " • Page " + (shown + 1) + " of " + pages.size() : ""))
                .build();
    }

    /** ◀ and ▶ for lyrics longer than a page; none for shorter ones. */
    private static List<ActionRow> pageButtons(Lyrics lyrics, int pageNumber) {
        final int pageCount = lyrics.instrumental() ? 1 : lyrics.pages(PAGE_LENGTH).size();

        if (pageCount <= 1) {
            return List.of();
        }

        final long id = remember(lyrics);

        return List.of(ActionRow.of(
                Button.secondary(BUTTON_PREFIX + id + ":" + (pageNumber - 1), "◀ Back").withDisabled(pageNumber <= 0),
                Button.secondary(BUTTON_PREFIX + id + ":" + (pageNumber + 1), "Next ▶").withDisabled(pageNumber >= pageCount - 1)));
    }

    /** Keeps the lyrics for their page buttons, reusing the id if they're already kept. */
    private static long remember(Lyrics lyrics) {
        synchronized (SHOWN) {
            for (Map.Entry<Long, Lyrics> entry : SHOWN.entrySet()) {
                if (entry.getValue().equals(lyrics)) {
                    return entry.getKey();
                }
            }

            final long id = NEXT_ID.incrementAndGet();
            SHOWN.put(id, lyrics);
            return id;
        }
    }

    private static String notFound(String asked) {
        return "I couldn't find lyrics for " + asked + ". Try naming the artist and song, like `" + Config.prefix() + "lyrics queen bohemian rhapsody`.";
    }

    private static String failure(Throwable error) {
        if (Http.statusOf(error) == 429) {
            return "Too many lyrics lookups right now. Try again in a minute.";
        }

        LOGGER.warn("Lyrics lookup failed: {}", error.getMessage());
        return "The lyrics service isn't answering right now. Try again in a little while.";
    }

    private static String cut(String text, int max) {
        return text.length() <= max ? text : text.substring(0, max - 1) + "…";
    }

    @Override
    public String getName() {
        return "lyrics";
    }

    @Override
    public List<String> getAliases() {
        return List.of("ly");
    }

    @Override
    public String getHelp() {
        return "Shows the lyrics of the current song, or of any song you name. Long lyrics get page buttons. "
                + "The 🎤 Lyrics button on the music panel shows them only to you. Lyrics come from LRCLIB "
                + "(lrclib.net); naming the artist helps find the right song.";
    }

    @Override
    public String getSummary() {
        return "Lyrics of the current song, or any song";
    }

    @Override
    public HelpCategory getCategory() {
        return HelpCategory.SONG_INFO;
    }

    @Override
    public List<String> getUsage() {
        return List.of("lyrics [song]");
    }

    @Override
    public List<String> getExamples() {
        return List.of("lyrics", "lyrics queen bohemian rhapsody");
    }
}

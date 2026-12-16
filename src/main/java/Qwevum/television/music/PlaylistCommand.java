package Qwevum.television.music;

import Qwevum.television.Config;
import Qwevum.television.command.CommandContext;
import Qwevum.television.command.HelpCategory;
import Qwevum.television.command.ICommand;
import Qwevum.television.music.lavaplayer.GuildMusicManager;
import Qwevum.television.music.lavaplayer.PlayerManager;
import Qwevum.television.music.saved.PlaylistStore;
import Qwevum.television.music.saved.PlaylistStore.Playlist;
import Qwevum.television.music.saved.SavedTrack;
import Qwevum.television.util.TimeFormat;
import com.sedmelluq.discord.lavaplayer.track.AudioTrack;
import net.dv8tion.jda.api.Permission;
import net.dv8tion.jda.api.entities.Member;
import net.dv8tion.jda.api.entities.MessageEmbed;
import net.dv8tion.jda.api.utils.MarkdownSanitizer;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

/** Server playlists: save what's playing and queued under a name, and play it again later. */
public class PlaylistCommand implements ICommand {
    private static final Logger LOGGER = LoggerFactory.getLogger(PlaylistCommand.class);
    private static final int SHOWN = 20;

    private final PlaylistStore store;

    public PlaylistCommand() {
        this(PlaylistStore.load(Path.of("data", "playlists.json")));
    }

    public PlaylistCommand(PlaylistStore store) {
        this.store = store;
    }

    @Override
    public void handle(CommandContext ctx) {
        final List<String> args = ctx.getArgs();
        final String action = args.isEmpty() ? "list" : args.get(0).toLowerCase();
        final String name = args.size() < 2 ? "" : String.join(" ", args.subList(1, args.size())).strip();

        switch (action) {
            case "list" -> list(ctx);
            case "save" -> save(ctx, name);
            case "play", "load" -> play(ctx, name);
            case "show", "view" -> show(ctx, name);
            case "delete", "remove", "del" -> delete(ctx, name);
            default -> reply(ctx, MusicEmbeds.error("Usage: `" + Config.prefix() + "playlist save <name>`, `" + Config.prefix() + "playlist play <name>`, "
                    + "`" + Config.prefix() + "playlist list`, `" + Config.prefix() + "playlist show <name>` or `" + Config.prefix() + "playlist delete <name>`."));
        }
    }

    private void list(CommandContext ctx) {
        final List<Playlist> playlists = this.store.list(ctx.getGuild().getIdLong());

        if (playlists.isEmpty()) {
            reply(ctx, MusicEmbeds.info("This server has no saved playlists. Queue some songs, then use `" + Config.prefix() + "playlist save <name>`."));
            return;
        }

        final StringBuilder text = new StringBuilder();

        for (Playlist playlist : playlists) {
            text.append("• **").append(escape(playlist.name())).append("** · `").append(playlist.tracks().size())
                    .append("` songs · by <@").append(playlist.owner()).append(">\n");
        }

        reply(ctx, MusicEmbeds.base()
                .setTitle("📂 Saved playlists")
                .setDescription(text.toString())
                .setFooter(playlists.size() + " of " + PlaylistStore.MAX_PLAYLISTS + " • Play one with " + Config.prefix() + "playlist play <name>")
                .build());
    }

    private void save(CommandContext ctx, String name) {
        if (!PlaylistStore.isValidName(name)) {
            reply(ctx, MusicEmbeds.error("Give the playlist a name of up to " + PlaylistStore.MAX_NAME_LENGTH
                    + " characters, like `" + Config.prefix() + "playlist save road trip`."));
            return;
        }

        final long guildId = ctx.getGuild().getIdLong();
        final GuildMusicManager musicManager = PlayerManager.getInstance().getMusicManager(ctx.getGuild());
        final List<AudioTrack> tracks = new ArrayList<>();
        final AudioTrack playing = musicManager.audioPlayer.getPlayingTrack();

        if (playing != null) {
            tracks.add(playing);
        }
        tracks.addAll(musicManager.scheduler.queue);

        if (tracks.isEmpty()) {
            reply(ctx, MusicEmbeds.error("Nothing is playing or queued, so there's nothing to save."));
            return;
        }

        final Playlist existing = this.store.get(guildId, name);

        if (existing != null && !canManage(ctx.getMember(), existing)) {
            reply(ctx, MusicEmbeds.error("There's already a playlist called **" + escape(existing.name())
                    + "**, made by <@" + existing.owner() + ">. Only they or someone with Manage Server can replace it."));
            return;
        }

        if (existing == null && this.store.list(guildId).size() >= PlaylistStore.MAX_PLAYLISTS) {
            reply(ctx, MusicEmbeds.error("This server already has " + PlaylistStore.MAX_PLAYLISTS
                    + " playlists. Delete one with `" + Config.prefix() + "playlist delete <name>` first."));
            return;
        }

        final boolean cut = tracks.size() > PlaylistStore.MAX_TRACKS;
        final List<SavedTrack> saved = tracks.stream()
                .limit(PlaylistStore.MAX_TRACKS)
                .map((track) -> PlayerManager.getInstance().save(track))
                .toList();
        final long owner = existing != null ? existing.owner() : ctx.getAuthor().getIdLong();

        try {
            this.store.put(guildId, new Playlist(name, owner, saved));
        } catch (IOException e) {
            LOGGER.error("Couldn't save playlist {} for {}", name, guildId, e);
            reply(ctx, MusicEmbeds.error("I couldn't save the playlist. The bot's console has the details."));
            return;
        }

        reply(ctx, MusicEmbeds.info("💾 " + (existing != null ? "Replaced" : "Saved") + " **" + escape(name) + "** with `"
                + saved.size() + "` songs." + (cut ? " Playlists hold up to " + PlaylistStore.MAX_TRACKS
                + " songs, so I left out the rest." : "") + " Play it with `" + Config.prefix() + "playlist play " + name + "`."));
    }

    private void play(CommandContext ctx, String name) {
        final Playlist playlist = find(ctx, name);

        if (playlist == null) {
            return;
        }

        if (!DaveSupport.isAvailable()) {
            reply(ctx, MusicEmbeds.error(DaveSupport.unavailableMessage()));
            return;
        }

        final String problem = VoiceChecks.joinProblem(ctx.getGuild(), ctx.getMember());

        if (problem != null) {
            reply(ctx, MusicEmbeds.error(problem));
            return;
        }

        final PlayerManager playerManager = PlayerManager.getInstance();
        final GuildMusicManager musicManager = playerManager.getMusicManager(ctx.getGuild());
        final Long requester = ctx.getAuthor().getIdLong();
        final List<SavedTrack> songs = playlist.tracks().stream().map((song) -> song.requestedBy(requester)).toList();

        musicManager.panel.setChannel(ctx.getChannel().getIdLong());
        reply(ctx, MusicEmbeds.info("📂 Loading **" + escape(playlist.name()) + "** (`" + songs.size() + "` songs)..."));

        playerManager.restore(musicManager, songs).thenAccept((tracks) -> {
            if (tracks.isEmpty()) {
                reply(ctx, MusicEmbeds.error("None of the songs in **" + escape(playlist.name()) + "** could be loaded."));
                return;
            }

            musicManager.scheduler.queueAll(new ArrayList<>(tracks), false);
            musicManager.panel.refresh();

            final int missing = songs.size() - tracks.size();

            reply(ctx, MusicEmbeds.info("Added `" + tracks.size() + "` songs from **" + escape(playlist.name()) + "** to the queue."
                    + (missing > 0 ? " `" + missing + "` couldn't be loaded and were skipped." : "")));
        }).exceptionally((error) -> {
            LOGGER.error("Couldn't load playlist {}", playlist.name(), error);
            reply(ctx, MusicEmbeds.error("Something went wrong while loading the playlist."));
            return null;
        });
    }

    private void show(CommandContext ctx, String name) {
        final Playlist playlist = find(ctx, name);

        if (playlist == null) {
            return;
        }

        final StringBuilder text = new StringBuilder();
        final List<SavedTrack> tracks = playlist.tracks();
        long total = 0;

        for (int i = 0; i < tracks.size(); i++) {
            final SavedTrack track = tracks.get(i);
            total += track.length();

            if (i < SHOWN) {
                text.append('`').append(i + 1).append(".` ").append(escape(track.title()))
                        .append(" · ").append(escape(track.author())).append('\n');
            }
        }

        if (tracks.size() > SHOWN) {
            text.append("...and ").append(tracks.size() - SHOWN).append(" more");
        }

        reply(ctx, MusicEmbeds.base()
                .setTitle("📂 " + playlist.name())
                .setDescription("Made by <@" + playlist.owner() + ">\n\n" + text)
                .setFooter(tracks.size() + " songs • " + TimeFormat.human(total) + " total")
                .build());
    }

    private void delete(CommandContext ctx, String name) {
        final Playlist playlist = find(ctx, name);

        if (playlist == null) {
            return;
        }

        if (!canManage(ctx.getMember(), playlist)) {
            reply(ctx, MusicEmbeds.error("Only <@" + playlist.owner() + ">, who made **" + escape(playlist.name())
                    + "**, or someone with Manage Server can delete it."));
            return;
        }

        try {
            this.store.delete(ctx.getGuild().getIdLong(), playlist.name());
        } catch (IOException e) {
            LOGGER.error("Couldn't delete playlist {}", playlist.name(), e);
            reply(ctx, MusicEmbeds.error("I couldn't delete the playlist. The bot's console has the details."));
            return;
        }

        reply(ctx, MusicEmbeds.info("🗑️ Deleted **" + escape(playlist.name()) + "**."));
    }

    /** The named playlist, or null after telling the user it doesn't exist. */
    private Playlist find(CommandContext ctx, String name) {
        if (name.isBlank()) {
            reply(ctx, MusicEmbeds.error("Which playlist? See them with `" + Config.prefix() + "playlist list`."));
            return null;
        }

        final Playlist playlist = this.store.get(ctx.getGuild().getIdLong(), name);

        if (playlist == null) {
            reply(ctx, MusicEmbeds.error("There's no playlist called **" + escape(name) + "**. See them with `" + Config.prefix() + "playlist list`."));
        }

        return playlist;
    }

    private static boolean canManage(Member member, Playlist playlist) {
        return member != null && (member.getIdLong() == playlist.owner() || member.hasPermission(Permission.MANAGE_SERVER));
    }

    private static String escape(String text) {
        return MarkdownSanitizer.escape(text);
    }

    private static void reply(CommandContext ctx, MessageEmbed embed) {
        ctx.getChannel().sendMessageEmbeds(embed).queue();
    }

    @Override
    public String getName() {
        return "playlist";
    }

    @Override
    public List<String> getAliases() {
        return List.of("pl", "playlists");
    }

    @Override
    public String getHelp() {
        return "Saves the current song and queue as a server playlist, and plays it again later. Each server can keep "
                + PlaylistStore.MAX_PLAYLISTS + " playlists of up to " + PlaylistStore.MAX_TRACKS + " songs. "
                + "Only the person who saved a playlist, or someone with Manage Server, can replace or delete it.";
    }

    @Override
    public String getSummary() {
        return "Saves the queue as a server playlist and plays it later";
    }

    @Override
    public HelpCategory getCategory() {
        return HelpCategory.QUEUE;
    }

    @Override
    public List<String> getUsage() {
        return List.of("playlist save <name>", "playlist play <name>", "playlist list", "playlist show <name>",
                "playlist delete <name>");
    }

    @Override
    public List<String> getExamples() {
        return List.of("playlist save road trip", "playlist play road trip");
    }
}

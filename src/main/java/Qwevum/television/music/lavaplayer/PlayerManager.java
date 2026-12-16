package Qwevum.television.music.lavaplayer;

import Qwevum.television.Config;
import Qwevum.television.music.MusicEmbeds;
import Qwevum.television.music.saved.SavedTrack;
import com.github.topi314.lavasrc.applemusic.AppleMusicSourceManager;
import com.github.topi314.lavasrc.mirror.DefaultMirroringAudioTrackResolver;
import com.github.topi314.lavasrc.spotify.SpotifySourceManager;
import com.sedmelluq.discord.lavaplayer.player.AudioLoadResultHandler;
import com.sedmelluq.discord.lavaplayer.player.AudioPlayerManager;
import com.sedmelluq.discord.lavaplayer.player.DefaultAudioPlayerManager;
import com.sedmelluq.discord.lavaplayer.source.AudioSourceManager;
import com.sedmelluq.discord.lavaplayer.source.AudioSourceManagers;
import com.sedmelluq.discord.lavaplayer.tools.FriendlyException;
import com.sedmelluq.discord.lavaplayer.tools.io.MessageInput;
import com.sedmelluq.discord.lavaplayer.tools.io.MessageOutput;
import com.sedmelluq.discord.lavaplayer.track.AudioPlaylist;
import com.sedmelluq.discord.lavaplayer.track.AudioTrack;
import com.sedmelluq.discord.lavaplayer.track.DecodedTrackHolder;
import dev.lavalink.youtube.YoutubeAudioSourceManager;
import dev.lavalink.youtube.clients.AndroidVrWithThumbnail;
import dev.lavalink.youtube.clients.ClientOptions;
import dev.lavalink.youtube.clients.IosWithThumbnail;
import dev.lavalink.youtube.clients.MusicWithThumbnail;
import dev.lavalink.youtube.clients.Tv;
import dev.lavalink.youtube.clients.WebWithThumbnail;
import dev.lavalink.youtube.clients.skeleton.Client;
import net.dv8tion.jda.api.entities.Guild;
import net.dv8tion.jda.api.entities.MessageEmbed;
import net.dv8tion.jda.api.entities.channel.middleman.MessageChannel;
import net.dv8tion.jda.api.utils.MarkdownSanitizer;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.time.Duration;
import java.util.ArrayList;
import java.util.Base64;
import java.util.Collection;
import java.util.List;
import java.util.Objects;
import java.util.concurrent.CompletableFuture;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.TimeUnit;
import java.util.function.Consumer;
import java.util.function.Supplier;

public class PlayerManager {
    private static final Logger LOGGER = LoggerFactory.getLogger(PlayerManager.class);
    private static final PlayerManager INSTANCE = new PlayerManager();

    private final Map<Long, GuildMusicManager> musicManagers = new ConcurrentHashMap<>();
    private final AudioPlayerManager audioPlayerManager = new DefaultAudioPlayerManager();
    private final boolean youtubeReady;
    private final boolean spotifySearchReady;

    @SuppressWarnings("deprecation") // names LavaPlayer's old YouTube source only to leave it out
    private PlayerManager() {
        final String youtubeOauth = Config.get("YOUTUBE_OAUTH", "");
        final String spotifyId = Config.get("SPOTIFY_CLIENT_ID", "");
        final String spotifySecret = Config.get("SPOTIFY_CLIENT_SECRET", "");

        // Each source is set up on its own, so one that fails to start doesn't take the others down with it
        this.youtubeReady = register("YouTube", () -> createYoutubeSource(youtubeOauth));

        // Spotify and Apple Music don't host audio themselves: their songs are played from a YouTube or
        // SoundCloud match. YouTube finds the exact recording by its ISRC code.
        final String[] providers = this.youtubeReady
                ? new String[] {"ytsearch:\"%ISRC%\"", "ytsearch:%QUERY%", "scsearch:%QUERY%"}
                : new String[] {"scsearch:%QUERY%"};

        register("Apple Music", () -> new AppleMusicSourceManager(null, "us", (unused) -> this.audioPlayerManager,
                new DefaultMirroringAudioTrackResolver(providers)));

        // Spotify search needs a (free) Spotify developer app. Without one, Spotify links still work by
        // reading the song names from Spotify's public embed pages.
        if (!spotifyId.isBlank() && !spotifySecret.isBlank()) {
            this.spotifySearchReady = register("Spotify", () -> new SpotifySourceManager(spotifyId, spotifySecret, null, "US",
                    (unused) -> this.audioPlayerManager, new DefaultMirroringAudioTrackResolver(providers)));
        } else {
            this.spotifySearchReady = false;
            register("Spotify links", () -> new SpotifyEmbedSourceManager((unused) -> this.audioPlayerManager,
                    new DefaultMirroringAudioTrackResolver(providers)));
        }

        // Only remote sources (SoundCloud, Bandcamp, direct links, ...). The local file source was
        // removed so people can't make the bot open files on the server. LavaPlayer's own YouTube
        // source is left out because it no longer works.
        AudioSourceManagers.registerRemoteSources(this.audioPlayerManager,
                com.sedmelluq.discord.lavaplayer.source.youtube.YoutubeAudioSourceManager.class);
    }

    private boolean register(String name, Supplier<AudioSourceManager> source) {
        try {
            this.audioPlayerManager.registerSourceManager(source.get());
            return true;
        } catch (Exception | LinkageError e) {
            LOGGER.error("Couldn't set up {}, it won't be available", name, e);
            return false;
        }
    }

    /**
     * YouTube through youtube-source. Each client is used for what it currently does best: iOS
     * for playback, Android VR for playlists and Web for searching (YouTube refuses the others' streams).
     * YOUTUBE_OAUTH (see .env.example) adds a signed-in TV client, for hosts YouTube blocks.
     */
    private static YoutubeAudioSourceManager createYoutubeSource(String oauth) {
        // YouTube rejects iOS searches and playlist requests. (The plain Android client was removed:
        // youtube-source reports it as broken with no known fix.)
        final ClientOptions playbackOnly = new ClientOptions();
        playbackOnly.setSearching(false);
        playbackOnly.setPlaylistLoading(false);

        final ClientOptions noPlayback = new ClientOptions();
        noPlayback.setPlayback(false);

        final List<Client> clients = new ArrayList<>(List.of(new MusicWithThumbnail()));

        // The TV client only plays songs when signed in
        if (!oauth.isBlank()) {
            clients.add(new Tv());
        }

        clients.addAll(List.of(new IosWithThumbnail(playbackOnly),
                new AndroidVrWithThumbnail(noPlayback), new WebWithThumbnail(noPlayback)));

        final YoutubeAudioSourceManager youtube = new YoutubeAudioSourceManager(true, clients.toArray(Client[]::new));

        if (oauth.equalsIgnoreCase("new")) {
            // Logs a code to enter at google.com/device, then the refresh token to put in .env
            youtube.useOauth2(null, false);
        } else if (!oauth.isBlank()) {
            youtube.useOauth2(oauth, true);
        }

        return youtube;
    }

    public boolean isYoutubeReady() {
        return this.youtubeReady;
    }

    /** Whether "sp:" searches work, which needs Spotify API credentials (links work either way). */
    public boolean isSpotifySearchReady() {
        return this.spotifySearchReady;
    }

    public static PlayerManager getInstance() {
        return INSTANCE;
    }

    public GuildMusicManager getMusicManager(Guild guild) {
        return this.musicManagers.computeIfAbsent(guild.getIdLong(), (guildId) -> {
            final GuildMusicManager guildMusicManager = new GuildMusicManager(this.audioPlayerManager, guild);

            guild.getAudioManager().setSendingHandler(guildMusicManager.getSendHandler());

            return guildMusicManager;
        });
    }

    /**
     * How to queue what's loaded.
     *
     * @param next          put it at the front of the queue instead of the end
     * @param range         for a playlist, which of its songs to queue; null for all of them
     * @param replyLifetime delete the "added" and error replies after this long, which keeps a song request
     *                      channel tidy; null to keep them
     */
    public record PlayOptions(boolean next, TrackRange range, Duration replyLifetime) {
        public static final PlayOptions DEFAULT = new PlayOptions(false, null, null);
    }

    public void loadAndPlay(MessageChannel channel, Guild guild, String trackUrl, long requesterId) {
        loadAndPlay(channel, guild, trackUrl, requesterId, PlayOptions.DEFAULT);
    }

    /** Loads a link or search and queues it. */
    public void loadAndPlay(MessageChannel channel, Guild guild, String trackUrl, long requesterId, PlayOptions options) {
        final GuildMusicManager musicManager = this.getMusicManager(guild);
        final Duration replyLifetime = options.replyLifetime();
        final Consumer<MessageEmbed> reply = (embed) -> channel.sendMessageEmbeds(embed).queue((sent) -> {
            if (replyLifetime != null) {
                sent.delete().queueAfter(replyLifetime.toMillis(), TimeUnit.MILLISECONDS, null, (error) -> {});
            }
        });

        // The music panel follows whichever channel music was last requested in
        musicManager.panel.setChannel(channel.getIdLong());

        this.audioPlayerManager.loadItemOrdered(musicManager, trackUrl, new AudioLoadResultHandler() {
            @Override
            public void trackLoaded(AudioTrack track) {
                add(track);
            }

            @Override
            public void playlistLoaded(AudioPlaylist playlist) {
                final List<AudioTrack> tracks = playlist.getTracks();

                if (tracks.isEmpty()) {
                    noMatches();
                    return;
                }

                // A search returns its results as a "playlist"; only queue the best match
                if (playlist.isSearchResult()) {
                    add(playlist.getSelectedTrack() != null ? playlist.getSelectedTrack() : tracks.get(0));
                    return;
                }

                final TrackRange range = options.range();
                final List<AudioTrack> chosen = range == null ? tracks : range.apply(tracks);
                final String name = MarkdownSanitizer.escape(playlist.getName());

                if (chosen.isEmpty()) {
                    reply.accept(MusicEmbeds.error("**" + name + "** only has `" + tracks.size()
                            + "` songs, so there's nothing to play at " + range.describe() + "."));
                    return;
                }

                chosen.forEach((track) -> track.setUserData(requesterId));
                musicManager.scheduler.queueAll(new ArrayList<>(chosen), options.next());

                reply.accept(MusicEmbeds.base()
                        .setAuthor(options.next() ? "Added playlist to the front of the queue" : "Added playlist to queue")
                        .setDescription(String.format("Added `%d` tracks from **%s**%s", chosen.size(), name,
                                range == null ? "" : " (" + range.describe() + ")"))
                        .build());

                musicManager.panel.refresh();
            }

            @Override
            public void noMatches() {
                reply.accept(MusicEmbeds.error("I couldn't find anything for that."));
            }

            @Override
            public void loadFailed(FriendlyException exception) {
                LOGGER.warn("Failed to load {}", trackUrl, exception);
                reply.accept(MusicEmbeds.error("I couldn't play that: " + exception.getMessage()));
            }

            private void add(AudioTrack track) {
                track.setUserData(requesterId);

                final boolean started = options.next()
                        ? musicManager.scheduler.queueNext(track)
                        : musicManager.scheduler.queue(track);

                // A track that starts right away gets the music panel instead of an "added" message
                if (!started) {
                    reply.accept(MusicEmbeds.added(track, options.next() ? 1 : musicManager.scheduler.queue.size()));
                    musicManager.panel.refresh();
                }
            }
        });
    }

    /** Every server's music, including servers where nothing is playing. */
    public Collection<GuildMusicManager> musicManagers() {
        return List.copyOf(this.musicManagers.values());
    }

    /** The song playing in each server that has one. */
    public List<AudioTrack> playingTracks() {
        return this.musicManagers.values().stream()
                .map((musicManager) -> musicManager.audioPlayer.getPlayingTrack())
                .filter(Objects::nonNull)
                .toList();
    }

    /** A track in a form that can be written to a file and played again later. */
    public SavedTrack save(AudioTrack track) {
        String encoded = null;

        try {
            final ByteArrayOutputStream bytes = new ByteArrayOutputStream();
            final MessageOutput output = new MessageOutput(bytes);

            this.audioPlayerManager.encodeTrack(output, track);
            output.finish();
            encoded = Base64.getEncoder().encodeToString(bytes.toByteArray());
        } catch (Exception e) {
            // Its source can't save tracks; the link is used instead
            LOGGER.debug("Couldn't encode {}", track.getIdentifier(), e);
        }

        final var info = track.getInfo();
        return new SavedTrack(encoded, info.uri, info.title, info.author, info.isStream ? 0 : track.getDuration(),
                track.getUserData() instanceof Long requester ? requester : null);
    }

    /**
     * Turns saved songs back into tracks, in the same order, crediting each to its saved requester. Songs that
     * can't be read are looked up by their link; those that still can't be loaded are left out.
     */
    public CompletableFuture<List<AudioTrack>> restore(GuildMusicManager musicManager, List<SavedTrack> saved) {
        final List<CompletableFuture<AudioTrack>> loading = new ArrayList<>();

        for (SavedTrack song : saved) {
            final AudioTrack decoded = decode(song.encoded());
            final CompletableFuture<AudioTrack> track = decoded != null
                    ? CompletableFuture.completedFuture(decoded)
                    : lookUp(musicManager, song.uri());

            loading.add(track.thenApply((loaded) -> {
                if (loaded != null) {
                    loaded.setUserData(song.requester());
                }
                return loaded;
            }));
        }

        return CompletableFuture.allOf(loading.toArray(CompletableFuture[]::new))
                .thenApply((unused) -> loading.stream().map(CompletableFuture::join).filter(Objects::nonNull).toList());
    }

    private AudioTrack decode(String encoded) {
        if (encoded == null) {
            return null;
        }

        try {
            final DecodedTrackHolder holder = this.audioPlayerManager.decodeTrack(
                    new MessageInput(new ByteArrayInputStream(Base64.getDecoder().decode(encoded))));
            return holder == null ? null : holder.decodedTrack;
        } catch (Exception e) {
            LOGGER.debug("Couldn't decode a saved track", e);
            return null;
        }
    }

    /** Loads a single song by its link, or completes with null if it can't be loaded. */
    private CompletableFuture<AudioTrack> lookUp(GuildMusicManager musicManager, String uri) {
        final CompletableFuture<AudioTrack> result = new CompletableFuture<>();

        if (uri == null) {
            result.complete(null);
            return result;
        }

        this.audioPlayerManager.loadItemOrdered(musicManager, uri, new AudioLoadResultHandler() {
            @Override
            public void trackLoaded(AudioTrack track) {
                result.complete(track);
            }

            @Override
            public void playlistLoaded(AudioPlaylist playlist) {
                result.complete(playlist.getSelectedTrack() != null ? playlist.getSelectedTrack()
                        : playlist.getTracks().isEmpty() ? null : playlist.getTracks().get(0));
            }

            @Override
            public void noMatches() {
                result.complete(null);
            }

            @Override
            public void loadFailed(FriendlyException exception) {
                result.complete(null);
            }
        });

        return result;
    }

    public void shutdown() {
        this.audioPlayerManager.shutdown();
    }
}

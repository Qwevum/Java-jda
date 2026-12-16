# CLAUDE.md

This file provides guidance to Claude Code (claude.ai/code) when working with code in this repository.

Television is a Discord bot built on JDA 6 with LavaPlayer music. It needs Java 25. Its commands are prefix commands (`!` by default) that the bot reads from messages, not slash commands.

## Commands

Gradle needs a Java 25 JDK. On this machine, set it first in Git Bash: `export JAVA_HOME=/c/Users/jared/.jdks/openjdk-25`

```bash
./gradlew build                      # compile, test, and build build/libs/Television.jar (shadow jar)
./gradlew test                       # JUnit 5 tests
./gradlew test --tests 'Qwevum.television.settings.GuildSettingsTest'          # one class
./gradlew test --tests 'Qwevum.television.music.PlayCommandTest.someMethod'    # one method
./gradlew shadowJar                  # only build the jar
java -jar build/libs/Television.jar  # run the bot (needs TOKEN in .env)
```

While the bot is running, check changes with `./gradlew test`, not `build` or `shadowJar`. Those rewrite `build/libs/Television.jar`, which the running bot loads classes from on first use, so commands it hasn't used yet fail until it restarts. There is no separate lint step. The VS Code launch config builds and then runs the shadow jar with JDK 25. CI (`.github/workflows/build.yml`) runs the build on every push and PR. If the `DISCORD_WEBHOOK_URL` secret is set, it posts the result to Discord.

## Configuration

`Config.get(key)` reads `.env` through dotenv-java, falls back to real environment variables, and upper-cases the key. `.env.example` documents every key:
- `TOKEN`, `OWNER_ID` and `PREFIX`
- `WEBHOOK_URL`, used by `!webhook`
- optional Spotify and YouTube OAuth keys, and `LYRICS_CONTACT` for LRCLIB
- `ALERT_WEBHOOK_URL` and `HEARTBEAT_URL`, for monitoring

`.env` holds real secrets and is git-ignored. Never print its values or commit them. Runtime state lives in `data/` (guild settings, playlists, music sessions) and logs in `logs/television.log`. Both are git-ignored.

## Architecture

The package is `Qwevum.television`, with a capital Q.

- **Startup (`Television.main`)**:
  1. Installs `DiscordAlerts`.
  2. Loads `GuildSettings` from `data/guild-settings.json`.
  3. Builds JDA with `JDABuilder.createLight`. The audio module comes from `DaveSupport`.
  4. Starts `Heartbeat`.
- **Commands**:
  - `Listener` sends guild messages to `CommandManager`. `CommandManager` parses the prefix and arguments and looks up an `ICommand` by name or alias.
  - To add a command, implement `ICommand` and register it in the `CommandManager` constructor. Duplicate names throw an exception.
    - Required: `handle`, `getName` and `getHelp` (a full description).
    - For `!help`: `getCategory` (a `HelpCategory` section), `getSummary` (one line for the list), `getUsage` and `getExamples`. Write usage and examples without the prefix, like `"move <from> <to>"`; `HelpCommand` adds the configured prefix.
    - `HelpCommandTest` fails if a command is left in `HelpCategory.OTHER` or the `!help` embed goes over Discord's limits.
  - `!help` builds one embed with a field per `HelpCategory`, plus a fixed "Music features" field after `SONG_INFO`. `!help <command>` shows the description, usage, examples and aliases, and suggests close names for typos.
  - The general commands are in `command/commands/`. The music commands are in `music/`.
- **Music**:
  - `PlayerManager` is a singleton that holds one `GuildMusicManager` per guild: an audio player, a `TrackScheduler` and an `AudioPlayerSendHandler`.
  - Sources are YouTube (the `youtube-source` plugin; YouTube's built-in source is deprecated), SoundCloud, LavaSrc and a Spotify embed source.
  - When YouTube is available, plain search text becomes `ytsearch:`. Otherwise it becomes `scsearch:`.
  - `MusicPanel` posts an embed with buttons. `Listener.onButtonInteraction` sends button clicks to `MusicButtons`, which acts only on IDs that start with `MusicPanel.BUTTON_PREFIX`.
  - `VoiceChecks` holds the shared voice-channel checks.
  - `SongRequests` runs before `CommandManager` in `Listener.onMessageReceived`. In a server's request channel (`GuildSettings.musicChannel`), it plays any message that doesn't start with the prefix, joining the sender's voice channel if needed. It calls `PlayerManager.loadAndPlay` with a reply lifetime, so the bot's replies delete themselves. Both it and `!play` join the sender's voice channel through `VoiceChecks.joinProblem` when the bot isn't in one.
  - `EmptyChannelWatcher` runs on every `GuildVoiceUpdateEvent` from `Listener`. When the bot's channel has no listeners left (other bots don't count), it pauses the music. It resumes if someone returns within 3 minutes and otherwise leaves the channel. With 24/7 on (`GuildSettings.isAlwaysOn`, `!247`) it never leaves; `AlwaysOnCommand` calls `alwaysOnChanged` so the leave timer follows the setting.
  - `TrackScheduler.loop` is a `LoopMode` (OFF, SONG, QUEUE). In QUEUE mode, finished and skipped songs go to the back of the queue as copies. `TrackScheduler.changed()` schedules a `MusicSessions` save; call it when what's playing changes outside track events.
  - `music/saved/`: `MusicSessions` saves each server's voice channel, song and position, queue, volume, loop and AutoPlay to `data/music-sessions.json` (3 s after a change, every 30 s, and on `!shutdown`) and resumes them from `Listener.onReady`, rejoining only if the channel has listeners or 24/7 is on. `PlaylistStore` keeps `!playlist` playlists in `data/playlists.json`. Both store tracks as `SavedTrack` (LavaPlayer's encoded track plus the link as a fallback) via `PlayerManager.save` and `restore`.
  - `music/lyrics/`: `LyricsClient` calls LRCLIB (no key) with the User-Agent "Television Discord bot", plus `LYRICS_CONTACT` if set. `SongTitle` cleans YouTube titles into artist and track before the lookup.
  - JSON files in `data/` are written with `util/JsonFiles` (a `.tmp` file, then an atomic move; an unreadable file is copied to `.broken`).
- **DAVE voice encryption**: Discord requires end-to-end encrypted voice, which JDAVE implements through a native library.
  - `DaveSupport` loads it. If the library can't be loaded, the bot still starts, but the music commands refuse to run.
  - The jar manifest sets `Enable-Native-Access: ALL-UNNAMED` for JDAVE.
- **Per-guild settings**:
  - `GuildSettings` is a synchronized JSON store. It saves to a `.tmp` file and then moves it into place in one atomic step.
  - A corrupt file is copied to `.broken`, and the bot uses defaults.
  - `WelcomeChannel` is a sealed interface with the records `General`, `Off` and `Chosen`. `!welcome` changes it, and `Listener.sendWelcome` reads it.
- **Monitoring (`monitoring/`)**:
  - `DiscordAlerts` attaches a logback appender to the root logger and batches ERROR-level events into `AlertBatch`. It posts them to `ALERT_WEBHOOK_URL` at most once a minute and flushes when the bot shuts down.
  - The alert code itself logs failures at WARN so that alerts don't trigger more alerts. Use WARN for errors that you expect and handle, such as a deleted webhook, so they don't page the alert channel.
  - `Heartbeat` pings `HEARTBEAT_URL` (Healthchecks.io) every 5 minutes while JDA is connected.
- **Null-safety**: the code uses jsr305 `@Nonnull`/`@Nullable` annotations, the same ones JDA uses. The jsr305 dependency is compile-only, so editors can check null-safety.

## Known constraints

- **Keep JDAVE at 0.1.8** (`jdaveVersion` in `build.gradle`). Version 0.1.9 (libdave 1.3.0) fails the DAVE handshake ("MLS welcome lists unrecognized user ID"): the bot joins the channel but plays no sound, and the log fills with errors.
  - Test any upgrade by playing music in a real voice channel.
- **SoundCloud playback is broken upstream** ("Did not detect any supported formats", lavaplayer issue #204). It isn't a bug in this code.
- `youtube-source` is pinned to a snapshot build on purpose. Its client list is in the `PlayerManager` constructor.
- `!joke`, `!meme` and `!trivia` call free public APIs (JokeAPI, meme-api.com, Open Trivia DB) through `util/Http`, whose `statusOf` reads the HTTP status from a failed request. Open Trivia DB allows one request per 5 seconds per IP (`response_code` 5).
- Button clicks go from `Listener.onButtonInteraction` to every handler (`MusicButtons`, `TriviaCommand.handleButton`, `LyricsCommand.handleButton`). Each handler ignores IDs without its own prefix (`music:`, `trivia:`, `lyrics:`), so a new button feature needs its own prefix.
- `CommandManager.addCommand` rejects duplicate names and aliases. `HelpCommand.suggest` only offers the closest matches, so short aliases don't crowd typo suggestions.
- Tests use `src/test/resources/logback-test.xml`, which logs to the console only, so tests don't write to `logs/`.

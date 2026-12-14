# 📺 Television Discord Bot

**Television** is a Discord bot built in Java with [JDA](https://github.com/discord-jda/JDA) that provides entertainment, utility, and music functionality. With commands ranging from memes and jokes to music streaming via [LavaPlayer](https://github.com/lavalink-devs/lavaplayer), Television enhances your server with a little bit of everything.

---

## ✨ Features

### 🎮 Fun & Utility Commands
- `!help` – List all available commands (`!help <command>` for details)
- `!joke` – Get a random, server-friendly joke ([JokeAPI](https://jokeapi.dev) with safe mode on). Punchlines are hidden behind a spoiler
- `!meme [subreddit]` – Fetch a random meme ([meme-api.com](https://meme-api.com)), optionally from a subreddit like `!meme wholesomememes`. NSFW and spoiler posts are skipped
- `!trivia [easy|medium|hard]` – Asks a multiple-choice question from the [Open Trivia Database](https://opentdb.com). Everyone picks an answer with the buttons, and after 20 seconds the bot shows the right answer and who got it
- `!status` – Shows the bot's uptime, server count, voice connections, ping and memory use
- `!ping` – Check bot latency
- `!webhook <message>` – Repost your message through a webhook with your name and avatar
- `!welcome` – Shows where welcome and goodbye messages go. People with **Manage Server** can change it:
  `!welcome here`, `!welcome #channel`, `!welcome off`, or `!welcome reset` to go back to the default (a channel named `#general`)

### 🎵 Music Commands (LavaPlayer)
- `!join` – Joins your voice channel
- `!leave` – Leaves the voice channel
- `!play <link or search>` – Plays a YouTube, SoundCloud, Spotify or Apple Music link (songs, playlists and albums), or searches YouTube. Pick where to search with `yt:`, `sc:`, `sp:` or `am:`, e.g. `!play am: blinding lights`. Spotify and Apple Music songs play from their YouTube match, as do SoundCloud songs that SoundCloud won't stream (many record-label uploads). Other direct links like Bandcamp or `.mp3` URLs also work
- `!queue` – Shows the current music queue
- `!skip` – Skips the current song
- `!stop` – Stops playback and clears the queue
- `!repeat` – Toggles repeat mode
- `!nowplaying` – Moves the music panel for the current track to the bottom of the chat
- `!remove <number>` – Removes a song from the queue, using its number from `!queue`
- `!move <from> <to>` – Moves a song to another place in the queue, e.g. `!move 5 1` to play song 5 next
- `!clear` – Empties the queue but keeps the current song playing
- `!seek <time>` – Jumps to a time in the current song: `!seek 1:30`, or `!seek +30` / `!seek -10` to jump forward or back
- `!volume [0-150]` – Shows or sets the volume

Whenever a song starts, the bot posts a **music panel** embed showing who requested it, how long it is
and who made it, with buttons for volume down/up, back, pause/resume, skip, shuffle, loop, stop,
AutoPlay (when the queue runs out, keeps playing similar songs from the last song's YouTube Mix, like YouTube Music's radio or Spotify's autoplay) and the playlist. Only
people in the bot's voice channel can use the buttons.

If everyone leaves the bot's voice channel, it pauses the music. If someone comes back within
3 minutes it carries on playing; otherwise it leaves the channel. Other bots don't count as listeners.

> **Why Java 25?** Since March 2026 Discord only accepts end-to-end encrypted (DAVE) voice
> connections. The library that implements this ([JDAVE](https://github.com/MinnDevelopment/jdave))
> requires Java 25, so the whole bot is built for and runs on Java 25.

---

## 🔗 Invite the Bot

[Click here to add Television to your server](https://discord.com/oauth2/authorize?client_id=949168736189939792)

---

## 🚀 Running It Yourself

### Requirements
- Java 25
- A Discord bot token
- Gradle is **not** required: the included Gradle wrapper (`gradlew` / `gradlew.bat`) downloads it

### 1. Set up the bot in the Discord Developer Portal
In [your application](https://discord.com/developers/applications) → **Bot**, turn on these
**Privileged Gateway Intents**:
- **Server Members Intent** (welcome/goodbye messages)
- **Message Content Intent** (reading `!commands`)

Without these the bot will fail to connect with a "disallowed intents" error.

### 2. Create your `.env` file
Copy `.env.example` to `.env` and fill it in:

```
TOKEN=your-bot-token
PREFIX=!
OWNER_ID=your-discord-user-id
WEBHOOK_URL=your-webhook-url
```

**Never share your `.env` file or commit it.** It is already listed in `.gitignore`.
The values can also be provided as normal environment variables instead.

**Webhook (optional, for `!webhook`):** a webhook URL lets anyone who has it post to that channel, so
treat it like a password: keep it only in `.env`, never in the README, code or screenshots.
1. In Discord, open the channel's **Edit Channel** (gear icon) → **Integrations** → **Webhooks**.
   You need the **Manage Webhooks** permission.
2. Click **New Webhook**, give it a name, and check it points at the channel you want.
3. Click **Copy Webhook URL** and paste it after `WEBHOOK_URL=` in your `.env` file.
4. Restart the bot, then try `!webhook hello` in any channel. The message appears in the webhook's
   channel with your name and avatar.

If a webhook URL ever leaks (posted publicly or committed to git), go back to **Integrations** →
**Webhooks**, **Delete Webhook**, then create a new one and update `.env`. Deleting it is the only way
to make the old URL stop working; removing it from a file doesn't, because git history keeps old versions.

**Spotify search (optional):** Spotify links work out of the box, but `!play sp: <search>` needs a free
app from the [Spotify developer dashboard](https://developer.spotify.com/dashboard). Put its client ID
and secret in `SPOTIFY_CLIENT_ID` and `SPOTIFY_CLIENT_SECRET`.

**YouTube sign-in (optional):** YouTube works without an account from home connections. Hosting
providers' servers are often blocked by YouTube ("Sign in to confirm you're not a bot"). If that happens,
link a spare Google account (YouTube may limit accounts used by bots): set `YOUTUBE_OAUTH=new`, start
the bot, enter the code it prints at <https://www.google.com/device>, then replace `new` with the
refresh token it prints.

### 3. Build
```bash
git clone https://github.com/Qwevum/Java-jda.git
cd Java-jda
./gradlew build        # Windows: gradlew.bat build
```

This runs the tests and creates `build/libs/Television.jar`, a single jar with everything included.

In IntelliJ you can also run the **Gradle → Tasks → build → build** task, or run `Television.main` directly.

### 4. Run
```bash
java -jar build/libs/Television.jar
```

Run it from the folder that contains your `.env` file.

The bot saves settings such as `!welcome` choices in a `data` folder next to it. Keep that folder
when you update the bot, or servers go back to the defaults.

---

## ☁️ Hosting on a Pterodactyl panel

1. Build the jar as above.
2. In the panel's **File Manager**, upload `build/libs/Television.jar` and your `.env` file.
3. On the **Startup** page:
   - Set the jar file name to `Television.jar`.
   - Pick the **Java 25** Docker Image. The bot won't start on older Java versions. Pterodactyl's
     official Java 25 image is `ghcr.io/pterodactyl/yolks:java_25`; if your host doesn't offer Java 25,
     ask their support to add that image.
4. Restart the server from the **Console** page. You should see `... is ready in N servers`.

To update the bot later, rebuild and upload the new `Television.jar` over the old one, then restart.

**Memory:** the bot uses roughly 100–250 MB. If your plan is small (e.g. 384 MB) and the startup
command can be edited, adding `-Xmx256M` before `-jar` keeps Java comfortably inside the limit.

---

## 🔔 Monitoring and alerts (optional)

Three independent pieces. Use a private channel (e.g. `#bot-alerts`) for all of them, and treat every
webhook URL like a password: keep it in `.env` or GitHub's secrets, never in code.

**1. Error alerts from the bot.** Create a webhook in your alerts channel (Channel Settings →
Integrations → Webhooks → New Webhook → Copy Webhook URL) and put it in `.env` as `ALERT_WEBHOOK_URL`.
The bot then posts when it comes online, when it shuts down, and when something logs an error. A flood of
errors is sent as one summary at most once a minute, so a bug can't spam the channel. Full details
stay in `logs/television.log`.

**2. "Bot is down" alerts.** Error alerts can't tell you the bot crashed, because then nothing is running
to send them. For that:
1. Create a free account at [Healthchecks.io](https://healthchecks.io) and add a check with a
   **period of 5 minutes** and a **grace time of 5 minutes**.
2. Copy the check's ping URL into `.env` as `HEARTBEAT_URL`.
3. In Healthchecks.io, open **Integrations → Discord** and pick your alerts channel.

The bot pings every 5 minutes while it's connected to Discord. If the pings stop, Healthchecks.io
posts "down" in Discord, and "up" again when the bot is back.

**3. GitHub updates.** In a second webhook (for example in `#bot-dev`):
- **Build results:** in the GitHub repository go to Settings → Secrets and variables → Actions →
  New repository secret, name it `DISCORD_WEBHOOK_URL` and paste the webhook URL. Every build then
  posts ✅ passed, ❌ failed or ⚪ cancelled with a link to the run.
- **Pushes:** in Settings → Webhooks → Add webhook, paste the same URL with `/github` added to the
  end, set the content type to `application/json` and choose **Just the push event**.

---

## 🧱 Project Structure

```
src/main/java/Qwevum/television/
├── Television.java          Entry point: logs in to Discord and registers the listener
├── Config.java              Reads settings from .env / environment variables
├── Listener.java            Handles Discord events (messages, members joining/leaving)
├── CommandManager.java      Registers commands, parses "!name args" and runs the right one
├── command/
│   ├── ICommand.java        Interface every command implements
│   ├── CommandContext.java  The message, channel, guild and args passed to a command
│   └── commands/            Fun & utility commands
├── monitoring/              Discord error alerts and the uptime heartbeat
├── settings/                Per-server settings saved in data/ (welcome channel)
├── music/                   Music commands
│   ├── DaveSupport.java     Sets up encrypted (DAVE) voice, which Discord requires
│   ├── VoiceChecks.java     Shared "are we in the same voice channel" checks
│   └── lavaplayer/          LavaPlayer glue: player per server, queue, audio sending
└── util/                    Small helpers (embeds, HTTP/JSON, time formatting, URLs)
```

---

## 🛠️ Built With
- [JDA 6](https://github.com/discord-jda/JDA) – Discord API wrapper
- [JDAVE](https://github.com/MinnDevelopment/jdave) – Discord voice encryption (DAVE)
- [LavaPlayer](https://github.com/lavalink-devs/lavaplayer) – Audio loading and playback
- [dotenv-java](https://github.com/cdimascio/dotenv-java) – `.env` file support
- [Logback](https://logback.qos.ch/) – Logging
- [Gradle](https://gradle.org/) with the [Shadow plugin](https://gradleup.com/shadow/) – Builds the single runnable jar

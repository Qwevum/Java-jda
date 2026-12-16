# 📺 Television Discord Bot

**Television** is a Discord bot built in Java with [JDA](https://github.com/discord-jda/JDA). It plays music in
voice channels from YouTube, Spotify, Apple Music and more, with a button panel, AutoPlay, lyrics, saved
server playlists, a song request channel where people just type a song name, and 24/7 mode. It picks the
music back up where it left off after a restart. It also runs trivia games, posts jokes and memes, and
welcomes new members.

Type `!help` in Discord to see everything the bot can do, or `!help <command>` to see how to use a command,
with examples.

---

## ✨ Features

### 🎵 Playing music
- `!play <link or search>` – Plays a song, playlist or album, or searches YouTube. If the bot isn't in a
  voice channel, it joins yours. Pick where to search with `yt:` (YouTube), `sc:` (SoundCloud), `sp:` (Spotify)
  or `am:` (Apple Music), e.g. `!play am: blinding lights`. After a playlist link, add `13-30` to queue only
  songs 13 to 30, or `5` to start from song 5
- `!playnext <link or search>` (`!pn`) – Like `!play`, but puts the song or playlist at the front of the queue
- `!skip` – Skips to the next song
- `!seek <time>` – Jumps to a time in the current song: `!seek 1:30`, or `!seek +30` / `!seek -10` to jump forward or back
- `!volume [0-150]` – Shows or sets the volume
- `!loop [off|song|queue]` – Loops nothing, the current song, or the whole queue. With no word it moves to the next mode
- `!repeat` – Turns song loop on or off (a shortcut for `!loop song`)
- `!stop` – Stops the music and empties the queue
- `!join` / `!leave` – Joins or leaves your voice channel. You usually don't need `!join`: `!play` and the
  song request channel join by themselves

### 📜 Queue
- `!queue` – Shows the songs waiting to play, numbered
- `!remove <number>` – Takes a song out of the queue, using its number from `!queue`
- `!move <from> <to>` – Moves a song to another place in the queue, e.g. `!move 5 1` to play song 5 next
- `!skipto <number>` (`!jump`) – Jumps to a song in the queue, skipping the ones before it
- `!shuffle` – Shuffles the queue
- `!clear` – Empties the queue but keeps the current song playing
- `!playlist save|play|list|show|delete <name>` (`!pl`) – Saves the current song and queue as a server
  playlist and plays it again later. Each server keeps up to 25 playlists of 200 songs. Only the person
  who saved a playlist, or someone with Manage Server, can replace or delete it

### 🎤 Song info
- `!lyrics [song]` (`!ly`) – Shows the current song's lyrics, or another song's, from [LRCLIB](https://lrclib.net),
  with buttons to turn the pages
- `!grab` (`!save`) – Sends you the current song in a DM, so you can find it later
- `!nowplaying` – Moves the music panel for the current song to the bottom of the chat
- `!history` – Shows the last 25 songs played, newest first, and who asked for each (kept after `!stop`)

### 🎛️ Music features
- **Music panel:** whenever a song starts, the bot posts an embed showing who requested it, how long it is
  and who made it, with buttons for volume down/up, back, pause/resume, skip, shuffle, loop (off, song,
  queue), stop, AutoPlay and the playlist. Only people in the bot's voice channel can use those. Anyone can
  use 🎤 **Lyrics** (shown only to them) and 📌 **Save song** (sends the song to their DMs), so the chat stays clean.
- **AutoPlay:** when the queue runs out, the bot keeps playing similar songs from the last song's YouTube
  Mix, like YouTube Music's radio or Spotify's autoplay.
- **Song request channel:** in the channel set with `!musicchannel`, any message that isn't a command is
  played like `!play`, so people just type a song name or paste a link. The bot joins the sender's voice
  channel by itself, deletes the request, and removes its own replies after 15 seconds, so the channel only
  keeps the music panel.
- **Leaves empty channels:** if everyone leaves the bot's voice channel, it pauses the music. If someone
  comes back within 3 minutes it carries on playing; otherwise it leaves. Other bots don't count as listeners.
  With `!247 on` it stays in the channel instead.
- **Picks up after a restart:** the bot saves each server's voice channel, song (and how far into it),
  queue, volume, loop and AutoPlay in `data/music-sessions.json`. When it starts again, it rejoins and
  carries on, as long as someone is still in the channel (or 24/7 is on).

**Where the music comes from:** Spotify and Apple Music songs play from their YouTube match, found by the
song's ISRC code. Other direct links like Bandcamp or `.mp3` URLs also work. SoundCloud streams currently
fail in LavaPlayer ([lavaplayer#204](https://github.com/lavalink-devs/lavaplayer/issues/204)), so SoundCloud
songs play from their YouTube match when there is one. That's an upstream problem, not a bug in this bot.

### 🎲 Fun
- `!trivia [easy|medium|hard]` – Asks a multiple-choice question from the [Open Trivia Database](https://opentdb.com).
  Everyone picks an answer with the buttons, and after 20 seconds the bot shows the right answer and who got it
- `!joke` – A random, server-friendly joke ([JokeAPI](https://jokeapi.dev) with safe mode on). Punchlines are hidden behind a spoiler
- `!meme [subreddit]` – A random meme ([meme-api.com](https://meme-api.com)), optionally from a subreddit like
  `!meme wholesomememes`. NSFW and spoiler posts are skipped
- `!webhook <message>` – Reposts your message through a webhook with your name and avatar (needs `WEBHOOK_URL`, see below)

### ⚙️ Server settings
Anyone can see these settings; changing them needs the **Manage Server** permission.
- `!welcome` – Shows where welcome and goodbye messages go. Change it with `!welcome here`,
  `!welcome #channel`, `!welcome off`, or `!welcome reset` to go back to the default (a channel named `#general`)
- `!musicchannel` – Shows the song request channel. Set it with `!musicchannel here`,
  `!musicchannel #channel` or `!musicchannel off`
- `!247` – Shows 24/7 mode. With `!247 on` the bot stays in its voice channel when everyone leaves (the
  music still pauses until someone returns) and rejoins it after a restart. `!247 off` turns it back off

### 🛠️ Bot info
- `!help [command]` – Shows what the bot can do, grouped by topic. `!help <command>` shows how to use one
  command, with examples, and suggests the right name for typos
- `!status` – Shows the bot's uptime, server count, voice connections, ping and memory use
- `!ping` – Shows how fast the bot is responding

> **Why Java 25?** Since March 2026 Discord only accepts end-to-end encrypted (DAVE) voice
> connections. The library that implements this ([JDAVE](https://github.com/MinnDevelopment/jdave))
> requires Java 25, so the whole bot is built for and runs on Java 25.

---

## 🔗 Invite the Bot

[Click here to add Television to your server](https://discord.com/oauth2/authorize?client_id=949168736189939792)

### Permissions
The invite asks for only what the bot uses:

| Permission | What it's for |
|---|---|
| **View Channels** | Seeing the channels where people type commands |
| **Send Messages** | Replying to commands |
| **Embed Links** | Almost every reply is an embed: help, the music panel, trivia, jokes |
| **Connect** | Joining voice channels |
| **Speak** | Playing music |

**For the song request channel**, also give the bot **Manage Messages** in that channel only (Edit Channel
→ Permissions → add the bot → Manage Messages ✅), so it can delete requests. It isn't in the invite on
purpose: granted there, it would let the bot delete messages in every channel. `!musicchannel` reminds you
if it's missing.

The bot never needs Administrator. `!webhook` uses a webhook you create yourself, so the bot doesn't need
Manage Webhooks either.

If the bot was added before these permissions were set, an admin can tick the missing ones on the bot's
role in Server Settings → Roles, or add the bot again with the link above.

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

Then set what the invite link asks for. In **Installation**:
1. Under **Installation Contexts**, keep **Guild Install** ticked.
2. Set **Install Link** to **Discord Provided Link**.
3. Under **Default Install Settings → Guild Install**, add the **bot** scope, then tick **View Channels**,
   **Send Messages**, **Embed Links**, **Connect** and **Speak**. See [Permissions](#permissions) for why
   Manage Messages is left out.
4. Save, and use the link shown there to invite the bot.

### 2. Create your `.env` file
Copy `.env.example` to `.env` and fill it in:

```
TOKEN=your-bot-token
PREFIX=!
OWNER_ID=your-discord-user-id

# Optional
#WEBHOOK_URL=
#SPOTIFY_CLIENT_ID=
#SPOTIFY_CLIENT_SECRET=
#YOUTUBE_OAUTH=
#ALERT_WEBHOOK_URL=
#HEARTBEAT_URL=
#LYRICS_CONTACT=
```

Only `TOKEN` is required. `.env.example` explains every key; the optional ones are covered below and in
[Monitoring and alerts](#-monitoring-and-alerts-optional).

**Owner command:** `OWNER_ID` is your own Discord user ID (turn on Developer Mode in Discord's settings,
then right-click your name → Copy User ID). It lets you, and only you, type `!shutdown` to stop the bot
cleanly. `!shutdown` isn't listed in `!help`.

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

**Lyrics contact (optional):** `!lyrics` uses the free [LRCLIB](https://lrclib.net) API, which asks apps
to say who they are. The bot sends "Television Discord bot" on its own. If you set `LYRICS_CONTACT` to a
link or email (for example your fork's GitHub page), it's added so LRCLIB can reach you if your bot causes
problems. Leave it out to send nothing about you.

**Saved data:** the bot keeps its state in a `data/` folder next to the jar: `guild-settings.json`
(welcome and song request channels, 24/7), `playlists.json` (saved playlists) and `music-sessions.json`
(what was playing, for picking up after a restart). Back up `data/` if you move the bot.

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

The bot saves each server's `!welcome` and `!musicchannel` choices in a `data` folder next to it. Keep that folder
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
│   ├── ICommand.java        Interface every command implements, including its !help text, usage and examples
│   ├── HelpCategory.java    The sections !help groups commands into
│   ├── CommandContext.java  The message, channel, guild and args passed to a command
│   └── commands/            Fun & utility commands
├── monitoring/              Discord error alerts and the uptime heartbeat
├── settings/                Per-server settings saved in data/ (welcome and song request channels, 24/7)
├── music/                   Music commands, the music panel and the song request channel
│   ├── DaveSupport.java     Sets up encrypted (DAVE) voice, which Discord requires
│   ├── VoiceChecks.java     Shared voice channel checks, and joining the user's channel
│   ├── lavaplayer/          LavaPlayer glue: player per server, queue, loop modes, audio sending
│   ├── lyrics/              LRCLIB lyrics lookup and title cleaning
│   └── saved/               Saved playlists and picking up the music after a restart
└── util/                    Small helpers (embeds, HTTP/JSON, time formatting, URLs)
```

---

## 🛠️ Built With
- [JDA 6](https://github.com/discord-jda/JDA) – Discord API wrapper
- [JDAVE](https://github.com/MinnDevelopment/jdave) – Discord voice encryption (DAVE)
- [LavaPlayer](https://github.com/lavalink-devs/lavaplayer) – Audio loading and playback
- [youtube-source](https://github.com/lavalink-devs/youtube-source) – YouTube playback for LavaPlayer
- [LavaSrc](https://github.com/topi314/LavaSrc) – Spotify and Apple Music support, played from their YouTube match
- [LRCLIB](https://lrclib.net) – Free lyrics API used by `!lyrics`
- [dotenv-java](https://github.com/cdimascio/dotenv-java) – `.env` file support
- [Logback](https://logback.qos.ch/) – Logging
- [Gradle](https://gradle.org/) with the [Shadow plugin](https://gradleup.com/shadow/) – Builds the single runnable jar

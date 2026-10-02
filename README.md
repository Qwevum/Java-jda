# 📺 Television Discord Bot

**Television** is a Discord bot written in Java with [JDA](https://github.com/discord-jda/JDA). It has fun commands, a few utilities, and music playback through [LavaPlayer](https://github.com/lavalink-devs/lavaplayer).

[**➕ Invite Television to your server**](https://discord.com/oauth2/authorize?client_id=949168736189939792)

---

## ✨ Commands

The default prefix is `!`. You can change it in your `.env` file (see [Configuration](#configuration)).

### 🎮 General

| Command | Description |
|---|---|
| `!help [command]` | Lists every command, or shows help for one command. Aliases: `!commands`, `!cmds`, `!commandlist` |
| `!ping` | Shows the bot's latency to Discord |
| `!joke` | Posts a random joke |
| `!meme` | Posts a random meme |
| `!webhook <message>` | Sends your message through the configured webhook, using your name and avatar |
| `!eventwaiter` | Demo of the JDA-Utilities `EventWaiter` |
| `!shutdown` | Shuts the bot down (only works for `OWNER_ID`) |

### 🎵 Music

| Command | Description |
|---|---|
| `!join` | Joins your voice channel |
| `!play <url or search>` | Plays a link or adds it to the queue. Text that isn't a URL is searched on **SoundCloud** |
| `!nowplaying` | Shows the track that's playing now |
| `!queue` | Shows the queued tracks |
| `!skip` | Skips the current track |
| `!repeat` | Turns repeat for the current track on or off |
| `!stop` | Stops playback and clears the queue |
| `!leave` | Leaves the voice channel |

> **Note:** To use `!play`, you and the bot must be in the same voice channel, so run `!join` first. YouTube playback is unreliable right now; SoundCloud links and searches work best.

---

## 🚀 Running Your Own Instance

### Requirements

- **Java 17** or newer
- A Discord bot application, created in the [Discord Developer Portal](https://discord.com/developers/applications)
- *(Optional)* A Discord webhook URL, needed for `!webhook`

The repository includes the Gradle wrapper, so you don't need to install Gradle.

### 1. Set up the Discord application

1. In the Developer Portal, open your application and go to **Bot**.
2. Copy the bot **token**.
3. Under **Privileged Gateway Intents**, turn on:
   - **Server Members Intent**, used for the welcome and goodbye messages
   - **Message Content Intent**, which prefix commands need in order to work
4. Invite the bot with the `bot` scope and these permissions: *Send Messages*, *Embed Links*, *Read Message History*, *Add Reactions*, *Connect*, and *Speak*.

### 2. Clone the repository

```bash
git clone https://github.com/qwevum/java-jda.git
cd java-jda
```

### 3. Configuration

Create a `.env` file in the project root:

```env
TOKEN=your-bot-token
PREFIX=!
OWNER_ID=your-discord-user-id
WEBHOOK_URL=https://discord.com/api/webhooks/<id>/<token>
```

| Key | Required | Purpose |
|---|---|---|
| `TOKEN` | ✅ | Bot token from the Developer Portal |
| `PREFIX` | ✅ | Command prefix, such as `!` |
| `OWNER_ID` | ✅ | Your Discord user ID. Only this user can run `!shutdown` |
| `WEBHOOK_URL` | ⚠️ | The webhook that `!webhook` posts to. The bot reads it at startup, so give it a valid URL |

> ⚠️ **Never commit your `.env` file.** It is already listed in `.gitignore`. If a token or webhook URL is ever leaked, regenerate it in Discord right away.

### 4. Build and run

Run the bot straight from Gradle:

```bash
./gradlew run          # macOS / Linux
gradlew.bat run        # Windows
```

Or build a standalone "fat" JAR with the Shadow plugin and run that:

```bash
./gradlew shadowJar
java -jar build/libs/Java-jda-1.0-all.jar
```

The `.env` file must be in the directory you run the bot from. Once the bot connects, the console prints `<BotName>#1234 is ready`.

---

## 🗂️ Project Structure

```
src/main/java/Qwevum/television/
├── Television.java          # Entry point: builds the JDA client
├── Listener.java            # Event handling (messages, member join/leave)
├── CommandManager.java      # Registers commands and routes them by prefix
├── Config.java              # Reads .env values with java-dotenv
├── command/
│   ├── ICommand.java        # Command interface (name, help, aliases)
│   ├── CommandContext.java
│   └── commands/            # General commands (help, ping, meme, ...)
└── music/                   # Music commands
    └── lavaplayer/          # Player manager, track scheduler, audio send handler
```

### Adding a command

1. Create a class that implements `ICommand`, with `handle`, `getName`, `getHelp`, and optionally `getAliases`.
2. Register it in the `CommandManager` constructor with `addCommand(new YourCommand());`.

---

## 📦 Built With

- [JDA 4.4](https://github.com/discord-jda/JDA): Discord API wrapper
- [LavaPlayer](https://github.com/lavalink-devs/lavaplayer): audio playback
- [JDA-Utilities](https://github.com/JDA-Applications/JDA-Utilities): `EventWaiter`
- [BotCommons](https://github.com/duncte123/botCommons): embed and web utilities
- [discord-webhooks](https://github.com/MinnDevelopment/discord-webhooks): webhook client
- [java-dotenv](https://github.com/cdimascio/dotenv-java): `.env` loading

---

Made by **Qwevum**

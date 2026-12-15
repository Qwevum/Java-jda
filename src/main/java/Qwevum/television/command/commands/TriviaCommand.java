package Qwevum.television.command.commands;

import Qwevum.television.Config;
import Qwevum.television.command.CommandContext;
import Qwevum.television.command.HelpCategory;
import Qwevum.television.command.ICommand;
import Qwevum.television.util.Embeds;
import Qwevum.television.util.Http;
import net.dv8tion.jda.api.EmbedBuilder;
import net.dv8tion.jda.api.components.actionrow.ActionRow;
import net.dv8tion.jda.api.components.buttons.Button;
import net.dv8tion.jda.api.components.buttons.ButtonStyle;
import net.dv8tion.jda.api.entities.MessageEmbed;
import net.dv8tion.jda.api.entities.channel.middleman.MessageChannel;
import net.dv8tion.jda.api.events.interaction.component.ButtonInteractionEvent;
import net.dv8tion.jda.api.utils.data.DataArray;
import net.dv8tion.jda.api.utils.data.DataObject;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.Set;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ThreadLocalRandom;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicLong;

/** A multiple-choice question from the Open Trivia Database. Everyone gets one answer; results show after the timer. */
public class TriviaCommand implements ICommand {
    private static final Logger LOGGER = LoggerFactory.getLogger(TriviaCommand.class);
    public static final String BUTTON_PREFIX = "trivia:";
    static final Duration ROUND_TIME = Duration.ofSeconds(20);
    private static final Set<String> DIFFICULTIES = Set.of("easy", "medium", "hard");
    private static final String[] LETTERS = {"🇦", "🇧", "🇨", "🇩"};

    private static final AtomicLong NEXT_ROUND = new AtomicLong();
    // Running rounds by round id, and the channels that have one, so a channel only runs one at a time
    private static final Map<Long, Round> ROUNDS = new ConcurrentHashMap<>();
    private static final Set<Long> BUSY_CHANNELS = ConcurrentHashMap.newKeySet();

    record Question(String category, String difficulty, String text, List<String> answers, int correct) {}

    private static final class Round {
        final long id;
        final Question question;
        final MessageChannel channel;
        // Each person's first pick; later clicks don't change it
        final Map<Long, Integer> picks = new ConcurrentHashMap<>();
        volatile long messageId;

        Round(long id, Question question, MessageChannel channel) {
            this.id = id;
            this.question = question;
            this.channel = channel;
        }
    }

    @Override
    public void handle(CommandContext ctx) {
        final MessageChannel channel = ctx.getChannel();
        final String difficulty = ctx.getArgs().isEmpty() ? null : ctx.getArgs().get(0).toLowerCase();

        if (difficulty != null && !DIFFICULTIES.contains(difficulty)) {
            channel.sendMessage("Pick `easy`, `medium` or `hard`, or leave it out for any difficulty.").queue();
            return;
        }

        if (!BUSY_CHANNELS.add(channel.getIdLong())) {
            channel.sendMessage("There's already a question running here. Answer that one first!").queue();
            return;
        }

        final String url = "https://opentdb.com/api.php?amount=1&type=multiple&encode=url3986"
                + (difficulty == null ? "" : "&difficulty=" + difficulty);

        Http.getJson(url).thenAccept((json) -> {
            final int code = json.getInt("response_code", -1);

            // 5 is Open Trivia DB's "one question every 5 seconds" limit
            if (code == 5) {
                BUSY_CHANNELS.remove(channel.getIdLong());
                channel.sendMessage("Trivia needs a few seconds between questions. Try again in a moment.").queue();
                return;
            }

            start(channel, parse(json, ThreadLocalRandom.current()));
        }).exceptionally((error) -> {
            BUSY_CHANNELS.remove(channel.getIdLong());
            LOGGER.warn("Trivia API request failed: {}", error.toString());
            channel.sendMessage("I couldn't get a trivia question right now, try again later.").queue();
            return null;
        });
    }

    private static void start(MessageChannel channel, Question question) {
        final Round round = new Round(NEXT_ROUND.incrementAndGet(), question, channel);

        ROUNDS.put(round.id, round);
        channel.sendMessageEmbeds(questionEmbed(question)).setComponents(buttons(round, false)).queue((sent) -> {
            round.messageId = sent.getIdLong();
            CompletableFuture.delayedExecutor(ROUND_TIME.toMillis(), TimeUnit.MILLISECONDS).execute(() -> reveal(round));
        }, (error) -> {
            ROUNDS.remove(round.id);
            BUSY_CHANNELS.remove(channel.getIdLong());
        });
    }

    /** Called for every button click; ignores buttons that aren't trivia answers. */
    public static void handleButton(ButtonInteractionEvent event) {
        final String id = event.getComponentId();

        if (!id.startsWith(BUTTON_PREFIX)) {
            return;
        }

        final String[] parts = id.substring(BUTTON_PREFIX.length()).split(":");
        final Round round = parts.length == 2 ? ROUNDS.get(parseLong(parts[0])) : null;

        if (round == null) {
            event.reply("This question has already ended.").setEphemeral(true).queue();
            return;
        }

        final int choice = (int) parseLong(parts[1]);

        if (choice < 0 || choice >= round.question.answers().size()) {
            event.reply("That isn't one of the answers.").setEphemeral(true).queue();
            return;
        }

        final Integer earlier = round.picks.putIfAbsent(event.getUser().getIdLong(), choice);

        if (earlier != null) {
            event.reply("You already answered **" + round.question.answers().get(earlier) + "**. No changing answers!")
                    .setEphemeral(true).queue();
            return;
        }

        event.reply("🔒 Locked in **" + round.question.answers().get(choice) + "**. The answer shows when time is up.")
                .setEphemeral(true).queue();
    }

    private static void reveal(Round round) {
        ROUNDS.remove(round.id);
        BUSY_CHANNELS.remove(round.channel.getIdLong());

        final Question question = round.question;
        final List<String> winners = new ArrayList<>();

        round.picks.forEach((userId, pick) -> {
            if (pick == question.correct()) {
                winners.add("<@" + userId + ">");
            }
        });

        final String result = "✅ The answer was **" + LETTERS[question.correct()] + " " + question.answers().get(question.correct()) + "**.\n"
                + (winners.isEmpty() ? "Nobody got it this time."
                : "Got it right: " + String.join(", ", winners))
                + "\n" + round.picks.size() + (round.picks.size() == 1 ? " person" : " people") + " answered.";

        final MessageEmbed embed = new EmbedBuilder(questionEmbed(question))
                .addField("Results", result, false)
                .setFooter("Play again with " + Config.prefix() + "trivia")
                .build();

        // Editing a message never pings, so the mentions just show names
        round.channel.editMessageEmbedsById(round.messageId, embed).setComponents(buttons(round, true)).queue(null,
                (error) -> LOGGER.warn("Could not show the trivia results: {}", error.toString()));
    }

    private static MessageEmbed questionEmbed(Question question) {
        final StringBuilder answers = new StringBuilder();

        for (int i = 0; i < question.answers().size(); i++) {
            answers.append(LETTERS[i]).append(' ').append(question.answers().get(i)).append('\n');
        }

        return Embeds.defaultEmbed()
                .setTitle("🧠 " + question.text())
                .setDescription(answers)
                .setAuthor("Trivia • " + question.category() + " • " + capitalize(question.difficulty()))
                .setFooter("Pick an answer within " + ROUND_TIME.toSeconds() + " seconds. Only your first pick counts.")
                .build();
    }

    /** Lettered buttons; once the round is over they're disabled and the right one turns green. */
    private static ActionRow buttons(Round round, boolean finished) {
        final List<Button> buttons = new ArrayList<>();

        for (int i = 0; i < round.question.answers().size(); i++) {
            final ButtonStyle style = finished && i == round.question.correct() ? ButtonStyle.SUCCESS : ButtonStyle.SECONDARY;
            final String label = String.valueOf((char) ('A' + i));

            buttons.add(Button.of(style, BUTTON_PREFIX + round.id + ":" + i, label).withDisabled(finished));
        }

        return ActionRow.of(buttons);
    }

    /** Reads one question from an Open Trivia DB answer (url3986 encoding) and shuffles its answers. */
    static Question parse(DataObject json, Random random) {
        final DataArray results = json.getArray("results");

        if (json.getInt("response_code", -1) != 0 || results.isEmpty()) {
            throw new IllegalStateException("Open Trivia DB returned " + json);
        }

        final DataObject result = results.getObject(0);
        final String correct = decode(result.getString("correct_answer"));
        final List<String> answers = new ArrayList<>();
        final DataArray incorrect = result.getArray("incorrect_answers");

        answers.add(correct);

        for (int i = 0; i < incorrect.length(); i++) {
            answers.add(decode(incorrect.getString(i)));
        }

        Collections.shuffle(answers, random);

        return new Question(decode(result.getString("category")), decode(result.getString("difficulty")),
                shorten(decode(result.getString("question"))), List.copyOf(answers), answers.indexOf(correct));
    }

    private static String decode(String text) {
        return URLDecoder.decode(text, StandardCharsets.UTF_8);
    }

    private static String shorten(String text) {
        return text.length() <= MessageEmbed.TITLE_MAX_LENGTH - 3 ? text : text.substring(0, MessageEmbed.TITLE_MAX_LENGTH - 4) + "…";
    }

    private static String capitalize(String text) {
        return text.isEmpty() ? text : Character.toUpperCase(text.charAt(0)) + text.substring(1);
    }

    private static long parseLong(String text) {
        try {
            return Long.parseLong(text);
        } catch (NumberFormatException e) {
            return -1;
        }
    }

    @Override
    public String getName() {
        return "trivia";
    }

    @Override
    public String getHelp() {
        return "Asks a multiple-choice question from the Open Trivia Database. Everyone answers with the buttons, and only your first pick counts. After " + ROUND_TIME.toSeconds() + " seconds I show the right answer and who got it.";
    }

    @Override
    public String getSummary() {
        return "A question for everyone. Answer with the buttons";
    }

    @Override
    public HelpCategory getCategory() {
        return HelpCategory.FUN;
    }

    @Override
    public List<String> getUsage() {
        return List.of("trivia [easy|medium|hard]");
    }

    @Override
    public List<String> getExamples() {
        return List.of("trivia", "trivia hard");
    }
}

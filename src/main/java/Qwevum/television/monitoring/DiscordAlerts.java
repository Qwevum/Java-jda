package Qwevum.television.monitoring;

import ch.qos.logback.classic.Level;
import ch.qos.logback.classic.LoggerContext;
import ch.qos.logback.classic.spi.ILoggingEvent;
import ch.qos.logback.classic.spi.IThrowableProxy;
import ch.qos.logback.classic.spi.StackTraceElementProxy;
import ch.qos.logback.core.AppenderBase;
import net.dv8tion.jda.api.utils.data.DataArray;
import net.dv8tion.jda.api.utils.data.DataObject;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;

/**
 * Posts the bot's errors, and when it comes online or shuts down, to a Discord channel through a webhook
 * (ALERT_WEBHOOK_URL). It uses plain HTTP instead of the bot's own connection, so alerts still arrive when
 * that connection is what's broken.
 *
 * <p>The first error is sent within a few seconds. Errors after that are collected and sent as one summary
 * at most once a minute, so a bug that logs hundreds of errors can't flood the channel.
 */
public final class DiscordAlerts {
    private static final Logger LOGGER = LoggerFactory.getLogger(DiscordAlerts.class);
    private static final long MIN_GAP_MS = TimeUnit.MINUTES.toMillis(1);
    private static final long CHECK_EVERY_MS = TimeUnit.SECONDS.toMillis(5);

    private static volatile DiscordAlerts instance;

    private final URI webhook;
    private final HttpClient http = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(10)).build();
    private final AlertBatch batch = new AlertBatch();
    private final ScheduledExecutorService scheduler = Executors.newSingleThreadScheduledExecutor((task) -> {
        final Thread thread = new Thread(task, "discord-alerts");
        thread.setDaemon(true);
        return thread;
    });
    private volatile long lastSent;

    private DiscordAlerts(URI webhook) {
        this.webhook = webhook;
    }

    /**
     * Starts sending ERROR logs to the webhook. Does nothing when the URL is missing; logs a warning and
     * does nothing when it isn't a valid web address.
     */
    public static void install(String webhookUrl) {
        if (webhookUrl == null || webhookUrl.isBlank()) {
            return;
        }

        final URI uri;

        try {
            uri = URI.create(webhookUrl.trim());

            if (!"https".equals(uri.getScheme())) {
                throw new IllegalArgumentException("not an https address");
            }
        } catch (IllegalArgumentException e) {
            LOGGER.warn("ALERT_WEBHOOK_URL in .env isn't a valid webhook URL, so Discord alerts are off");
            return;
        }

        start(uri);
        LOGGER.info("Errors will also be posted to the Discord alerts webhook");
    }

    /** Attaches to the logs and starts the timer. Separate from install() so tests can use a local address. */
    static void start(URI uri) {
        final DiscordAlerts alerts = new DiscordAlerts(uri);
        final LoggerContext context = (LoggerContext) LoggerFactory.getILoggerFactory();
        final ErrorAppender appender = new ErrorAppender(alerts);

        appender.setContext(context);
        appender.setName("DISCORD_ALERTS");
        appender.start();
        context.getLogger(org.slf4j.Logger.ROOT_LOGGER_NAME).addAppender(appender);

        alerts.scheduler.scheduleWithFixedDelay(alerts::flushIfDue, CHECK_EVERY_MS, CHECK_EVERY_MS, TimeUnit.MILLISECONDS);
        // Ctrl+C, the hosting panel's Stop button and !shutdown all end here
        Runtime.getRuntime().addShutdownHook(new Thread(alerts::onExit, "discord-alerts-shutdown"));

        instance = alerts;
    }

    /** Posts a short status message, like "online", when alerts are set up. */
    public static void notice(String text) {
        final DiscordAlerts alerts = instance;

        if (alerts != null) {
            alerts.scheduler.execute(() -> alerts.post(text));
        }
    }

    private void flushIfDue() {
        if (!this.batch.isEmpty() && System.currentTimeMillis() - this.lastSent >= MIN_GAP_MS) {
            final String text = this.batch.take();

            if (text != null) {
                this.lastSent = System.currentTimeMillis();
                post(text);
            }
        }
    }

    private void onExit() {
        this.scheduler.shutdown();

        final String pending = this.batch.take();

        if (pending != null) {
            post(pending);
        }

        post("⚪ **Television is shutting down.**");
    }

    private void post(String text) {
        final String body = DataObject.empty()
                .put("content", AlertBatch.shorten(text, AlertBatch.MAX_LENGTH))
                .put("username", "Television alerts")
                // Error text could contain @everyone; never ping anyone
                .put("allowed_mentions", DataObject.empty().put("parse", DataArray.empty()))
                .toString();

        final HttpRequest request = HttpRequest.newBuilder(this.webhook)
                .timeout(Duration.ofSeconds(10))
                .header("Content-Type", "application/json")
                .header("User-Agent", "Television Discord Bot")
                .POST(HttpRequest.BodyPublishers.ofString(body))
                .build();

        try {
            final HttpResponse<Void> response = this.http.send(request, HttpResponse.BodyHandlers.discarding());

            if (response.statusCode() / 100 != 2) {
                // WARN, not ERROR: an ERROR here would be sent to this same webhook again
                LOGGER.warn("Discord rejected an alert (HTTP {}). Check ALERT_WEBHOOK_URL in .env.", response.statusCode());
            }
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        } catch (Exception e) {
            LOGGER.warn("Couldn't send an alert to Discord: {}", e.toString());
        }
    }

    /** Hands every ERROR log line to the batch. */
    private static final class ErrorAppender extends AppenderBase<ILoggingEvent> {
        private final DiscordAlerts alerts;

        private ErrorAppender(DiscordAlerts alerts) {
            this.alerts = alerts;
        }

        @Override
        protected void append(ILoggingEvent event) {
            if (!event.getLevel().isGreaterOrEqual(Level.ERROR) || event.getLoggerName().equals(DiscordAlerts.class.getName())) {
                return;
            }

            final String logger = event.getLoggerName();
            final String source = logger.substring(logger.lastIndexOf('.') + 1);

            this.alerts.batch.add(source, event.getFormattedMessage(), describe(event.getThrowableProxy()));
        }

        /** The exception and the first few lines of where it happened, or null if there isn't one. */
        private static String describe(IThrowableProxy error) {
            if (error == null) {
                return null;
            }

            final StringBuilder text = new StringBuilder(error.getClassName());

            if (error.getMessage() != null) {
                text.append(": ").append(error.getMessage());
            }

            final StackTraceElementProxy[] frames = error.getStackTraceElementProxyArray();

            for (int i = 0; i < Math.min(4, frames.length); i++) {
                text.append("\n    ").append(frames[i].getSTEAsString());
            }

            if (error.getCause() != null) {
                text.append("\nCaused by ").append(error.getCause().getClassName());

                if (error.getCause().getMessage() != null) {
                    text.append(": ").append(error.getCause().getMessage());
                }
            }

            return text.toString();
        }
    }
}

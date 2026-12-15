package Qwevum.television.monitoring;

import net.dv8tion.jda.api.JDA;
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
 * Tells an uptime monitor (HEARTBEAT_URL, for example a Healthchecks.io check) that the bot is alive, every
 * 5 minutes, but only while it's connected to Discord. When the pings stop, because the bot crashed, the
 * server went down or Discord disconnected it, the monitor sends you an alert. The bot can't do that itself
 * when it isn't running.
 */
public final class Heartbeat {
    private static final Logger LOGGER = LoggerFactory.getLogger(Heartbeat.class);
    private static final long EVERY_MINUTES = 5;

    private Heartbeat() {}

    /** Starts pinging. Does nothing when the URL is missing. */
    public static void start(JDA jda, String url) {
        if (url == null || url.isBlank()) {
            return;
        }

        final URI uri;

        try {
            uri = URI.create(url.trim());

            if (!"https".equals(uri.getScheme()) && !"http".equals(uri.getScheme())) {
                throw new IllegalArgumentException("not a web address");
            }
        } catch (IllegalArgumentException e) {
            LOGGER.warn("HEARTBEAT_URL in .env isn't a valid web address, so the heartbeat is off");
            return;
        }

        final HttpClient http = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(10)).build();
        final ScheduledExecutorService scheduler = Executors.newSingleThreadScheduledExecutor((task) -> {
            final Thread thread = new Thread(task, "heartbeat");
            thread.setDaemon(true);
            return thread;
        });

        scheduler.scheduleAtFixedRate(() -> ping(jda, http, uri), 1, EVERY_MINUTES * 60, TimeUnit.SECONDS);
        LOGGER.info("Sending a heartbeat every {} minutes while connected to Discord", EVERY_MINUTES);
    }

    private static void ping(JDA jda, HttpClient http, URI uri) {
        if (jda.getStatus() != JDA.Status.CONNECTED) {
            return;
        }

        final HttpRequest request = HttpRequest.newBuilder(uri)
                .timeout(Duration.ofSeconds(10))
                .header("User-Agent", "Television Discord Bot")
                .GET()
                .build();

        try {
            final HttpResponse<Void> response = http.send(request, HttpResponse.BodyHandlers.discarding());

            if (response.statusCode() / 100 != 2) {
                LOGGER.warn("Heartbeat got HTTP {}. Check HEARTBEAT_URL in .env.", response.statusCode());
            }
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        } catch (Exception e) {
            // WARN: the monitor being unreachable for a moment isn't worth an error alert
            LOGGER.warn("Heartbeat failed: {}", e.toString());
        }
    }
}

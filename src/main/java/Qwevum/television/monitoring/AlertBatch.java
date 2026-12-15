package Qwevum.television.monitoring;

import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Collects errors between two alert messages and turns them into one short Discord message: the first error
 * in full, then how many more there were and which ones repeated most. One bug can log hundreds of errors a
 * minute, so this keeps the alerts channel readable and under Discord's limits.
 */
final class AlertBatch {
    /** Discord rejects messages longer than this. */
    static final int MAX_LENGTH = 2000;
    private static final int MAX_DETAIL = 1200;
    private static final int MOST_COMMON = 3;

    private String firstSource;
    private String firstDetail;
    private int count;
    // "source: message" of every error, in the order first seen, with how often it happened
    private final Map<String, Integer> repeats = new LinkedHashMap<>();

    synchronized void add(String source, String message, String detail) {
        if (this.count == 0) {
            this.firstSource = source;
            this.firstDetail = detail == null || detail.isBlank() ? message : message + "\n" + detail;
        }

        this.count++;
        this.repeats.merge(source + ": " + oneLine(message), 1, Integer::sum);
    }

    synchronized boolean isEmpty() {
        return this.count == 0;
    }

    /** Builds the message for everything collected so far and starts a new batch. Returns null if empty. */
    synchronized String take() {
        if (this.count == 0) {
            return null;
        }

        final StringBuilder text = new StringBuilder()
                .append("🔴 **Error** in `").append(clean(this.firstSource)).append("`\n")
                .append("```\n").append(shorten(clean(this.firstDetail), MAX_DETAIL)).append("\n```");

        if (this.count > 1) {
            text.append("\n…and ").append(this.count - 1).append(this.count == 2 ? " more error." : " more errors.");

            if (this.repeats.size() > 1 || this.count > 2) {
                text.append(" Most common:");
                this.repeats.entrySet().stream()
                        .sorted(Map.Entry.<String, Integer>comparingByValue(Comparator.reverseOrder()))
                        .limit(MOST_COMMON)
                        .forEach((entry) -> text.append("\n• ").append(entry.getValue()).append("× ")
                                .append(shorten(clean(entry.getKey()), 150)));
            }
        }

        text.append("\nFull details are in `logs/television.log`.");

        this.count = 0;
        this.firstSource = null;
        this.firstDetail = null;
        this.repeats.clear();

        return shorten(text.toString(), MAX_LENGTH);
    }

    private static String oneLine(String text) {
        final int newline = text.indexOf('\n');
        return newline == -1 ? text : text.substring(0, newline);
    }

    /** Stops text from closing the code block or the inline code early. */
    private static String clean(String text) {
        return text == null ? "" : text.replace("```", "'''").replace('`', '\'');
    }

    static String shorten(String text, int max) {
        return text.length() <= max ? text : text.substring(0, max - 1) + "…";
    }
}

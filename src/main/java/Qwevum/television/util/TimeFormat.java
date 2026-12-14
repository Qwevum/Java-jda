package Qwevum.television.util;

import java.util.concurrent.TimeUnit;

public final class TimeFormat {
    private TimeFormat() {}

    /** Formats a duration in milliseconds as HH:MM:SS. */
    public static String format(long timeInMillis) {
        final long hours = TimeUnit.MILLISECONDS.toHours(timeInMillis);
        final long minutes = TimeUnit.MILLISECONDS.toMinutes(timeInMillis) % 60;
        final long seconds = TimeUnit.MILLISECONDS.toSeconds(timeInMillis) % 60;

        return String.format("%02d:%02d:%02d", hours, minutes, seconds);
    }

    /** Formats a duration in milliseconds like "1h 2m 3s", "3m 3s" or "45s". */
    public static String human(long timeInMillis) {
        final long hours = TimeUnit.MILLISECONDS.toHours(timeInMillis);
        final long minutes = TimeUnit.MILLISECONDS.toMinutes(timeInMillis) % 60;
        final long seconds = TimeUnit.MILLISECONDS.toSeconds(timeInMillis) % 60;

        if (hours > 0) {
            return String.format("%dh %dm %ds", hours, minutes, seconds);
        }

        return minutes > 0 ? String.format("%dm %ds", minutes, seconds) : seconds + "s";
    }

    /**
     * Reads a time like "90" (seconds), "1:30" or "1:02:03" and returns it in milliseconds,
     * or -1 if it isn't a valid time. Minutes and seconds after the first part must be under 60.
     */
    public static long parse(String text) {
        if (text == null || !text.matches("\\d{1,6}(:\\d{1,2}){0,2}")) {
            return -1;
        }

        final String[] parts = text.split(":");
        long seconds = 0;

        for (int i = 0; i < parts.length; i++) {
            final long value = Long.parseLong(parts[i]);

            if (i > 0 && value >= 60) {
                return -1;
            }

            seconds = seconds * 60 + value;
        }

        return TimeUnit.SECONDS.toMillis(seconds);
    }
}

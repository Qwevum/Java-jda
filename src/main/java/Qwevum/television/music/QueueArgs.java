package Qwevum.television.music;

import Qwevum.television.Config;
import Qwevum.television.music.lavaplayer.GuildMusicManager;

import java.util.List;

/** Reads queue positions for !remove and !move. */
final class QueueArgs {
    private QueueArgs() {}

    /** The 1-based position in args at the index, or -1 if it's missing or not a number. */
    static int position(List<String> args, int index) {
        if (index >= args.size()) {
            return -1;
        }

        final String arg = args.get(index).startsWith("#") ? args.get(index).substring(1) : args.get(index);
        return arg.matches("\\d{1,5}") ? Integer.parseInt(arg) : -1;
    }

    static String noSuchPosition(GuildMusicManager musicManager, int position) {
        final int size = musicManager.scheduler.queue.size();

        if (size == 0) {
            return "The queue is empty.";
        }

        return "There is no song `#" + position + "` in the queue. It has `" + size + "` "
                + (size == 1 ? "song" : "songs") + ", see `" + Config.prefix() + "queue`.";
    }
}

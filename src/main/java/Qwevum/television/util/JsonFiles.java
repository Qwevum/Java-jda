package Qwevum.television.util;

import net.dv8tion.jda.api.utils.data.DataObject;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;

/** Reading and writing the bot's small JSON files in {@code data/}. */
public final class JsonFiles {
    private static final Logger LOGGER = LoggerFactory.getLogger(JsonFiles.class);

    private JsonFiles() {}

    /**
     * Reads a JSON object. A missing file gives an empty object. A file that can't be read is copied to
     * "*.broken" so it isn't lost, and an empty object is returned.
     */
    public static DataObject read(Path file) {
        if (!Files.exists(file)) {
            return DataObject.empty();
        }

        try {
            return DataObject.fromJson(Files.readString(file));
        } catch (Exception e) {
            final Path backup = file.resolveSibling(file.getFileName() + ".broken");
            LOGGER.error("Couldn't read {}, starting without it. The old file was copied to {}", file, backup, e);

            try {
                Files.copy(file, backup, StandardCopyOption.REPLACE_EXISTING);
            } catch (IOException copyError) {
                LOGGER.error("Couldn't copy {} to {}", file, backup, copyError);
            }

            return DataObject.empty();
        }
    }

    /** Writes text to a temporary file first and then moves it into place, so a crash never leaves half a file. */
    public static void write(Path file, String text) throws IOException {
        final Path parent = file.toAbsolutePath().getParent();

        if (parent != null) {
            Files.createDirectories(parent);
        }

        final Path temp = file.resolveSibling(file.getFileName() + ".tmp");
        Files.writeString(temp, text);

        try {
            Files.move(temp, file, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
        } catch (AtomicMoveNotSupportedException e) {
            Files.move(temp, file, StandardCopyOption.REPLACE_EXISTING);
        }
    }
}

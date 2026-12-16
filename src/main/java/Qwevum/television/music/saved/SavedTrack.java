package Qwevum.television.music.saved;

import net.dv8tion.jda.api.utils.data.DataObject;

/**
 * A song kept in a file, for saved playlists and for picking up after a restart.
 *
 * @param encoded   LavaPlayer's own saved form of the track, which plays again without looking it up; null if the
 *                  track's source can't save it
 * @param uri       the song's link, used to look it up again if {@code encoded} is missing or no longer loads
 * @param title     shown in lists
 * @param author    shown in lists
 * @param length    in milliseconds, shown in lists
 * @param requester who asked for it, or null when AutoPlay picked it
 */
public record SavedTrack(String encoded, String uri, String title, String author, long length, Long requester) {
    public DataObject toJson() {
        final DataObject json = DataObject.empty()
                .put("title", this.title)
                .put("author", this.author)
                .put("length", this.length);

        if (this.encoded != null) {
            json.put("encoded", this.encoded);
        }
        if (this.uri != null) {
            json.put("uri", this.uri);
        }
        if (this.requester != null) {
            json.put("requester", Long.toString(this.requester));
        }

        return json;
    }

    public static SavedTrack fromJson(DataObject json) {
        final String requester = json.getString("requester", null);

        return new SavedTrack(
                json.getString("encoded", null),
                json.getString("uri", null),
                json.getString("title", "Unknown"),
                json.getString("author", "Unknown"),
                json.getLong("length", 0),
                requester == null ? null : Long.parseLong(requester));
    }

    /** The same song, credited to someone else (who loaded a playlist gets credit for its songs). */
    public SavedTrack requestedBy(Long requester) {
        return new SavedTrack(this.encoded, this.uri, this.title, this.author, this.length, requester);
    }
}

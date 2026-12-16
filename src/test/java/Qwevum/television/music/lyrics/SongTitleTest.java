package Qwevum.television.music.lyrics;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class SongTitleTest {

    @Test
    void takesTheArtistFromTheTitle() {
        assertEquals(new SongTitle("Rick Astley", "Never Gonna Give You Up"),
                SongTitle.of("Rick Astley - Never Gonna Give You Up (Official Music Video)", "Rick Astley"));
    }

    @Test
    void cleansTheUploader() {
        assertEquals(new SongTitle("The Weeknd", "Blinding Lights"), SongTitle.of("Blinding Lights", "The Weeknd - Topic"));
        assertEquals(new SongTitle("Adele", "Hello"), SongTitle.of("Hello", "AdeleVEVO"));
    }

    @Test
    void dropsFeaturedArtistsAndExtras() {
        assertEquals(new SongTitle("Calvin Harris", "This Is What You Came For"),
                SongTitle.of("Calvin Harris - This Is What You Came For ft. Rihanna [Lyrics]", "Calvin Harris"));
    }

    @Test
    void keepsBracketsThatArePartOfTheName() {
        assertEquals("Hey Jude (Take 1)", SongTitle.of("Hey Jude (Take 1)", "The Beatles").track());
    }

    @Test
    void searchTextIsLowerCase() {
        assertEquals("rick astley never gonna give you up", new SongTitle("Rick Astley", "Never Gonna Give You Up").searchText());
    }
}

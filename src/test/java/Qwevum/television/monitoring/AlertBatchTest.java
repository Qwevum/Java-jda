package Qwevum.television.monitoring;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class AlertBatchTest {

    @Test
    void emptyBatchHasNothingToSend() {
        AlertBatch batch = new AlertBatch();

        assertTrue(batch.isEmpty());
        assertNull(batch.take());
    }

    @Test
    void singleErrorIsSentInFull() {
        AlertBatch batch = new AlertBatch();
        batch.add("PlayerManager", "Couldn't set up YouTube", "java.lang.IllegalStateException: boom");

        String text = batch.take();

        assertTrue(text.contains("`PlayerManager`"));
        assertTrue(text.contains("Couldn't set up YouTube\njava.lang.IllegalStateException: boom"));
        assertFalse(text.contains("more error"));
        assertTrue(batch.isEmpty(), "taking a batch starts a new one");
    }

    @Test
    void floodOfErrorsBecomesOneSummary() {
        AlertBatch batch = new AlertBatch();

        for (int i = 0; i < 176; i++) {
            batch.add("LibDave", "session.cpp:314 Attempted to verify credential for unrecognized user ID", null);
            batch.add("LibDave", "session.cpp:665 MLS welcome lists unrecognized user ID", null);
            batch.add("LibDave", "session.cpp:552 Group received in MLS welcome is not valid", null);
        }
        batch.add("Listener", "something else", null);

        String text = batch.take();

        assertTrue(text.contains("…and 528 more errors."));
        assertTrue(text.contains("• 176× LibDave: session.cpp:314"));
        assertFalse(text.contains("Listener: something else"), "only the 3 most common are listed");
        assertTrue(text.length() <= AlertBatch.MAX_LENGTH);
    }

    @Test
    void longErrorsStayUnderDiscordsLimit() {
        AlertBatch batch = new AlertBatch();
        batch.add("Television", "x".repeat(5000), "y".repeat(5000));

        assertTrue(batch.take().length() <= AlertBatch.MAX_LENGTH);
    }

    @Test
    void errorTextCantBreakOutOfTheCodeBlock() {
        AlertBatch batch = new AlertBatch();
        batch.add("Test", "```@everyone```", null);

        String text = batch.take();

        assertEquals(2, text.split("```", -1).length - 1, "only the alert's own code block markers remain");
    }
}

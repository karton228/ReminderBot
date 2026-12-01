package org.example.command;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class AboutCommandTest {

    private final AboutCommand command = new AboutCommand();

    @Test
    void name() {
        assertEquals("about", command.name());
    }

    @Test
    void description() {
        String d = command.description();
        assertNotNull(d);
        assertFalse(d.isBlank());
    }

    @Test
    void detailedHelp() {
        String d = command.detailedHelp();
        assertNotNull(d);
        assertFalse(d.isBlank());
    }

    @Test
    void executeNotEmpty() {
        String result = command.execute("", 1L);
        assertNotNull(result);
        assertFalse(result.isBlank());
    }

    @Test
    void botName() {
        String result = command.execute("", 1L);
        assertTrue(result.contains("ReminderBot"), result);
    }

    @Test
    void describesPurpose() {
        String result = command.execute("", 1L).toLowerCase();
        assertTrue(result.contains("напомин"), result);
    }

    @Test
    void pointsToHelp() {
        String result = command.execute("", 1L);
        assertTrue(result.contains("/help"), result);
    }

    @Test
    void ignoresArgument() {
        String a = command.execute("", 1L);
        String b = command.execute("любой аргумент", 1L);
        assertEquals(a, b);
    }

    @Test
    void ignoresChatId() {
        String a = command.execute("", 1L);
        String b = command.execute("", 999L);
        assertEquals(a, b);
    }
}
package org.example.command;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class StartCommandTest {

    private final StartCommand command = new StartCommand();

    @Test
    void name() {
        assertEquals("start", command.name());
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
    void greeting() {
        String result = command.execute("", 1L);
        assertTrue(result.contains("Привет"), result);
    }

    @Test
    void botName() {
        String result = command.execute("", 1L);
        assertTrue(result.contains("ReminderBot"), result);
    }

    @Test
    void pointsToHelp() {
        String result = command.execute("", 1L);
        assertTrue(result.contains("/help"), result);
    }

    @Test
    void ignoresArgument() {
        String withoutArg = command.execute("", 1L);
        String withArg    = command.execute("какой-то аргумент", 1L);
        assertEquals(withoutArg, withArg);
    }

    @Test
    void ignoresChatId() {
        String chat1 = command.execute("", 1L);
        String chat2 = command.execute("", 999L);
        assertEquals(chat1, chat2);
    }
}
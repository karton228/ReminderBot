package org.example.command;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class AuthorCommandTest {

    private final AuthorCommand command = new AuthorCommand();

    @Test
    void name() {
        assertEquals("author", command.name());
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
    void bothAuthors() {
        String result = command.execute("", 1L);
        assertTrue(result.contains("Морозова Софья"), result);
        assertTrue(result.contains("Игнатова Кира"), result);
    }

    @Test
    void contacts() {
        String result = command.execute("", 1L);
        assertTrue(result.contains("@sofkko"), result);
        assertTrue(result.contains("@hu1na228"), result);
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
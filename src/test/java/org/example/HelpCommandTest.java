package org.example.command;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class HelpCommandTest {

    private CommandRegistry registry;
    private HelpCommand help;

    @BeforeEach
    void setUp() {
        registry = new CommandRegistry();
        registry.register(new StartCommand());
        registry.register(new AuthorCommand());
        registry.register(new AboutCommand());
        help = new HelpCommand(registry);
        registry.register(help);
    }

    @Test
    void name() {
        assertEquals("help", help.name());
    }

    @Test
    void description() {
        String d = help.description();
        assertNotNull(d);
        assertFalse(d.isBlank());
    }

    @Test
    void detailedHelp() {
        String d = help.detailedHelp();
        assertNotNull(d);
        assertFalse(d.isBlank());
    }

    @Test
    void noArgs() {
        String result = help.execute("", 1L);
        assertTrue(result.contains("/start"), result);
        assertTrue(result.contains("/author"), result);
        assertTrue(result.contains("/about"), result);
        assertTrue(result.contains("/help"), result);
    }

    @Test
    void knownArg() {
        String result = help.execute("author", 1L);
        assertTrue(result.toLowerCase().contains("author"), result);
    }

    @Test
    void unknownArg() {
        String result = help.execute("unknown", 1L);
        assertTrue(result.contains("не найдена"), result);
    }

    @Test
    void newCommandInList() {
        registry.register(new Command() {
            @Override public String name() { return "ping"; }
            @Override public String description() { return "Проверка связи"; }
            @Override public String detailedHelp() { return "Просто /ping"; }
            @Override public String execute(String argument, long chatId) { return "pong"; }
        });

        String result = help.execute("", 1L);
        assertTrue(result.contains("/ping"), result);
    }
}
package org.example.command;

import org.example.model.Reminder;
import org.example.repository.InMemoryReminderRepository;
import org.example.repository.ReminderRepository;
import org.example.service.ReminderService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class AddCommandTest {

    private AddCommand command;
    private ReminderRepository repository;

    @BeforeEach
    void setUp() {
        repository = new InMemoryReminderRepository();
        ReminderService service = new ReminderService(repository, (chatId, text) -> {});
        command = new AddCommand(service);
    }

    @Test
    void name() {
        assertEquals("add", command.name());
    }

    @Test
    void description() {
        assertNotNull(command.description());
    }

    @Test
    void help() {
        String help = command.detailedHelp();
        assertTrue(help.contains("/add"));
        assertTrue(help.contains("ДД.ММ.ГГГГ"));
    }

    @Test
    void emptyArg() {
        String reply = command.execute("", 1L);
        assertTrue(reply.contains("Формат"));
    }

    @Test
    void shortArgs() {
        String reply = command.execute("25.12.2030", 1L);
        assertTrue(reply.contains("Неверный формат"));
    }

    @Test
    void badDate() {
        String reply = command.execute("вчера 18:30 Купить хлеб", 1L);
        assertTrue(reply.contains("Неверный формат"));
    }

    @Test
    void pastDate() {
        String reply = command.execute("01.01.2020 10:00 Купить хлеб", 1L);
        assertTrue(reply.contains("в прошлом"));
    }

    @Test
    void success() {
        String reply = command.execute("25.12.2030 18:30 Купить хлеб", 1L);

        assertTrue(reply.contains("Добавлено"));
        assertTrue(reply.contains("Купить хлеб"));

        List<Reminder> reminders = repository.findByChatId(1L);
        assertEquals(1, reminders.size());
        assertEquals("Купить хлеб", reminders.get(0).getText());
        assertEquals(1L, reminders.get(0).getChatId());
    }

    @Test
    void spaces() {
        command.execute("25.12.2030 18:30 Купить хлеб и молоко", 1L);

        List<Reminder> reminders = repository.findByChatId(1L);
        assertEquals("Купить хлеб и молоко", reminders.get(0).getText());
    }

    @Test
    void users() {
        command.execute("25.12.2030 18:30 Купить хлеб", 1L);
        command.execute("26.12.2030 10:00 Позвонить маме", 2L);

        assertEquals(1, repository.findByChatId(1L).size());
        assertEquals(1, repository.findByChatId(2L).size());
    }
}
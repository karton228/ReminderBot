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

        // Notifier теперь имеет два метода — используем анонимный класс
        ReminderService.Notifier notifier = new ReminderService.Notifier() {
            @Override public void notify(long chatId, String text) {}
            @Override public void notifyReminder(Reminder reminder) {}
        };

        ReminderService service = new ReminderService(repository, notifier);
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

    // ---------- новые тесты на повторы ----------

    /** /add ... daily создаёт повторяющееся напоминание. */
    @Test
    void dailyRepeat() {
        String reply = command.execute("25.12.2030 18:30 Купить хлеб daily", 1L);
        assertTrue(reply.contains("повтор"));

        List<Reminder> reminders = repository.findByChatId(1L);
        assertEquals(1, reminders.size());
        assertEquals(org.example.model.RepeatRule.DAILY, reminders.get(0).getRepeatRule());
        assertNotNull(reminders.get(0).getSeriesId());
    }

    /** /add ... weekly создаёт еженедельное напоминание. */
    @Test
    void weeklyRepeat() {
        String reply = command.execute("25.12.2030 18:30 Купить хлеб weekly", 1L);
        assertTrue(reply.contains("повтор"));

        List<Reminder> reminders = repository.findByChatId(1L);
        assertEquals(1, reminders.size());
        assertEquals(org.example.model.RepeatRule.WEEKLY, reminders.get(0).getRepeatRule());
    }

    /** Без флага — одиночное напоминание. */
    @Test
    void noRepeat() {
        command.execute("25.12.2030 18:30 Купить хлеб", 1L);

        List<Reminder> reminders = repository.findByChatId(1L);
        assertEquals(org.example.model.RepeatRule.NONE, reminders.get(0).getRepeatRule());
        assertNull(reminders.get(0).getSeriesId());
    }
}
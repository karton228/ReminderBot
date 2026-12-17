package org.example.command;

import org.example.model.Reminder;
import org.example.model.RepeatRule;
import org.example.repository.InMemoryReminderRepository;
import org.example.service.ReminderService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Тест фиксирует баг в /list all:
 * сработавшие (notified = 1) напоминания остаются в списке.
 *
 * Сейчас тест КРАСНЫЙ. После исправления ListCommand должен стать ЗЕЛЁНЫМ.
 */
class ListCommandBugsTest {

    private ListCommand command;
    private ReminderService service;
    private InMemoryReminderRepository repository;

    @BeforeEach
    void setUp() {
        repository = new InMemoryReminderRepository();

        ReminderService.Notifier notifier = new ReminderService.Notifier() {
            @Override public void notify(long chatId, String text) {}
            @Override public void notifyReminder(Reminder reminder) {}
        };

        service = new ReminderService(repository, notifier);
        command = new ListCommand(service);
    }

    /** Сработавшее напоминание (notified = 1) не должно показываться в /list all. */
    @Test
    void listAllHidesNotified() {
        Reminder first = service.add(1L, LocalDateTime.now().minusMinutes(1), "Сработавшее");
        service.add(1L, LocalDateTime.now().plusDays(1), "Будущее");

        // Имитируем, что первое уже отправлено
        repository.markNotified(first.getId());

        String result = command.execute("all", 1L);

        assertFalse(result.contains("Сработавшее"),
                "сработавшее напоминание не должно быть в /list all, получили:\n" + result);
        assertTrue(result.contains("Будущее"),
                "будущее напоминание должно быть в /list all, получили:\n" + result);
    }

}

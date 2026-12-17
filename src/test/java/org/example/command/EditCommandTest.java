package org.example.command;

import org.example.model.Reminder;
import org.example.repository.InMemoryReminderRepository;
import org.example.service.ReminderService;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;

import static org.junit.jupiter.api.Assertions.*;

class EditCommandTest {

    private InMemoryReminderRepository repository;
    private ReminderService service;
    private EditCommand command;

    private final long chatId = 12345L;

    @BeforeEach
    void setUp() {
        repository = new InMemoryReminderRepository();

        ReminderService.Notifier notifier = new ReminderService.Notifier() {
            @Override public void notify(long chatId, String text) {}
            @Override public void notifyReminder(Reminder reminder) {}
        };

        service = new ReminderService(repository, notifier);
        command = new EditCommand(service);
    }

    @AfterEach
    void tearDown() {
        // ReminderService не имеет shutdown()
    }

    @Test
    void shouldReturnCorrectCommandName() {
        assertEquals("edit", command.name());
    }

    @Test
    void shouldReturnDescription() {
        assertNotNull(command.description());
        assertFalse(command.description().isBlank());
    }

    @Test
    void shouldReturnHelp() {
        assertTrue(command.detailedHelp().contains("ID"));
    }

    @Test
    void shouldShowHelpWhenArgumentIsEmpty() {
        String result = command.execute("", chatId);
        assertTrue(result.contains("Формат"));
    }

    @Test
    void shouldEditReminderSuccessfully() {
        Reminder reminder = service.add(
                chatId,
                LocalDateTime.now().plusDays(3),
                "Старый текст"
        );

        String result = command.execute(
                reminder.getId() + " 25.12.2026 18:30 Купить подарок",
                chatId
        );

        assertTrue(result.contains("успешно изменено"));

        Reminder updated = service.listByChatId(chatId).get(0);

        assertEquals("Купить подарок", updated.getText());
        assertEquals(
                LocalDateTime.of(2026, 12, 25, 18, 30),
                updated.getDateTime()
        );
    }

    @Test
    void shouldRejectInvalidId() {
        String result = command.execute(
                "abc 25.12.2026 18:30 Новый текст",
                chatId
        );

        assertTrue(result.contains("ID должен быть числом"));
    }

    @Test
    void shouldRejectInvalidDate() {
        Reminder reminder = service.add(
                chatId,
                LocalDateTime.now().plusDays(3),
                "Напоминание"
        );

        String result = command.execute(
                reminder.getId() + " 35.15.2026 18:30 Новый текст",
                chatId
        );

        assertTrue(result.contains("Неверный формат даты"));
    }

    @Test
    void shouldRejectPastDate() {
        Reminder reminder = service.add(
                chatId,
                LocalDateTime.now().plusDays(3),
                "Напоминание"
        );

        String result = command.execute(
                reminder.getId() + " 01.01.2000 12:00 Новый текст",
                chatId
        );

        assertTrue(result.contains("прошлом"));
    }

    @Test
    void shouldRejectUnknownReminder() {
        String result = command.execute(
                "9999 25.12.2026 18:30 Новый текст",
                chatId
        );

        assertTrue(result.contains("не найдено"));
    }

    @Test
    void shouldNotEditAnotherUsersReminder() {
        Reminder reminder = service.add(
                111L,
                LocalDateTime.now().plusDays(3),
                "Чужое напоминание"
        );

        String result = command.execute(
                reminder.getId() + " 25.12.2026 18:30 Новый текст",
                chatId
        );

        assertTrue(result.contains("не найдено"));

        assertEquals(
                "Чужое напоминание",
                service.listByChatId(111L).get(0).getText()
        );
    }

    @Test
    void shouldPreserveSpacesInReminderText() {
        Reminder reminder = service.add(
                chatId,
                LocalDateTime.now().plusDays(3),
                "Старый текст"
        );

        command.execute(
                reminder.getId() + " 25.12.2026 18:30 Купить новый подарок маме",
                chatId
        );

        Reminder updated = service.listByChatId(chatId).get(0);

        assertEquals("Купить новый подарок маме", updated.getText());
    }
}
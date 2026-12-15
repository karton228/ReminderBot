package org.example.command;

import org.example.model.Reminder;
import org.example.repository.InMemoryReminderRepository;
import org.example.service.ReminderService;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;

import static org.junit.jupiter.api.Assertions.*;

class DeleteCommandTest {

    private DeleteCommand command;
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
        command = new DeleteCommand(service);
    }

    @AfterEach
    void tearDown() {
        // ReminderService не имеет shutdown()
    }

    @Test
    void name() {
        assertEquals("delete", command.name());
    }

    @Test
    void description() {
        assertNotNull(command.description());
    }

    @Test
    void help() {
        assertTrue(command.detailedHelp().contains("ID"));
    }

    @Test
    void emptyArgumentShowsHelp() {
        String result = command.execute("", 1L);
        assertTrue(result.contains("Формат"));
    }

    @Test
    void nonNumericIdShowsError() {
        String result = command.execute("abc", 1L);
        assertEquals("ID должен быть числом.", result);
    }

    @Test
    void successfulDelete() {
        Reminder reminder = repository.save(
                new Reminder(
                        1L,
                        LocalDateTime.now().plusDays(1),
                        "Тестовое напоминание"
                )
        );

        String result = command.execute(reminder.getId().toString(), 1L);

        assertTrue(result.contains("успешно удалено"));
        assertTrue(repository.findById(reminder.getId()).isEmpty());
    }

    @Test
    void unknownIdShowsError() {
        String result = command.execute("999", 1L);
        assertTrue(result.contains("не найдено"));
    }

    @Test
    void cannotDeleteAnotherUsersReminder() {
        Reminder reminder = repository.save(
                new Reminder(
                        2L,
                        LocalDateTime.now().plusDays(1),
                        "Чужое напоминание"
                )
        );

        String result = command.execute(reminder.getId().toString(), 1L);

        assertTrue(result.contains("не найдено"));
        assertTrue(repository.findById(reminder.getId()).isPresent());
    }

    @Test
    void deletedReminderIsNotInUserList() {
        Reminder reminder = repository.save(
                new Reminder(
                        1L,
                        LocalDateTime.now().plusDays(1),
                        "Напоминание для удаления"
                )
        );

        command.execute(reminder.getId().toString(), 1L);

        assertTrue(repository.findByChatId(1L).isEmpty());
    }

    @Test
    void spacesAroundIdAreAllowed() {
        Reminder reminder = repository.save(
                new Reminder(
                        1L,
                        LocalDateTime.now().plusDays(1),
                        "Напоминание"
                )
        );

        String result = command.execute("  " + reminder.getId() + "  ", 1L);

        assertTrue(result.contains("успешно удалено"));
    }
}
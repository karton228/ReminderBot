package org.example;

import org.example.command.AddCommand;
import org.example.command.ListCommand;
import org.example.model.Reminder;
import org.example.model.ReminderCategory;
import org.example.model.ReminderPriority;
import org.example.repository.InMemoryReminderRepository;
import org.example.repository.SqliteReminderRepository;
import org.example.service.ReminderService;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Path;
import java.time.LocalDateTime;

import static org.junit.jupiter.api.Assertions.*;

class ReminderCategoryPriorityTest {

    private ReminderService createService() {
        return new ReminderService(
                new InMemoryReminderRepository(),
                new ReminderService.Notifier() {
                    @Override
                    public void notify(long chatId, String text) {
                    }

                    @Override
                    public void notifyReminder(Reminder reminder) {
                    }
                }
        );
    }

    @Test
    void shouldSaveCategoryAndPriority() {
        ReminderService service = createService();

        Reminder reminder = service.add(
                123L,
                LocalDateTime.of(2030, 12, 25, 10, 0),
                "Подготовить отчёт",
                ReminderCategory.WORK,
                ReminderPriority.HIGH
        );

        assertEquals(ReminderCategory.WORK, reminder.getCategory());
        assertEquals(ReminderPriority.HIGH, reminder.getPriority());
    }

    @Test
    void shouldUseDefaultValues() {
        ReminderService service = createService();

        Reminder reminder = service.add(
                123L,
                LocalDateTime.of(2030, 12, 25, 10, 0),
                "Купить продукты"
        );

        assertEquals(ReminderCategory.OTHER, reminder.getCategory());
        assertEquals(ReminderPriority.NORMAL, reminder.getPriority());
    }

    @Test
    void shouldParseCategoryAndPriority() {
        ReminderService service = createService();
        AddCommand command = new AddCommand(service);

        String answer = command.execute(
                "25.12.2030 10:00 Отчёт категория:работа приоритет:высокий",
                123L
        );

        assertTrue(answer.contains("Работа"));
        assertTrue(answer.contains("Высокий"));

        Reminder saved = service.listByChatId(123L).get(0);

        assertEquals(ReminderCategory.WORK, saved.getCategory());
        assertEquals(ReminderPriority.HIGH, saved.getPriority());
    }

    @Test
    void shouldFilterByCategory() {
        ReminderService service = createService();

        service.add(
                123L,
                LocalDateTime.of(2030, 12, 25, 10, 0),
                "Рабочая задача",
                ReminderCategory.WORK,
                ReminderPriority.NORMAL
        );

        service.add(
                123L,
                LocalDateTime.of(2030, 12, 26, 10, 0),
                "Учебная задача",
                ReminderCategory.STUDY,
                ReminderPriority.HIGH
        );

        ListCommand command = new ListCommand(service);

        String result = command.execute("all категория:работа", 123L);

        assertTrue(result.contains("Рабочая задача"));
        assertFalse(result.contains("Учебная задача"));
    }

    @Test
    void shouldFilterByPriority() {
        ReminderService service = createService();

        service.add(
                123L,
                LocalDateTime.of(2030, 12, 25, 10, 0),
                "Обычная задача",
                ReminderCategory.WORK,
                ReminderPriority.NORMAL
        );

        service.add(
                123L,
                LocalDateTime.of(2030, 12, 26, 10, 0),
                "Важная задача",
                ReminderCategory.PERSONAL,
                ReminderPriority.HIGH
        );

        ListCommand command = new ListCommand(service);

        String result = command.execute("all приоритет:высокий", 123L);

        assertTrue(result.contains("Важная задача"));
        assertFalse(result.contains("Обычная задача"));
    }

    @Test
    void shouldSaveAndLoadCategoryAndPriorityFromSQLite(
            @TempDir Path tempDir) {

        String dbPath = tempDir.resolve("test.db").toString();

        SqliteReminderRepository repository =
                new SqliteReminderRepository(dbPath);

        Reminder reminder = new Reminder(
                123L,
                LocalDateTime.of(2030, 12, 25, 10, 0),
                "Рабочий отчёт",
                org.example.model.RepeatRule.NONE,
                null,
                ReminderCategory.WORK,
                ReminderPriority.HIGH
        );

        Reminder saved = repository.save(reminder);

        Reminder loaded = repository.findById(saved.getId())
                .orElseThrow();

        assertEquals(ReminderCategory.WORK, loaded.getCategory());
        assertEquals(ReminderPriority.HIGH, loaded.getPriority());
    }
}



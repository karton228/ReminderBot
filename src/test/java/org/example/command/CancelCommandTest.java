package org.example.command;

import org.example.model.Reminder;
import org.example.model.RepeatRule;
import org.example.repository.InMemoryReminderRepository;
import org.example.service.ReminderService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;

import static org.junit.jupiter.api.Assertions.*;

class CancelCommandTest {

    private CancelCommand command;
    private ReminderService service;
    private InMemoryReminderRepository repository;

    private final long chatId = 1L;

    @BeforeEach
    void setUp() {
        repository = new InMemoryReminderRepository();

        ReminderService.Notifier notifier = new ReminderService.Notifier() {
            @Override public void notify(long chatId, String text) {}
            @Override public void notifyReminder(Reminder reminder) {}
        };

        service = new ReminderService(repository, notifier);
        command = new CancelCommand(service);
    }

    /** Имя команды — cancel. */
    @Test
    void name() {
        assertEquals("cancel", command.name());
    }

    /** Описание не пустое. */
    @Test
    void description() {
        assertNotNull(command.description());
        assertFalse(command.description().isBlank());
    }

    /** Справка содержит формат с ID. */
    @Test
    void help() {
        assertTrue(command.detailedHelp().contains("ID"));
    }

    /** Пустой аргумент — показываем справку. */
    @Test
    void emptyArgShowsHelp() {
        String result = command.execute("", chatId);
        assertTrue(result.contains("Формат"));
    }

    /** Нечисловой ID — ошибка. */
    @Test
    void nonNumericId() {
        String result = command.execute("abc", chatId);
        assertEquals("ID должен быть числом.", result);
    }

    /** Несуществующий ID — «не найдено». */
    @Test
    void unknownId() {
        String result = command.execute("999", chatId);
        assertTrue(result.contains("не найдено"));
    }

    /** Отмена серии: удаляются все срабатывания серии. */
    @Test
    void cancelSeries() {
        LocalDateTime first = LocalDateTime.now().minusMinutes(1).withNano(0);
        Reminder r = service.addRepeating(chatId, first, "daily", RepeatRule.DAILY);

        // После processDue появится следующее срабатывание
        service.processDue();
        assertEquals(2, repository.findByChatId(chatId).size());

        String result = command.execute(String.valueOf(r.getId()), chatId);

        assertTrue(result.contains("Серия"));
        assertTrue(repository.findByChatId(chatId).isEmpty());
    }

    /** Отмена одиночного напоминания — просто удаляет его. */
    @Test
    void cancelSingle() {
        Reminder r = service.add(chatId, LocalDateTime.now().plusHours(1), "single");

        String result = command.execute(String.valueOf(r.getId()), chatId);

        assertTrue(result.contains("удалено"));
        assertTrue(repository.findById(r.getId()).isEmpty());
    }

    /** Чужое напоминание отменить нельзя. */
    @Test
    void foreignChat() {
        Reminder r = service.addRepeating(999L,
                LocalDateTime.now().plusHours(1), "foreign", RepeatRule.DAILY);

        String result = command.execute(String.valueOf(r.getId()), chatId);

        assertTrue(result.contains("не найдено"));
        assertFalse(repository.findByChatId(999L).isEmpty());
    }

    /** Пробелы вокруг ID допускаются. */
    @Test
    void spacesAroundId() {
        Reminder r = service.add(chatId, LocalDateTime.now().plusHours(1), "single");

        String result = command.execute("  " + r.getId() + "  ", chatId);

        assertTrue(result.contains("удалено"));
    }

    /** Отмена серии не затрагивает напоминания других пользователей. */
    @Test
    void cancelSeriesDoesNotTouchOthers() {
        LocalDateTime first = LocalDateTime.now().minusMinutes(1).withNano(0);
        Reminder mine = service.addRepeating(chatId, first, "mine", RepeatRule.DAILY);
        Reminder other = service.addRepeating(999L, first, "other", RepeatRule.DAILY);

        command.execute(String.valueOf(mine.getId()), chatId);

        assertTrue(repository.findByChatId(chatId).isEmpty());
        assertFalse(repository.findByChatId(999L).isEmpty());
    }
}

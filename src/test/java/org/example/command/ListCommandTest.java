package org.example.command;

import org.example.model.Reminder;
import org.example.repository.ReminderRepository;
import org.example.service.ReminderService;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

class ListCommandTest {

    private ListCommand command;
    private ReminderService service;
    private TestRepository repository;

    @BeforeEach
    void setUp() {
        repository = new TestRepository();

        ReminderService.Notifier notifier = new ReminderService.Notifier() {
            @Override public void notify(long chatId, String text) {}
            @Override public void notifyReminder(Reminder reminder) {}
        };

        service = new ReminderService(repository, notifier);
        command = new ListCommand(service);
    }

    @AfterEach
    void tearDown() {
        // ReminderService не имеет shutdown()
    }

    @Test
    void name() {
        assertEquals("list", command.name());
    }

    @Test
    void description() {
        assertNotNull(command.description());
    }

    @Test
    void help() {
        String help = command.detailedHelp();

        assertTrue(help.contains("today"));
        assertTrue(help.contains("week"));
        assertTrue(help.contains("all"));
    }

    @Test
    void emptyArgumentShowsMenu() {
        String result = command.execute("", 1L);

        assertTrue(result.contains("/list today"));
        assertTrue(result.contains("/list week"));
        assertTrue(result.contains("/list all"));
    }

    @Test
    void todayShowsOnlyTodayReminders() {
        LocalDate today = LocalDate.now();

        service.add(1L, today.atTime(18, 0), "Сегодняшнее напоминание");
        service.add(1L, today.plusDays(1).atTime(18, 0), "Завтрашнее напоминание");

        String result = command.execute("today", 1L);

        assertTrue(result.contains("Сегодняшнее напоминание"));
        assertFalse(result.contains("Завтрашнее напоминание"));
    }

    @Test
    void weekShowsRemindersForSevenDays() {
        LocalDateTime now = LocalDateTime.now();

        service.add(1L, now.plusDays(3), "Напоминание на этой неделе");
        service.add(1L, now.plusDays(8), "Напоминание через восемь дней");

        String result = command.execute("week", 1L);

        assertTrue(result.contains("Напоминание на этой неделе"));
        assertFalse(result.contains("Напоминание через восемь дней"));
    }

    @Test
    void allShowsAllReminders() {
        LocalDateTime now = LocalDateTime.now();

        service.add(1L, now.plusDays(1), "Первое напоминание");
        service.add(1L, now.plusDays(10), "Второе напоминание");

        String result = command.execute("all", 1L);

        assertTrue(result.contains("Первое напоминание"));
        assertTrue(result.contains("Второе напоминание"));
    }

    @Test
    void russianArgumentsWork() {
        LocalDate today = LocalDate.now();

        service.add(1L, today.atTime(18, 0), "Тест");

        assertTrue(command.execute("сегодня", 1L).contains("Тест"));
        assertTrue(command.execute("неделя", 1L).contains("Тест"));
        assertTrue(command.execute("все", 1L).contains("Тест"));
    }

    @Test
    void unknownArgumentShowsError() {
        String result = command.execute("month", 1L);

        assertTrue(result.contains("Неизвестный период"));
    }

    @Test
    void emptyListShowsMessage() {
        String result = command.execute("all", 1L);

        assertTrue(result.contains("нет"));
    }

    @Test
    void usersSeeOnlyTheirOwnReminders() {
        LocalDateTime now = LocalDateTime.now();

        service.add(1L, now.plusDays(1), "Напоминание пользователя 1");
        service.add(2L, now.plusDays(1), "Напоминание пользователя 2");

        String result = command.execute("all", 1L);

        assertTrue(result.contains("Напоминание пользователя 1"));
        assertFalse(result.contains("Напоминание пользователя 2"));
    }

    @Test
    void remindersAreSortedByDate() {
        LocalDateTime now = LocalDateTime.now();

        service.add(1L, now.plusDays(3), "Позднее");
        service.add(1L, now.plusDays(1), "Раньше");

        String result = command.execute("all", 1L);

        assertTrue(result.indexOf("Раньше") < result.indexOf("Позднее"));
    }

    @Test
    void listAllStartsWithOneAndShowsRealId() {
        Reminder first = service.add(1L, LocalDateTime.now().plusDays(1), "Первое");
        service.add(1L, LocalDateTime.now().plusDays(2), "Второе");

        service.delete(first.getId(), 1L);   // удаляем первое, чтобы id сдвинулся

        String result = command.execute("all", 1L);

        assertTrue(result.contains("1. "), "нумерация с 1, получили:\n" + result);
        assertFalse(result.contains("2. "), "не должно быть 2. в начале, получили:\n" + result);
        // реальный id второго напоминания виден
        Reminder second = service.listByChatId(1L).get(0);
        assertTrue(result.contains("[ID: " + second.getId() + "]"),
                "должен быть виден реальный ID, получили:\n" + result);
    }

    // Тестовая реализация хранилища
    private static class TestRepository implements ReminderRepository {

        private final List<Reminder> reminders = new ArrayList<>();
        private final Set<Long> notifiedIds = new HashSet<>();
        private long nextId = 1;

        @Override
        public synchronized Reminder save(Reminder reminder) {
            reminder.setId(nextId++);
            reminders.add(reminder);
            notifiedIds.remove(reminder.getId());
            return reminder;
        }

        @Override
        public synchronized Optional<Reminder> findById(Long id) {
            return reminders.stream()
                    .filter(r -> Objects.equals(r.getId(), id))
                    .findFirst();
        }

        @Override
        public synchronized List<Reminder> findByChatId(long chatId) {
            return reminders.stream()
                    .filter(r -> r.getChatId() == chatId)
                    .collect(java.util.stream.Collectors.toList());
        }

        @Override
        public synchronized List<Reminder> findDue(LocalDateTime now) {
            return reminders.stream()
                    .filter(r -> !r.getDateTime().isAfter(now))
                    .filter(r -> !notifiedIds.contains(r.getId()))
                    .collect(java.util.stream.Collectors.toList());
        }

        @Override
        public synchronized void markNotified(Long id) {
            notifiedIds.add(id);
        }

        @Override
        public synchronized void deleteById(Long id) {
            reminders.removeIf(r -> Objects.equals(r.getId(), id));
            notifiedIds.remove(id);
        }

        @Override
        public synchronized void deleteByChatId(long chatId) {
            reminders.removeIf(r -> r.getChatId() == chatId);
        }

        @Override
        public synchronized void deleteBySeriesId(Long seriesId) {
            List<Long> toRemove = reminders.stream()
                    .filter(r -> Objects.equals(r.getSeriesId(), seriesId))
                    .map(Reminder::getId)
                    .toList();
            reminders.removeIf(r -> Objects.equals(r.getSeriesId(), seriesId));
            for (Long id : toRemove) notifiedIds.remove(id);
        }

        @Override
        public synchronized boolean update(Reminder reminder) {
            if (reminder.getId() == null) return false;
            for (int i = 0; i < reminders.size(); i++) {
                if (Objects.equals(reminders.get(i).getId(), reminder.getId())) {
                    reminders.set(i, reminder);
                    notifiedIds.remove(reminder.getId());
                    return true;
                }
            }
            return false;
        }

        @Override
        public synchronized List<Reminder> findPendingByChatId(long chatId) {
            return reminders.stream()
                    .filter(r -> r.getChatId() == chatId)
                    .filter(r -> !notifiedIds.contains(r.getId()))
                    .sorted(java.util.Comparator.comparing(Reminder::getDateTime))
                    .collect(java.util.stream.Collectors.toList());
        }
    }
}
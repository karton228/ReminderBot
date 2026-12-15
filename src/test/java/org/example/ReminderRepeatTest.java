package org.example;

import org.example.model.Reminder;
import org.example.model.RepeatRule;
import org.example.repository.SqliteReminderRepository;
import org.example.service.ReminderService;
import org.junit.jupiter.api.*;

import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDateTime;
import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.*;

class ReminderRepeatTest {

    private Path dbFile;
    private SqliteReminderRepository repo;
    private ReminderService service;
    private AtomicInteger sentCount;

    @BeforeEach
    void setUp() throws Exception {
        dbFile = Files.createTempFile("reminders-test-", ".db");
        Files.deleteIfExists(dbFile);
        repo = new SqliteReminderRepository(dbFile.toString());
        sentCount = new AtomicInteger();

        ReminderService.Notifier notifier = new ReminderService.Notifier() {
            @Override public void notify(long chatId, String text) {}
            @Override public void notifyReminder(Reminder reminder) {
                sentCount.incrementAndGet();
            }
        };
        service = new ReminderService(repo, notifier);
    }

    @AfterEach
    void tearDown() throws Exception {
        Files.deleteIfExists(dbFile);
    }

    @Test
    void dailyRepeatCreatesNextOccurrence() {
        LocalDateTime first = LocalDateTime.now().minusMinutes(1).withNano(0);
        service.addRepeating(1L, first, "daily test", RepeatRule.DAILY);

        service.processDue();

        assertEquals(1, sentCount.get());
        List<Reminder> all = repo.findByChatId(1L);
        assertEquals(2, all.size());
        assertTrue(all.stream().anyMatch(x ->
                x.getDateTime().withNano(0).equals(first.plusDays(1).withNano(0))));
    }

    @Test
    void weeklyRepeatCreatesNextOccurrence() {
        LocalDateTime first = LocalDateTime.now().minusMinutes(1).withNano(0);
        service.addRepeating(2L, first, "weekly test", RepeatRule.WEEKLY);

        service.processDue();

        List<Reminder> all = repo.findByChatId(2L);
        assertEquals(2, all.size());
        assertTrue(all.stream().anyMatch(x ->
                x.getDateTime().withNano(0).equals(first.plusWeeks(1).withNano(0))));
    }

    @Test
    void pendingReminderSurvivesRestart() {
        LocalDateTime past = LocalDateTime.now().minusMinutes(5).withNano(0);
        Reminder r = new Reminder(3L, past, "pending");
        repo.save(r);

        ReminderService restarted = new ReminderService(repo, new ReminderService.Notifier() {
            @Override public void notify(long chatId, String text) {}
            @Override public void notifyReminder(Reminder reminder) { sentCount.incrementAndGet(); }
        });

        restarted.processDue();

        assertEquals(1, sentCount.get());
        assertTrue(repo.findById(r.getId()).isPresent());
        assertTrue(repo.findDue(LocalDateTime.now()).isEmpty());
    }

    @Test
    void cancelSeriesRemovesAllOccurrences() {
        LocalDateTime first = LocalDateTime.now().minusMinutes(1).withNano(0);
        Reminder r = service.addRepeating(4L, first, "cancel me", RepeatRule.DAILY);

        assertTrue(service.cancelSeries(4L, r.getSeriesId()));
        assertTrue(repo.findByChatId(4L).isEmpty());
    }

    @Test
    void nonRepeatingReminderDoesNotCreateNext() {
        LocalDateTime first = LocalDateTime.now().minusMinutes(1).withNano(0);
        service.add(5L, first, "once");

        service.processDue();

        List<Reminder> all = repo.findByChatId(5L);
        assertEquals(1, all.size());
        assertEquals(1, sentCount.get());
    }

    @Test
    void processDueContinuesAfterNotifierError() {
        LocalDateTime past = LocalDateTime.now().minusMinutes(5).withNano(0);
        service.add(8L, past, "fail once");

        ReminderService.Notifier failing = new ReminderService.Notifier() {
            @Override public void notify(long chatId, String text) {}
            @Override public void notifyReminder(Reminder reminder) {
                throw new RuntimeException("Telegram недоступен");
            }
        };
        ReminderService failingService = new ReminderService(repo, failing);

        assertDoesNotThrow(failingService::processDue);

        // notified остался 0 — запись снова в findDue
        assertEquals(1, repo.findDue(LocalDateTime.now()).size());
    }
}
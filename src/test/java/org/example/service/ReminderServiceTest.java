package org.example.service;

import org.example.model.Reminder;
import org.example.model.RepeatRule;
import org.example.repository.ReminderRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;
import java.util.*;
import java.util.concurrent.atomic.AtomicLong;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Юнит-тесты ReminderService (in-memory репозиторий, без БД).
 */
class ReminderServiceTest {

    /** In-memory реализация ReminderRepository для тестов. */
    static class MemRepo implements ReminderRepository {
        private final Map<Long, Reminder> store = new LinkedHashMap<>();
        private final AtomicLong seq = new AtomicLong(0);

        @Override public Reminder save(Reminder r) {
            if (r.getId() == null) r.setId(seq.incrementAndGet());
            store.put(r.getId(), r);
            return r;
        }
        @Override public Optional<Reminder> findById(Long id) {
            return Optional.ofNullable(store.get(id));
        }
        @Override public List<Reminder> findByChatId(long chatId) {
            List<Reminder> res = new ArrayList<>();
            for (Reminder r : store.values())
                if (r.getChatId() == chatId) res.add(r);
            res.sort(Comparator.comparing(Reminder::getDateTime));
            return res;
        }
        @Override public List<Reminder> findDue(LocalDateTime now) {
            List<Reminder> res = new ArrayList<>();
            for (Reminder r : store.values())
                if (!r.getDateTime().isAfter(now)) res.add(r);
            return res;
        }
        @Override public void markNotified(Long id) { /* not stored */ }
        @Override public void deleteById(Long id) { store.remove(id); }
        @Override public void deleteByChatId(long chatId) {
            store.values().removeIf(r -> r.getChatId() == chatId);
        }
        @Override public void deleteBySeriesId(Long seriesId) {
            store.values().removeIf(r -> Objects.equals(r.getSeriesId(), seriesId));
        }
        @Override public boolean update(Reminder r) {
            if (!store.containsKey(r.getId())) return false;
            store.put(r.getId(), r);
            return true;
        }
    }

    /** Notifier, записывающий вызовы. */
    static class RecNotifier implements ReminderService.Notifier {
        final List<Reminder> reminders = new ArrayList<>();
        @Override public void notify(long chatId, String text) {}
        @Override public void notifyReminder(Reminder reminder) { reminders.add(reminder); }
    }

    private MemRepo repo;
    private RecNotifier notifier;
    private ReminderService service;

    @BeforeEach
    void setUp() {
        repo = new MemRepo();
        notifier = new RecNotifier();
        service = new ReminderService(repo, notifier);
    }

    /** snooze на 5 минут: время сдвигается примерно на +5 минут. */
    @Test
    void snooze_5_min() {
        Reminder r = service.add(1L, LocalDateTime.now().minusMinutes(1), "5 min");

        LocalDateTime before = LocalDateTime.now();
        assertTrue(service.snooze(r.getId(), 1L, 5));
        LocalDateTime after = LocalDateTime.now();

        LocalDateTime newDt = repo.findById(r.getId()).orElseThrow().getDateTime();

        // Ожидаем в интервале [before+5, after+5]
        assertFalse(newDt.isBefore(before.plusMinutes(5).withNano(0)));
        assertFalse(newDt.isAfter(after.plusMinutes(5).withNano(0).plusSeconds(1)));
    }

    /** snooze на 10 минут: время сдвигается примерно на +10 минут. */
    @Test
    void snooze_10_min() {
        Reminder r = service.add(1L, LocalDateTime.now().minusMinutes(1), "10 min");

        LocalDateTime before = LocalDateTime.now();
        assertTrue(service.snooze(r.getId(), 1L, 10));
        LocalDateTime after = LocalDateTime.now();

        LocalDateTime newDt = repo.findById(r.getId()).orElseThrow().getDateTime();

        assertFalse(newDt.isBefore(before.plusMinutes(10).withNano(0)));
        assertFalse(newDt.isAfter(after.plusMinutes(10).withNano(0).plusSeconds(1)));
    }

    /** После snooze на 5 минут напоминание снова попадает в findDue (когда время придёт). */
    @Test
    void snooze_5_min_returns_to_due() {
        Reminder r = service.add(1L, LocalDateTime.now().minusMinutes(1), "5 min");
        service.snooze(r.getId(), 1L, 5);

        // Сейчас (сразу после snooze) оно ещё не должно быть в findDue
        assertTrue(repo.findDue(LocalDateTime.now()).isEmpty());

        // Через 6 минут — должно попасть
        assertTrue(repo.findDue(LocalDateTime.now().plusMinutes(6)).stream()
                .anyMatch(x -> x.getId().equals(r.getId())));
    }

    /** После snooze на 10 минут напоминание снова попадает в findDue. */
    @Test
    void snooze_10_min_returns_to_due() {
        Reminder r = service.add(1L, LocalDateTime.now().minusMinutes(1), "10 min");
        service.snooze(r.getId(), 1L, 10);

        assertTrue(repo.findDue(LocalDateTime.now()).isEmpty());

        assertTrue(repo.findDue(LocalDateTime.now().plusMinutes(11)).stream()
                .anyMatch(x -> x.getId().equals(r.getId())));
    }

    /** snooze на 5 минут сохраняет правило повтора и seriesId. */
    @Test
    void snooze_keeps_repeat_rule() {
        Reminder r = service.addRepeating(1L, LocalDateTime.now().minusMinutes(1), "daily", RepeatRule.DAILY);

        assertTrue(service.snooze(r.getId(), 1L, 5));

        Reminder updated = repo.findById(r.getId()).orElseThrow();
        assertEquals(RepeatRule.DAILY, updated.getRepeatRule());
        assertEquals(r.getSeriesId(), updated.getSeriesId());
    }

    /** snooze на 10 минут сохраняет текст напоминания. */
    @Test
    void snooze_keeps_text() {
        Reminder r = service.add(1L, LocalDateTime.now().minusMinutes(1), "important text");

        service.snooze(r.getId(), 1L, 10);

        assertEquals("important text", repo.findById(r.getId()).orElseThrow().getText());
    }

    /** snooze на 5 минут для чужого чата — отказ, время не меняется. */
    @Test
    void snooze_5_min_foreign() {
        Reminder r = service.add(1L, LocalDateTime.now().plusHours(1), "mine");
        LocalDateTime original = r.getDateTime();

        assertFalse(service.snooze(r.getId(), 999L, 5));

        assertEquals(original, repo.findById(r.getId()).orElseThrow().getDateTime());
    }

    /** snooze сдвигает время в будущее. */
    @Test
    void snooze_move() {
        Reminder r = service.add(1L, LocalDateTime.now().minusMinutes(5), "s");
        assertTrue(service.snooze(r.getId(), 1L, 15));
        assertTrue(repo.findById(r.getId()).orElseThrow()
                .getDateTime().isAfter(LocalDateTime.now()));
    }

    /** snooze чужого чата запрещён. */
    @Test
    void snooze_foreign() {
        Reminder r = service.add(1L, LocalDateTime.now().plusHours(1), "m");
        assertFalse(service.snooze(r.getId(), 999L, 15));
    }
}
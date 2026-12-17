package org.example.service;

import org.example.model.Reminder;
import org.example.model.RepeatRule;
import org.example.repository.ReminderRepository;
import org.example.model.ReminderCategory;
import org.example.model.ReminderPriority;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

/**
 * Бизнес-логика напоминаний:
 * - добавление / изменение / удаление
 * - повторяющиеся напоминания (daily / weekly)
 * - обработка сработавших (processDue)
 * - отложить (snooze) и завершить (complete)
 * - отмена серии
 */
public class ReminderService {

    /**
     * Канал доставки уведомлений (реализуется TgBot).
     */
    public interface Notifier {
        void notify(long chatId, String text);
        void notifyReminder(Reminder reminder);
    }

    private final ReminderRepository repository;
    private final Notifier notifier;

    public ReminderService(ReminderRepository repository, Notifier notifier) {
        this.repository = repository;
        this.notifier = notifier;
    }

    public Reminder add(long chatId, LocalDateTime dateTime, String text) {
        Reminder reminder = new Reminder(chatId, dateTime, text);
        return repository.save(reminder);
    }

    public Reminder add(long chatId, LocalDateTime dateTime,
                        String text, ReminderCategory category,
                        ReminderPriority priority) {

        Reminder reminder = new Reminder(
                chatId, dateTime, text,
                RepeatRule.NONE, null, category, priority
        );

        return repository.save(reminder);
    }

    /**
     * Создаёт повторяющееся напоминание.
     * Первое срабатывание — в first, далее по правилу rule.
     * seriesId = id первого напоминания.
     */
    public Reminder addRepeating(long chatId, LocalDateTime first,
                                 String text, RepeatRule rule) {
        if (rule == null || rule == RepeatRule.NONE) {
            return add(chatId, first, text);
        }

        // Сохраняем первое напоминание без seriesId
        Reminder firstReminder = new Reminder(chatId, first, text, rule, null);
        firstReminder = repository.save(firstReminder);

        // Присваиваем seriesId = id первого и обновляем
        Reminder withSeries = new Reminder(
                chatId, first, text, rule, firstReminder.getId()
        );
        withSeries.setId(firstReminder.getId());
        repository.update(withSeries);

        return withSeries;
    }

    public Reminder addRepeating(long chatId, LocalDateTime first,
                                 String text, RepeatRule rule,
                                 ReminderCategory category,
                                 ReminderPriority priority) {

        if (rule == null || rule == RepeatRule.NONE) {
            return add(chatId, first, text, category, priority);
        }

        Reminder firstReminder = new Reminder(
                chatId, first, text, rule, null, category, priority
        );

        firstReminder = repository.save(firstReminder);

        Reminder withSeries = new Reminder(
                chatId, first, text, rule,
                firstReminder.getId(), category, priority
        );

        withSeries.setId(firstReminder.getId());
        repository.update(withSeries);

        return withSeries;
    }

    public Optional<Reminder> findById(Long id) {
        return repository.findById(id);
    }

    public List<Reminder> listByChatId(long chatId) {
        return repository.findByChatId(chatId);
    }

    public boolean delete(long id, long chatId) {
        Optional<Reminder> opt = repository.findById(id);
        if (opt.isEmpty()) return false;
        if (opt.get().getChatId() != chatId) return false;
        repository.deleteById(id);
        return true;
    }

    public boolean edit(long id, long chatId, LocalDateTime dateTime, String text) {
        Optional<Reminder> opt = repository.findById(id);
        if (opt.isEmpty()) return false;
        if (opt.get().getChatId() != chatId) return false;

        Reminder existing = opt.get();
        Reminder updated = new Reminder(
                existing.getChatId(),
                dateTime,
                text,
                existing.getRepeatRule(),
                existing.getSeriesId(),
                existing.getCategory(),
                existing.getPriority()
        );
        updated.setId(existing.getId());
        return repository.update(updated);
    }

    public List<Reminder> listPendingByChatId(long chatId) {
        return repository.findPendingByChatId(chatId);
    }

    /**
     * Отложить напоминание на minutes минут.
     * Сдвигает date_time и сбрасывает notified.
     */
    public boolean snooze(Long id, long chatId, int minutes) {
        Optional<Reminder> opt = repository.findById(id);
        if (opt.isEmpty()) return false;
        if (opt.get().getChatId() != chatId) return false;

        Reminder existing = opt.get();
        Reminder updated = new Reminder(
                existing.getChatId(),
                LocalDateTime.now().plusMinutes(minutes),
                existing.getText(),
                existing.getRepeatRule(),
                existing.getSeriesId(),
                existing.getCategory(),
                existing.getPriority()
        );
        updated.setId(existing.getId());
        return repository.update(updated);
    }

    /**
     * Завершить (удалить) напоминание.
     * Для повторяющегося — удаляет только текущее срабатывание;
     * серия продолжает существовать (следующее уже создано в processDue).
     */
    public boolean complete(Long id, long chatId) {
        return delete(id, chatId);
    }

    /**
     * Удаляет все напоминания серии seriesId, если серия принадлежит chatId.
     */
    public boolean cancelSeries(long chatId, Long seriesId) {
        if (seriesId == null) return false;

        List<Reminder> all = repository.findByChatId(chatId);
        boolean belongs = all.stream()
                .anyMatch(r -> seriesId.equals(r.getSeriesId()));

        if (!belongs) return false;

        repository.deleteBySeriesId(seriesId);
        return true;
    }

    /**
     * Находит все просроченные напоминания (date_time <= now, notified = 0),
     * отправляет уведомление, помечает notified = 1.
     * Для повторяющихся создаёт следующее срабатывание.
     *
     * Вызывается планировщиком (например, каждые 30 секунд).
     */
    public void processDue() {
        LocalDateTime now = LocalDateTime.now();
        List<Reminder> due = repository.findDue(now);

        for (Reminder r : due) {
            try {
                notifier.notifyReminder(r);
                repository.markNotified(r.getId());

                if (r.isRepeating()) {
                    LocalDateTime next = nextOccurrence(r.getDateTime(), r.getRepeatRule());
                    if (next != null) {
                        Reminder nextReminder = new Reminder(
                                r.getChatId(),
                                next,
                                r.getText(),
                                r.getRepeatRule(),
                                r.getSeriesId(),
                                r.getCategory(),
                                r.getPriority()
                        );
                        repository.save(nextReminder);
                    }
                }
            } catch (Exception e) {
                // Не помечаем notified — при следующем запуске попробуем снова
                System.err.println(
                        "Ошибка обработки напоминания #" + r.getId() + ": " + e.getMessage()
                );
            }
        }
    }

    /**
     * Расчёт следующего срабатывания по правилу повтора.
     */
    private LocalDateTime nextOccurrence(LocalDateTime current, RepeatRule rule) {
        if (rule == null) return null;
        return switch (rule) {
            case DAILY -> current.plusDays(1);
            case WEEKLY -> current.plusWeeks(1);
            case NONE -> null;
        };
    }
}
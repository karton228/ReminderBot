package org.example.service;

import org.example.model.Reminder;
import org.example.repository.ReminderRepository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;

public class ReminderService {

    public interface Notifier {
        void notify(long chatId, String text);

        default void notifyReminder(Reminder reminder) {
            notify(
                    reminder.getChatId(),
                    "⏰ Напоминание: " + reminder.getText()
            );
        }
    }

    private final ReminderRepository repository;
    private final Notifier notifier;

    private final ScheduledExecutorService scheduler =
            Executors.newSingleThreadScheduledExecutor();

    public ReminderService(ReminderRepository repository, Notifier notifier) {
        this.repository = repository;
        this.notifier = notifier;

        scheduler.scheduleAtFixedRate(
                this::checkDue,
                0,
                1,
                TimeUnit.MINUTES
        );
    }

    public Reminder add(long chatId, LocalDateTime dateTime, String text) {
        return repository.save(new Reminder(chatId, dateTime, text));
    }

    public List<Reminder> listByChatId(long chatId) {
        return repository.findByChatId(chatId);
    }

    /**
     * Проверяет наступившие напоминания и отправляет их пользователям.
     * Напоминание отмечается отправленным только после успешной отправки.
     */
    private void checkDue() {
        try {
            LocalDateTime now = LocalDateTime.now();

            for (Reminder reminder : repository.findDue(now)) {
                notifier.notifyReminder(reminder);
                repository.markNotified(reminder.getId());
            }

        } catch (Exception e) {
            System.err.println(
                    "Ошибка при проверке напоминаний: " + e.getMessage()
            );
        }
    }

    /**
     * Откладывает напоминание на указанное количество минут.
     *
     * @param id идентификатор напоминания
     * @param chatId идентификатор чата пользователя
     * @param minutes количество минут для отсрочки (5, 10 или 15)
     * @return true, если напоминание успешно перенесено
     */
    public boolean snooze(Long id, long chatId, int minutes) {
        if (minutes != 5 && minutes != 10 && minutes != 15) {
            return false;
        }

        Reminder oldReminder = repository.findById(id).orElse(null);

        if (oldReminder == null || oldReminder.getChatId() != chatId) {
            return false;
        }

        Reminder updated = new Reminder(
                chatId,
                LocalDateTime.now().plusMinutes(minutes),
                oldReminder.getText()
        );

        updated.setId(id);

        return repository.update(updated);
    }

    /**
     * Завершает напоминание и удаляет его из хранилища.
     *
     * @param id идентификатор напоминания
     * @param chatId идентификатор чата пользователя
     * @return true, если напоминание успешно удалено
     */
    public boolean complete(Long id, long chatId) {
        Reminder reminder = repository.findById(id).orElse(null);

        if (reminder == null || reminder.getChatId() != chatId) {
            return false;
        }

        repository.deleteById(id);
        return true;
    }

    public boolean edit(
            Long id,
            long chatId,
            LocalDateTime dateTime,
            String text
    ) {
        Reminder oldReminder = repository.findById(id).orElse(null);

        if (oldReminder == null || oldReminder.getChatId() != chatId) {
            return false;
        }

        Reminder updated = new Reminder(chatId, dateTime, text);
        updated.setId(id);

        return repository.update(updated);
    }

    public boolean delete(Long id, long chatId) {
        return complete(id, chatId);
    }

    public void delete(Long id) {
        repository.deleteById(id);
    }

    public void shutdown() {
        scheduler.shutdown();
    }
}

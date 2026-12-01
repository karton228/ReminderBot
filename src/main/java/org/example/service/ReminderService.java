package org.example.service;

import org.example.model.Reminder;
import org.example.repository.ReminderRepository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;

/**
 * Сервис напоминаний. Не знает, где хранятся данные — просто вызывает репозиторий.
 */
public class ReminderService {

    public interface Notifier {
        void notify(long chatId, String text);
    }

    private final ReminderRepository repository;
    private final Notifier notifier;
    private final ScheduledExecutorService scheduler = Executors.newSingleThreadScheduledExecutor();

    public ReminderService(ReminderRepository repository, Notifier notifier) {
        this.repository = repository;
        this.notifier = notifier;
        scheduler.scheduleAtFixedRate(this::checkDue, 0, 1, TimeUnit.MINUTES);
    }

    public Reminder add(long chatId, LocalDateTime dateTime, String text) {
        return repository.save(new Reminder(chatId, dateTime, text));
    }

    public List<Reminder> listByChatId(long chatId) {
        return repository.findByChatId(chatId);
    }

    public void delete(Long id) {
        repository.deleteById(id);
    }

    private void checkDue() {
        try {
            LocalDateTime now = LocalDateTime.now();
            for (Reminder r : repository.findDue(now)) {
                notifier.notify(r.getChatId(), "⏰ Напоминание: " + r.getText());
                repository.deleteById(r.getId());
            }
        } catch (Exception e) {
            System.err.println("Ошибка при проверке напоминаний: " + e.getMessage());
        }
    }

    public void shutdown() {
        scheduler.shutdown();
    }


    public boolean edit(Long id, long chatId,
                        LocalDateTime dateTime, String text) {

        Reminder oldReminder = repository.findById(id).orElse(null);

        if (oldReminder == null || oldReminder.getChatId() != chatId) {
            return false;
        }

        Reminder updated = new Reminder(chatId, dateTime, text);
        updated.setId(id);

        return repository.update(updated);
    }

    public boolean delete(Long id, long chatId) {
        Reminder reminder = repository.findById(id).orElse(null);

        if (reminder == null || reminder.getChatId() != chatId) {
            return false;
        }

        repository.deleteById(id);
        return true;
    }

}


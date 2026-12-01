package org.example.repository;

import org.example.model.Reminder;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.atomic.AtomicLong;

public class InMemoryReminderRepository implements ReminderRepository {

    private final Map<Long, Reminder> reminders = new LinkedHashMap<>();
    private final AtomicLong idGenerator = new AtomicLong(1);

    @Override
    public Reminder save(Reminder reminder) {
        reminder.setId(idGenerator.getAndIncrement());
        reminders.put(reminder.getId(), reminder);
        return reminder;
    }

    @Override
    public Optional<Reminder> findById(Long id) {
        return Optional.ofNullable(reminders.get(id));
    }

    @Override
    public List<Reminder> findByChatId(long chatId) {
        return reminders.values().stream()
                .filter(r -> r.getChatId() == chatId)
                .toList();
    }

    @Override
    public List<Reminder> findDue(LocalDateTime now) {
        return reminders.values().stream()
                .filter(r -> !r.getDateTime().isAfter(now))
                .toList();
    }

    @Override
    public void deleteById(Long id) {
        reminders.remove(id);
    }

    @Override
    public void deleteByChatId(long chatId) {
        reminders.values().removeIf(r -> r.getChatId() == chatId);
    }

    @Override
    public boolean update(Reminder reminder) {
        if (reminder.getId() == null ||
                !reminders.containsKey(reminder.getId())) {
            return false;
        }

        reminders.put(reminder.getId(), reminder);
        return true;
    }
}

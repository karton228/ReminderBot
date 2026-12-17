package org.example.repository;

import org.example.model.Reminder;

import java.time.LocalDateTime;
import java.util.Comparator;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.HashSet;
import java.util.concurrent.atomic.AtomicLong;

public class InMemoryReminderRepository implements ReminderRepository {

    private final Map<Long, Reminder> reminders = new LinkedHashMap<>();
    private final AtomicLong idGenerator = new AtomicLong(1);
    private final Set<Long> notifiedIds = new HashSet<>();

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
    public List<Reminder> findPendingByChatId(long chatId) {
        return reminders.values().stream()
                .filter(r -> r.getChatId() == chatId)
                .filter(r -> !notifiedIds.contains(r.getId()))
                .sorted(Comparator.comparing(Reminder::getDateTime))
                .toList();
    }

    @Override
    public List<Reminder> findDue(LocalDateTime now) {
        return reminders.values().stream()
                .filter(r -> !r.getDateTime().isAfter(now))
                .filter(r -> !notifiedIds.contains(r.getId()))
                .toList();
    }

    @Override
    public void markNotified(Long id) {
        notifiedIds.add(id);
    }

    @Override
    public void deleteById(Long id) {
        reminders.remove(id);
        notifiedIds.remove(id);
    }

    @Override
    public void deleteByChatId(long chatId) {
        reminders.values().removeIf(r -> r.getChatId() == chatId);
    }

    @Override
    public void deleteBySeriesId(Long seriesId) {
        List<Long> toRemove = reminders.values().stream()
                .filter(r -> Objects.equals(r.getSeriesId(), seriesId))
                .map(Reminder::getId)
                .toList();

        for (Long id : toRemove) {
            reminders.remove(id);
            notifiedIds.remove(id);
        }
    }

    @Override
    public boolean update(Reminder reminder) {
        if (reminder.getId() == null ||
                !reminders.containsKey(reminder.getId())) {
            return false;
        }

        reminders.put(reminder.getId(), reminder);
        notifiedIds.remove(reminder.getId());
        return true;
    }
}
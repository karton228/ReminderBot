package org.example.repository;

import org.example.model.Reminder;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

/**
 * Контракт хранилища напоминаний.
 * Реализация может быть в памяти, в файле, в PostgreSQL и т.д.
 */
public interface ReminderRepository {

    /** Сохранить новое напоминание. Должен присвоить id. */
    Reminder save(Reminder reminder);

    /** Найти по id. */
    Optional<Reminder> findById(Long id);

    /** Все напоминания пользователя. */
    List<Reminder> findByChatId(long chatId);

    /** Все напоминания, время которых <= now (для отправки). */
    List<Reminder> findDue(LocalDateTime now);

    /**
     *  Помечает напоминание как отправленное пользователю.
     * @param id идентификатор напоминания, которое необходимо отметить как отправленное
     */
    void markNotified(Long id);

    /** Удалить по id. */
    void deleteById(Long id);

    /** Удалить все напоминания пользователя. */
    void deleteByChatId(long chatId);

    void deleteBySeriesId(Long seriesId);

    /**
     * Обновляет существующее напоминание.
     * @param reminder напоминание с обновлёнными данными
     * @return true, если напоминание успешно обновлено, иначе false
     */
    boolean update(Reminder reminder);

    /** Только ожидающие (notified = 0) напоминания чата. */
    List<Reminder> findPendingByChatId(long chatId);
}
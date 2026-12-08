package org.example.repository;

import org.example.model.Reminder;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.io.File;
import java.time.LocalDateTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class SqliteReminderRepositoryTest {

    private String dbPath;
    private SqliteReminderRepository repo;

    @BeforeEach
    void setUp() {
        dbPath = System.getProperty("java.io.tmpdir") + "/test_" + System.nanoTime() + ".db";
        repo = new SqliteReminderRepository(dbPath);
    }

    @AfterEach
    void tearDown() {
        new File(dbPath).delete();
    }

    @Test
    void saveAndFindById() {
        Reminder saved = repo.save(new Reminder(1L, LocalDateTime.of(2030, 12, 25, 18, 30), "Хлеб"));

        assertNotNull(saved.getId());
        assertEquals("Хлеб", repo.findById(saved.getId()).orElseThrow().getText());
    }

    @Test
    void findByChatId() {
        repo.save(new Reminder(1L, LocalDateTime.of(2030, 12, 25, 18, 30), "Первое"));
        repo.save(new Reminder(1L, LocalDateTime.of(2030, 12, 26, 10, 0), "Второе"));
        repo.save(new Reminder(2L, LocalDateTime.of(2030, 12, 27, 12, 0), "Чужое"));

        assertEquals(2, repo.findByChatId(1L).size());
    }

    @Test
    void findDue() {
        repo.save(new Reminder(1L, LocalDateTime.now().minusMinutes(5), "Прошлое"));
        repo.save(new Reminder(1L, LocalDateTime.now().plusDays(1), "Будущее"));

        List<Reminder> due = repo.findDue(LocalDateTime.now());
        assertEquals(1, due.size());
        assertEquals("Прошлое", due.get(0).getText());
    }

    @Test
    void update() {
        Reminder saved = repo.save(new Reminder(1L, LocalDateTime.of(2030, 12, 25, 18, 30), "Старое"));

        Reminder updated = new Reminder(1L, LocalDateTime.of(2031, 1, 1, 12, 0), "Новое");
        updated.setId(saved.getId());

        assertTrue(repo.update(updated));
        assertEquals("Новое", repo.findById(saved.getId()).orElseThrow().getText());
    }

    @Test
    void deleteById() {
        Reminder saved = repo.save(new Reminder(1L, LocalDateTime.of(2030, 12, 25, 18, 30), "Удалить"));

        repo.deleteById(saved.getId());

        assertTrue(repo.findById(saved.getId()).isEmpty());
    }

    @Test
    void dataPersists() {
        Reminder saved = repo.save(new Reminder(1L, LocalDateTime.of(2030, 12, 25, 18, 30), "Проверка"));

        SqliteReminderRepository repo2 = new SqliteReminderRepository(dbPath);

        assertEquals("Проверка", repo2.findById(saved.getId()).orElseThrow().getText());
    }
}

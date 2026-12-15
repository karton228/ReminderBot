package org.example.repository;

import org.example.model.Reminder;

import java.sql.*;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public class SqliteReminderRepository implements ReminderRepository {

    private static final DateTimeFormatter FMT =
            DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

    private final String url;

    public SqliteReminderRepository(String dbPath) {
        this.url = "jdbc:sqlite:" + dbPath + "?busy_timeout=5000";
        createTable();
    }


    private void createTable() {
        String sql = "CREATE TABLE IF NOT EXISTS reminders (" +
                "id INTEGER PRIMARY KEY AUTOINCREMENT, " +
                "chat_id INTEGER NOT NULL, " +
                "date_time TEXT NOT NULL, " +
                "text TEXT NOT NULL, " +
                "notified INTEGER NOT NULL DEFAULT 0)";

        try (Connection conn = DriverManager.getConnection(url);
             Statement stmt = conn.createStatement()) {

            // Сначала создаём таблицу, если её ещё нет
            stmt.executeUpdate(sql);

            // Проверяем, существует ли столбец notified
            boolean exists = false;

            try (ResultSet rs = stmt.executeQuery("PRAGMA table_info(reminders)")) {
                while (rs.next()) {
                    if ("notified".equals(rs.getString("name"))) {
                        exists = true;
                        break;
                    }
                }
            }

            // Если столбца нет, добавляем его
            if (!exists) {
                stmt.executeUpdate(
                        "ALTER TABLE reminders ADD COLUMN notified INTEGER NOT NULL DEFAULT 0"
                );
            }

        } catch (SQLException e) {
            throw new RuntimeException("Не удалось создать или обновить таблицу", e);
        }
    }


    @Override
    public Reminder save(Reminder reminder) {
        String sql = "INSERT INTO reminders (chat_id, date_time, text) VALUES (?, ?, ?)";
        try (Connection conn = DriverManager.getConnection(url);
             PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setLong(1, reminder.getChatId());
            ps.setString(2, reminder.getDateTime().format(FMT));
            ps.setString(3, reminder.getText());
            ps.executeUpdate();

            ResultSet keys = ps.getGeneratedKeys();
            if (keys.next()) {
                reminder.setId(keys.getLong(1));
            }
            return reminder;
        } catch (SQLException e) {
            throw new RuntimeException("Ошибка сохранения", e);
        }
    }

    @Override
    public Optional<Reminder> findById(Long id) {
        String sql = "SELECT * FROM reminders WHERE id = ?";
        try (Connection conn = DriverManager.getConnection(url);
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setLong(1, id);
            ResultSet rs = ps.executeQuery();
            if (rs.next()) {
                return Optional.of(mapRow(rs));
            }
            return Optional.empty();
        } catch (SQLException e) {
            throw new RuntimeException("Ошибка поиска по id", e);
        }
    }

    @Override
    public List<Reminder> findByChatId(long chatId) {
        String sql = "SELECT * FROM reminders WHERE chat_id = ? ORDER BY date_time";
        List<Reminder> result = new ArrayList<>();
        try (Connection conn = DriverManager.getConnection(url);
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setLong(1, chatId);
            ResultSet rs = ps.executeQuery();
            while (rs.next()) {
                result.add(mapRow(rs));
            }
        } catch (SQLException e) {
            throw new RuntimeException("Ошибка поиска по chatId", e);
        }
        return result;
    }

    @Override
    public List<Reminder> findDue(LocalDateTime now) {
        String sql = "SELECT * FROM reminders WHERE date_time <= ? AND notified = 0";
        List<Reminder> result = new ArrayList<>();
        try (Connection conn = DriverManager.getConnection(url);
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, now.format(FMT));
            ResultSet rs = ps.executeQuery();
            while (rs.next()) {
                result.add(mapRow(rs));
            }
        } catch (SQLException e) {
            throw new RuntimeException("Ошибка поиска просроченных", e);
        }
        return result;
    }

    @Override
    public void markNotified(Long id) {
        String sql = "UPDATE reminders SET notified = 1 WHERE id = ?";

        try (Connection conn = DriverManager.getConnection(url);
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setLong(1, id);
            ps.executeUpdate();

        } catch (SQLException e) {
            throw new RuntimeException("Ошибка обновления статуса напоминания", e);
        }
    }

    @Override
    public void deleteById(Long id) {
        String sql = "DELETE FROM reminders WHERE id = ?";
        try (Connection conn = DriverManager.getConnection(url);
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setLong(1, id);
            ps.executeUpdate();
        } catch (SQLException e) {
            throw new RuntimeException("Ошибка удаления по id", e);
        }
    }

    @Override
    public void deleteByChatId(long chatId) {
        String sql = "DELETE FROM reminders WHERE chat_id = ?";
        try (Connection conn = DriverManager.getConnection(url);
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setLong(1, chatId);
            ps.executeUpdate();
        } catch (SQLException e) {
            throw new RuntimeException("Ошибка удаления по chatId", e);
        }
    }

    @Override
    public boolean update(Reminder reminder) {
        String sql = """
            UPDATE reminders
            SET chat_id = ?, date_time = ?, text = ?, notified = 0
            WHERE id = ?
            """;
        try (Connection conn = DriverManager.getConnection(url);
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setLong(1, reminder.getChatId());
            ps.setString(2, reminder.getDateTime().format(FMT));
            ps.setString(3, reminder.getText());
            ps.setLong(4, reminder.getId());
            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            throw new RuntimeException("Ошибка обновления", e);
        }
    }

    private Reminder mapRow(ResultSet rs) throws SQLException {
        Reminder r = new Reminder(
                rs.getLong("chat_id"),
                LocalDateTime.parse(rs.getString("date_time"), FMT),
                rs.getString("text")
        );
        r.setId(rs.getLong("id"));
        return r;
    }
}
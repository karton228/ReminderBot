package org.example.repository;

import org.example.model.Reminder;
import org.example.model.RepeatRule;
import org.example.model.ReminderCategory;
import org.example.model.ReminderPriority;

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
                "notified INTEGER NOT NULL DEFAULT 0, " +
                "repeat_rule TEXT NOT NULL DEFAULT 'NONE', " +
                "series_id INTEGER, " +
                "category TEXT NOT NULL DEFAULT 'OTHER', " +
                "priority TEXT NOT NULL DEFAULT 'NORMAL')";;

        try (Connection conn = DriverManager.getConnection(url);
             Statement stmt = conn.createStatement()) {

            // Сначала создаём таблицу, если её ещё нет
            stmt.executeUpdate(sql);

            boolean hasNotified = false;
            boolean hasRepeatRule = false;
            boolean hasSeriesId = false;
            boolean hasCategory = false;
            boolean hasPriority = false;

            try (ResultSet rs = stmt.executeQuery("PRAGMA table_info(reminders)")) {
                while (rs.next()) {
                    String col = rs.getString("name");
                    if ("notified".equals(col)) hasNotified = true;
                    if ("repeat_rule".equals(col)) hasRepeatRule = true;
                    if ("series_id".equals(col)) hasSeriesId = true;
                    if ("category".equals(col)) hasCategory = true;
                    if ("priority".equals(col)) hasPriority = true;
                }
            }

            // Миграции для старых БД
            if (!hasNotified) {
                stmt.executeUpdate(
                        "ALTER TABLE reminders ADD COLUMN notified INTEGER NOT NULL DEFAULT 0"
                );
            }
            if (!hasRepeatRule) {
                stmt.executeUpdate(
                        "ALTER TABLE reminders ADD COLUMN repeat_rule TEXT NOT NULL DEFAULT 'NONE'"
                );
            }
            if (!hasSeriesId) {
                stmt.executeUpdate(
                        "ALTER TABLE reminders ADD COLUMN series_id INTEGER"
                );
            }
            if (!hasCategory) {
                stmt.executeUpdate(
                        "ALTER TABLE reminders ADD COLUMN category " +
                                "TEXT NOT NULL DEFAULT 'OTHER'"
                );
            }

            if (!hasPriority) {
                stmt.executeUpdate(
                        "ALTER TABLE reminders ADD COLUMN priority " +
                                "TEXT NOT NULL DEFAULT 'NORMAL'"
                );
            }

        } catch (SQLException e) {
            throw new RuntimeException("Не удалось создать или обновить таблицу", e);
        }
    }


    @Override
    public Reminder save(Reminder reminder) {
        String sql = "INSERT INTO reminders (chat_id, date_time, text, notified, repeat_rule, series_id, category, priority) " +
                "VALUES (?, ?, ?, 0, ?, ?, ?, ?)";
        try (Connection conn = DriverManager.getConnection(url);
             PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {

            ps.setLong(1, reminder.getChatId());
            ps.setString(2, reminder.getDateTime().format(FMT));
            ps.setString(3, reminder.getText());
            ps.setString(4, reminder.getRepeatRule().name());
            if (reminder.getSeriesId() != null) {
                ps.setLong(5, reminder.getSeriesId());
            } else {
                ps.setNull(5, Types.INTEGER);
            }
            ps.setString(6, reminder.getCategory().name());
            ps.setString(7, reminder.getPriority().name());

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
            SET chat_id = ?, date_time = ?, text = ?, notified = 0,
                repeat_rule = ?, series_id = ?, category = ?, priority = ?
            WHERE id = ?
            """;
        try (Connection conn = DriverManager.getConnection(url);
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setLong(1, reminder.getChatId());
            ps.setString(2, reminder.getDateTime().format(FMT));
            ps.setString(3, reminder.getText());
            ps.setString(4, reminder.getRepeatRule().name());
            if (reminder.getSeriesId() != null) {
                ps.setLong(5, reminder.getSeriesId());
            } else {
                ps.setNull(5, Types.INTEGER);
            }
            ps.setString(6, reminder.getCategory().name());
            ps.setString(7, reminder.getPriority().name());
            ps.setLong(8, reminder.getId());

            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            throw new RuntimeException("Ошибка обновления", e);
        }
    }

    private Reminder mapRow(ResultSet rs) throws SQLException {
        Reminder r = new Reminder(
                rs.getLong("chat_id"),
                LocalDateTime.parse(rs.getString("date_time"), FMT),
                rs.getString("text"),
                RepeatRule.valueOf(rs.getString("repeat_rule")),
                rs.getObject("series_id") == null ? null : rs.getLong("series_id"),
                ReminderCategory.valueOf(rs.getString("category")),
                ReminderPriority.valueOf(rs.getString("priority"))
        );
        r.setId(rs.getLong("id"));
        return r;
    }

    @Override
    public void deleteBySeriesId(Long seriesId) {
        String sql = "DELETE FROM reminders WHERE series_id = ?";
        try (Connection conn = DriverManager.getConnection(url);
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setLong(1, seriesId);
            ps.executeUpdate();
        } catch (SQLException e) {
            throw new RuntimeException("Ошибка удаления серии", e);
        }
    }

    // только ожидающие (notified = 0)
    @Override
    public List<Reminder> findPendingByChatId(long chatId) {
        String sql = "SELECT * FROM reminders " +
                "WHERE chat_id = ? AND notified = 0 " +
                "ORDER BY date_time";
        List<Reminder> result = new ArrayList<>();
        try (Connection conn = DriverManager.getConnection(url);
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setLong(1, chatId);
            ResultSet rs = ps.executeQuery();
            while (rs.next()) {
                result.add(mapRow(rs));
            }
        } catch (SQLException e) {
            throw new RuntimeException("Ошибка поиска ожидающих напоминаний", e);
        }
        return result;
    }
}
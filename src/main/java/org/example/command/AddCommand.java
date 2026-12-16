package org.example.command;

import org.example.model.Reminder;
import org.example.model.RepeatRule;
import org.example.service.ReminderService;
import org.example.model.ReminderCategory;
import org.example.model.ReminderPriority;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;

public class AddCommand implements Command {

    private final ReminderService service;
    private final DateTimeFormatter fmt = DateTimeFormatter.ofPattern("dd.MM.yyyy HH:mm");

    public AddCommand(ReminderService service) {
        this.service = service;
    }

    @Override
    public String name() {
        return "add";
    }

    @Override
    public String description() {
        return "Добавление напоминания";
    }

    @Override
    public String detailedHelp() {
        return "Создаёт напоминание.\n" +
                "Формат: /add ДД.ММ.ГГГГ ЧЧ:ММ Текст [daily|weekly]\n" +
                "Пример: /add 25.12.2025 10:00 Поздравить маму\n" +
                "Пример с повтором: /add 25.12.2025 10:00 Поздравить маму daily" +
                "\nДополнительные параметры:\n" +
                "категория:работа — рабочее напоминание\n" +
                "категория:учёба — учебное напоминание\n" +
                "категория:личное — личное напоминание\n" +
                "категория:другое — другая категория\n" +
                "приоритет:обычный — обычный приоритет\n" +
                "приоритет:высокий — высокий приоритет\n\n" +
                "Пример:\n" +
                "/add 2026-12-20 18:00 Подготовить проект категория:учёба приоритет:высокий\n";
    }

    @Override
    public String execute(String arg, long chatId) {
        if (arg == null || arg.isBlank()) {
            return "Формат: /add ДД.ММ.ГГГГ ЧЧ:ММ Текст [daily|weekly]";
        }

        String[] p = arg.trim().split("\\s+", 3);
        if (p.length < 3) {
            return "Неверный формат. Ожидается ДД.ММ.ГГГГ ЧЧ:ММ напоминание [daily|weekly]";
        }

        LocalDateTime dt;
        try {
            dt = LocalDateTime.parse(p[0] + " " + p[1], fmt);
        } catch (DateTimeParseException e) {
            return "Неверный формат даты/времени. Ожидается ДД.ММ.ГГГГ ЧЧ:ММ";
        }

        if (dt.isBefore(LocalDateTime.now())) {
            return "Нельзя создать напоминание в прошлом";
        }

        // p[2] — весь остаток: "Купить хлеб daily" или "Купить хлеб и молоко"
        String tail = p[2].trim();
        String[] words = tail.split("\\s+");
        RepeatRule rule = RepeatRule.NONE;
        ReminderCategory category = ReminderCategory.OTHER;
        ReminderPriority priority = ReminderPriority.NORMAL;

        java.util.List<String> textWords = new java.util.ArrayList<>();

        try {
            for (String word : words) {
                String lower = word.toLowerCase();

                if (lower.startsWith("категория:")) {
                    category = ReminderCategory.fromValue(
                            word.substring("категория:".length()));
                } else if (lower.startsWith("приоритет:")) {
                    priority = ReminderPriority.fromValue(
                            word.substring("приоритет:".length()));
                } else if (lower.equals("daily")
                        || lower.equals("ежедневно")) {
                    rule = RepeatRule.DAILY;
                } else if (lower.equals("weekly")
                        || lower.equals("еженедельно")) {
                    rule = RepeatRule.WEEKLY;
                } else {
                    textWords.add(word);
                }
            }
        } catch (IllegalArgumentException e) {
            return e.getMessage();
        }

        String text = String.join(" ", textWords).trim();

        if (text.isBlank()) {
            return "Текст напоминания не может быть пустым.";
        }

        if (rule == RepeatRule.NONE) {
            service.add(chatId, dt, text, category, priority);
            return "Добавлено: " + dt.format(fmt) + " — " + text + "\nКатегория: " + category.getDisplayName()
                    + "\nПриоритет: " + priority.getDisplayName();
        } else {
            Reminder saved = service.addRepeating(chatId, dt, text, rule, category, priority);
            return "Добавлено с повтором (" + rule + ", серия #" + saved.getSeriesId() + "): "
                    + dt.format(fmt) + " — " + text + "\nКатегория: " + category.getDisplayName()
                    + "\nПриоритет: " + priority.getDisplayName();
        }
    }
}
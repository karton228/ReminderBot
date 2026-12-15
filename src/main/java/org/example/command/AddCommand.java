package org.example.command;

import org.example.model.Reminder;
import org.example.model.RepeatRule;
import org.example.service.ReminderService;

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
                "Пример с повтором: /add 25.12.2025 10:00 Поздравить маму daily";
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
        String lastWord = words[words.length - 1];
        String last = lastWord.toLowerCase();

        RepeatRule rule = RepeatRule.NONE;
        String text;

        if (last.equals("daily") || last.equals("ежедневно")) {
            rule = RepeatRule.DAILY;
            text = tail.substring(0, tail.length() - lastWord.length()).trim();
        } else if (last.equals("weekly") || last.equals("еженедельно")) {
            rule = RepeatRule.WEEKLY;
            text = tail.substring(0, tail.length() - lastWord.length()).trim();
        } else {
            text = tail;
        }

        if (text.isBlank()) {
            return "Текст напоминания не может быть пустым.";
        }

        if (rule == RepeatRule.NONE) {
            service.add(chatId, dt, text);
            return "Добавлено: " + dt.format(fmt) + " — " + text;
        } else {
            Reminder saved = service.addRepeating(chatId, dt, text, rule);
            return "Добавлено с повтором (" + rule + ", серия #" + saved.getSeriesId() + "): "
                    + dt.format(fmt) + " — " + text;
        }
    }
}
package org.example.command;

import org.example.model.Reminder;
import org.example.service.ReminderService;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;

/**
 * /add — создаёт напоминание.
 */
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
        return "Создаёт напоминание. Формат: /add ДД.ММ.ГГГГ ЧЧ:ММ Текст";
    }

    @Override
    public String execute(String arg, long chatId) {
        if (arg == null || arg.isBlank()) {
            return "Формат: /add ДД.ММ.ГГГГ ЧЧ:ММ Текст";
        }

        String[] p = arg.trim().split("\\s+", 3);
        if (p.length < 3) {
            return "Неверный формат. Ожидается ДД.ММ.ГГГГ ЧЧ:ММ напоминание";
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

        Reminder saved = service.add(chatId, dt, p[2]);
        return "Добавлено: " + dt.format(fmt) + " — " + p[2];
    }
}
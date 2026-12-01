package org.example.command;

import org.example.service.ReminderService;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;

public class EditCommand implements Command {

    private final ReminderService service;

    private final DateTimeFormatter fmt =
            DateTimeFormatter.ofPattern("dd.MM.yyyy HH:mm");

    public EditCommand(ReminderService service) {
        this.service = service;
    }

    @Override
    public String name() {
        return "edit";
    }

    @Override
    public String description() {
        return "Изменение напоминания";
    }

    @Override
    public String detailedHelp() {
        return "Формат: /edit ID ДД.ММ.ГГГГ ЧЧ:ММ Новый текст";
    }

    @Override
    public String execute(String arg, long chatId) {
        if (arg == null || arg.isBlank()) {
            return detailedHelp();
        }

        String[] parts = arg.trim().split("\\s+", 4);

        if (parts.length < 4) {
            return "Неверный формат.\n" + detailedHelp();
        }

        Long id;

        try {
            id = Long.parseLong(parts[0]);
        } catch (NumberFormatException e) {
            return "ID должен быть числом.";
        }

        LocalDateTime dateTime;

        try {
            dateTime = LocalDateTime.parse(
                    parts[1] + " " + parts[2], fmt
            );
        } catch (DateTimeParseException e) {
            return "Неверный формат даты. Используй ДД.ММ.ГГГГ ЧЧ:ММ";
        }

        if (dateTime.isBefore(LocalDateTime.now())) {
            return "Нельзя установить время в прошлом.";
        }

        String text = parts[3].trim();

        if (text.isEmpty()) {
            return "Текст напоминания не может быть пустым.";
        }

        boolean updated = service.edit(id, chatId, dateTime, text);

        if (!updated) {
            return "Напоминание с таким ID не найдено.";
        }

        return "Напоминание #" + id + " успешно изменено!\n"
                + dateTime.format(fmt) + "\n"
                + text;
    }
}

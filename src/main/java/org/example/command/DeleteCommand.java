package org.example.command;

import org.example.service.ReminderService;

public class DeleteCommand implements Command {

    private final ReminderService service;

    public DeleteCommand(ReminderService service) {
        this.service = service;
    }

    @Override
    public String name() {
        return "delete";
    }

    @Override
    public String description() {
        return "Удаление напоминания";
    }

    @Override
    public String detailedHelp() {
        return "Формат: /delete ID";
    }

    @Override
    public String execute(String argument, long chatId) {
        if (argument == null || argument.trim().isEmpty()) {
            return detailedHelp();
        }

        long id;

        try {
            id = Long.parseLong(argument.trim());
        } catch (NumberFormatException e) {
            return "ID должен быть числом.";
        }

        boolean deleted = service.delete(id, chatId);

        if (!deleted) {
            return "Напоминание с таким ID не найдено.";
        }

        return "Напоминание #" + id + " успешно удалено!";
    }
}


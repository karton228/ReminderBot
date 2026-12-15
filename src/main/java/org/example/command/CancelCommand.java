package org.example.command;

import org.example.command.Command;
import org.example.model.Reminder;
import org.example.service.ReminderService;

import java.util.Optional;

public class CancelCommand implements Command {

    private final ReminderService service;

    public CancelCommand(ReminderService service) {
        this.service = service;
    }

    @Override
    public String name() {
        return "cancel";
    }

    @Override
    public String description() {
        return "Отмена серии напоминаний";
    }

    @Override
    public String detailedHelp() {
        return "Формат: /cancel ID\n" +
                "Удаляет напоминание и все его повторы (если это серия).";
    }

    @Override
    public String execute(String arg, long chatId) {
        if (arg == null || arg.isBlank()) {
            return detailedHelp();
        }

        long id;
        try {
            id = Long.parseLong(arg.trim());
        } catch (NumberFormatException e) {
            return "ID должен быть числом.";
        }

        Optional<Reminder> opt = service.findById(id);
        if (opt.isEmpty() || opt.get().getChatId() != chatId) {
            return "Напоминание с таким ID не найдено.";
        }

        Reminder r = opt.get();
        if (r.getSeriesId() != null) {
            service.cancelSeries(chatId, r.getSeriesId());
            return "Серия напоминаний #" + r.getSeriesId() + " отменена.";
        } else {
            service.delete(id, chatId);
            return "Напоминание #" + id + " удалено.";
        }
    }
}


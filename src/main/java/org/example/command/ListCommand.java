package org.example.command;

import org.example.model.Reminder;
import org.example.service.ReminderService;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.stream.Collectors;

public class ListCommand implements Command {

    private final ReminderService service;

    private final DateTimeFormatter fmt =
            DateTimeFormatter.ofPattern("dd.MM.yyyy HH:mm");

    public ListCommand(ReminderService service) {
        this.service = service;
    }

    @Override
    public String name() {
        return "list";
    }

    @Override
    public String description() {
        return "Просмотр списка напоминаний";
    }

    @Override
    public String detailedHelp() {
        return "/list today - на сегодня\n" +
                "/list week - на неделю\n" +
                "/list all - все напоминания";
    }

    @Override
    public String execute(String arg, long chatId) {

        if (arg == null || arg.isBlank()) {
            return "📋 Выберите период:\n\n" +
                    "/list today - на сегодня\n" +
                    "/list week - на неделю\n" +
                    "/list all - все напоминания";
        }

        String period = arg.trim().toLowerCase(Locale.ROOT);

        LocalDateTime now = LocalDateTime.now();

        List<Reminder> reminders = service.listByChatId(chatId);

        reminders = reminders.stream()
                .sorted(Comparator.comparing(Reminder::getDateTime))
                .collect(Collectors.toList());

        switch (period) {

            case "today":
            case "сегодня":
                LocalDateTime startToday = LocalDate.now().atStartOfDay();
                LocalDateTime endToday = LocalDate.now().atTime(LocalTime.MAX);

                reminders = reminders.stream()
                        .filter(r -> !r.getDateTime().isBefore(startToday)
                                && !r.getDateTime().isAfter(endToday))
                        .collect(Collectors.toList());

                break;

            case "week":
            case "неделя":
                LocalDateTime endWeek = now.plusDays(7);

                reminders = reminders.stream()
                        .filter(r -> !r.getDateTime().isBefore(now)
                                && !r.getDateTime().isAfter(endWeek))
                        .collect(Collectors.toList());

                break;

            case "all":
            case "все":
            case "всё":
                break;

            default:
                return "❌ Неизвестный период.\n\n" +
                        "Используйте:\n" +
                        "/list today\n" +
                        "/list week\n" +
                        "/list all";
        }

        if (reminders.isEmpty()) {
            return "📭 Напоминаний за выбранный период нет.";
        }

        StringBuilder result = new StringBuilder();
        result.append("📋 Ваши напоминания:\n\n");

        int number = 1;

        for (Reminder reminder : reminders) {
            result.append(number++)
                    .append(". 📅 ")
                    .append(reminder.getDateTime().format(fmt))
                    .append("\n")
                    .append("   📝 ")
                    .append(reminder.getText())
                    .append("\n\n");
        }

        return result.toString();
    }
}

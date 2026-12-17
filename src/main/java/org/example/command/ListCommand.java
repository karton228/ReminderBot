package org.example.command;

import org.example.model.Reminder;
import org.example.service.ReminderService;
import org.example.model.ReminderCategory;
import org.example.model.ReminderPriority;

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
                "/list all - все напоминания\n" +
                "/list all категория:работа\n" +
                "/list all приоритет:высокий\n" +
                "/list all категория:учёба приоритет:высокий";
    }

    @Override
    public String execute(String arg, long chatId) {

        if (arg == null || arg.isBlank()) {
            return "📋 Выберите период:\n\n" +
                    "/list today - на сегодня\n" +
                    "/list week - на неделю\n" +
                    "/list all - все напоминания";
        }

        String[] parts = arg.trim().split("\\s+");
        String period = parts[0].toLowerCase(Locale.ROOT);

        ReminderCategory category = null;
        ReminderPriority priority = null;


        //обработка фильтров
        try {
            for (int i = 1; i < parts.length; i++) {

                String filter = parts[i].toLowerCase(Locale.ROOT);

                if (filter.startsWith("категория:")) {
                    category = ReminderCategory.fromValue(
                            filter.substring("категория:".length())
                    );

                } else if (filter.startsWith("приоритет:")) {
                    priority = ReminderPriority.fromValue(
                            filter.substring("приоритет:".length())
                    );

                } else {
                    return "Неизвестный фильтр: " + parts[i];
                }
            }

        } catch (IllegalArgumentException e) {
            return e.getMessage();
        }

        LocalDateTime now = LocalDateTime.now();

        List<Reminder> reminders;
        if (period.equals("all") || period.equals("все") || period.equals("всё")) {
            reminders = service.listPendingByChatId(chatId);
        } else {
            reminders = service.listByChatId(chatId);
        }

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
                LocalDateTime startWeek = LocalDate.now().atStartOfDay();
                LocalDateTime endWeek = LocalDate.now().plusDays(7).atTime(LocalTime.MAX);

                reminders = reminders.stream()
                        .filter(r -> !r.getDateTime().isBefore(startWeek)
                                && !r.getDateTime().isAfter(endWeek))
                        .collect(Collectors.toList());
                break;

            case "all":
            case "все":
            case "всё":
                // уже взяты pending в начале
                break;

            default:
                return "❌ Неизвестный период.\n\n" +
                        "Используйте:\n" +
                        "/list today\n" +
                        "/list week\n" +
                        "/list all";
        }

        // Фильтрация по категории
        if (category != null) {
            ReminderCategory selectedCategory = category;

            reminders = reminders.stream()
                    .filter(r -> r.getCategory() == selectedCategory)
                    .collect(Collectors.toList());
        }

        // Фильтрация по приоритету
        if (priority != null) {
            ReminderPriority selectedPriority = priority;

            reminders = reminders.stream()
                    .filter(r -> r.getPriority() == selectedPriority)
                    .collect(Collectors.toList());
        }

        if (reminders.isEmpty()) {
            return "📭 Напоминаний за выбранный период нет.";
        }

        StringBuilder result = new StringBuilder();
        result.append("📋 Ваши напоминания:\n\n");

        int index = 1;
        for (Reminder reminder : reminders) {
            result.append(index++)
                    .append(". [ID: ")
                    .append(reminder.getId())
                    .append("] 📅 ")
                    .append(reminder.getDateTime().format(fmt))
                    .append("\n")
                    .append("   📝 ")
                    .append(reminder.getText())
                    .append("\n")
                    .append("   Категория: ")
                    .append(reminder.getCategory().getDisplayName())
                    .append("\n")
                    .append("   Приоритет: ")
                    .append(reminder.getPriority().getDisplayName())
                    .append("\n\n");
        }

        return result.toString();
    }
}

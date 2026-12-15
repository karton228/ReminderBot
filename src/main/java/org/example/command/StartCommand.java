package org.example.command;

import org.example.model.Reminder;
import org.example.service.ReminderService;

import java.util.Optional;

public class StartCommand implements Command {

    @Override
    public String name() {
        return "start";
    }

    @Override
    public String description() {
        return "Начать работу с ботом";
    }

    @Override
    public String detailedHelp() {
        return "Команда /start выводит приветствие и краткую инструкцию.\n" +
                "Аргументы не требуются.";
    }

    @Override
    public String execute(String argument, long chatId) {
        return "👋 Привет! Я ReminderBot — бот-напоминалка.\n\n" +
                "Записывайте события с датой и временем — я напомню в нужный момент.\n\n" +
                "Введите /help, чтобы увидеть список команд.";
    }
}
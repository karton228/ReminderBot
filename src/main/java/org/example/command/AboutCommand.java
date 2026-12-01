package org.example.command;

public class AboutCommand implements Command {

    @Override
    public String name() {
        return "about";
    }

    @Override
    public String description() {
        return "О назначении бота";
    }

    @Override
    public String detailedHelp() {
        return "Команда /about выводит описание концепции бота — зачем он нужен\n" +
                "и какие задачи решает. Аргументы не требуются.";
    }

    @Override
    public String execute(String argument, long chatId) {
        return "📌 ReminderBot — бот-напоминалка.\n\n" +
                "Помогает не забывать о важных событиях: вы записываете дату, время\n" +
                "и текст — бот присылает уведомление в нужный момент.\n\n" +
                "Просто напишите боту, что и когда — остальное он сделает сам.\n\n" +
                "Команды: /help";
    }
}

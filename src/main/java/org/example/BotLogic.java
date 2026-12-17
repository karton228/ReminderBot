package org.example;

import org.example.command.AboutCommand;
import org.example.command.AuthorCommand;
import org.example.command.CommandRegistry;
import org.example.command.HelpCommand;
import org.example.command.StartCommand;
import org.example.command.AddCommand;
import org.example.command.ListCommand;
import org.example.command.EditCommand;
import org.example.command.DeleteCommand;
import org.example.command.CancelCommand;
import org.example.service.ReminderService;

public class BotLogic {

    private final CommandRegistry registry;

    public BotLogic(ReminderService reminderService) {
        this.registry = new CommandRegistry();

        registry.register(new StartCommand());
        registry.register(new AuthorCommand());
        registry.register(new AboutCommand());
        registry.register(new AddCommand(reminderService));
        registry.register(new ListCommand(reminderService));
        registry.register(new EditCommand(reminderService));
        registry.register(new DeleteCommand(reminderService));
        registry.register(new CancelCommand(reminderService));
        registry.register(new HelpCommand(registry));
    }

    public String makeMessage(String text, long chatId) {
        if (text == null || text.isBlank()) {
            return "Пустое сообщение. Введите /help.";
        }
        if (!text.startsWith("/")) {
            return "Я понимаю только команды. Введите /help.";
        }

        String withoutSlash = text.substring(1).trim();
        String[] parts = withoutSlash.split("\\s+", 2);
        String name = parts[0].toLowerCase();
        String argument = parts.length > 1 ? parts[1].trim() : "";

        int at = name.indexOf('@');
        if (at > 0) {
            name = name.substring(0, at);
        }

        return registry.get(name)
                .map(cmd -> cmd.execute(argument, chatId))
                .orElse("Неизвестная команда: /" + name + "\n" +
                        "Используйте /help для списка команд.");
    }
}
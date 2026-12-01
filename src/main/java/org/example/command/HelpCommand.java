package org.example.command;

public class HelpCommand implements Command {

    private final CommandRegistry registry;

    public HelpCommand(CommandRegistry registry) {
        this.registry = registry;
    }

    @Override
    public String name() {
        return "help";
    }

    @Override
    public String description() {
        return "Справка по командам";
    }

    @Override
    public String detailedHelp() {
        return "Использование:\n" +
                "/help — список всех команд\n" +
                "/help <command> — подробная справка по конкретной команде\n\n" +
                "Пример: /help author";
    }

    @Override
    public String execute(String argument, long chatId) {
        // Без аргумента — список всех команд (строится из реестра!)
        if (argument == null || argument.isBlank()) {
            StringBuilder sb = new StringBuilder("📖 Доступные команды:\n\n");
            for (Command cmd : registry.getAll()) {
                sb.append("/").append(cmd.name())
                        .append(" — ").append(cmd.description())
                        .append("\n");
            }
            sb.append("\nПодробнее: /help <command>");
            return sb.toString();
        }

        // С аргументом — справка по конкретной команде
        String name = argument.trim().toLowerCase();
        return registry.get(name)
                .map(Command::detailedHelp)
                .orElse("❓ Команда '" + name + "' не найдена.\n" +
                        "Используйте /help, чтобы увидеть список доступных команд.");
    }
}
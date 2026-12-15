package org.example;

import org.example.repository.InMemoryReminderRepository;
import org.example.repository.ReminderRepository;
import org.example.service.ReminderService;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;

import static org.junit.jupiter.api.Assertions.assertTrue;

class BotLogicTest {

    private ReminderService service;
    private BotLogic logic;

    @BeforeEach
    void setUp() {
        ReminderRepository repository = new InMemoryReminderRepository();

        ReminderService.Notifier notifier = new ReminderService.Notifier() {
            @Override public void notify(long chatId, String text) {}
            @Override public void notifyReminder(org.example.model.Reminder reminder) {}
        };

        service = new ReminderService(repository, notifier);
        logic = new BotLogic(service);
    }

    @AfterEach
    void tearDown() {
        // ReminderService не имеет shutdown() — планировщик в тестах не создаётся.
    }

    @Test
    @DisplayName("Неизвестная команда")
    void unknownCommand() {
        var reply = logic.makeMessage("/unknown", 1L);

        assertTrue(reply.toLowerCase().contains("неизвестн"), "получили: " + reply);
        assertTrue(reply.contains("/help"), "получили: " + reply);
    }

    @Test
    @DisplayName("Пустое сообщение")
    void emptyMessage() {
        var reply = logic.makeMessage("   ", 1L);
        assertTrue(reply.contains("Пустое сообщение"), "получили: " + reply);
    }

    @Test
    @DisplayName("Текст без слэша")
    void notACommand() {
        var reply = logic.makeMessage("привет", 1L);
        assertTrue(reply.contains("только команды"), "получили: " + reply);
    }

    @Test
    @DisplayName("Команда /help отвечает списком")
    void helpCommand() {
        var reply = logic.makeMessage("/help", 1L);
        assertTrue(reply.contains("/add"), "получили: " + reply);
        assertTrue(reply.contains("/cancel"), "получили: " + reply);
    }

    @Test
    @DisplayName("Команда /cancel зарегистрирована")
    void cancelCommandRegistered() {
        var reply = logic.makeMessage("/cancel", 1L);
        assertTrue(reply.contains("Формат") || reply.contains("/cancel"),
                "получили: " + reply);
    }
}
package org.example;

import org.example.service.ReminderService;
import org.example.repository.InMemoryReminderRepository;
import org.example.repository.ReminderRepository;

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
        service = new ReminderService(repository, (chatId, text) -> {});
        logic = new BotLogic(service);
    }

    @AfterEach
    void tearDown() {
        service.shutdown();
    }

    @Test
    @DisplayName("Неизвестная команда")
    void unknownCommand() {
        ReminderRepository repository = new InMemoryReminderRepository();
        ReminderService service = new ReminderService(repository, (chatId, text) -> {});
        var reply = new BotLogic(service).makeMessage("/unknown", 1L);

        assertTrue(reply.toLowerCase().contains("неизвестн"), "получили: " + reply);
        assertTrue(reply.contains("/help"), "получили: " + reply);
    }
}
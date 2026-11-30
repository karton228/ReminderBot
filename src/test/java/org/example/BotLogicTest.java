package org.example;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertTrue;

class BotLogicTest {
    @Test
    @DisplayName("Неизвестная команда")
    void unknownCommand() {
        var reply = new BotLogic().makeMessage("/unknown", 1L);

        assertTrue(reply.toLowerCase().contains("неизвестн"), "получили: " + reply);
        assertTrue(reply.contains("/help"), "получили: " + reply);
    }
}
package org.example.service;

import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;

public class ReminderScheduler {

    private final ReminderService service;
    private final ScheduledExecutorService executor;

    public ReminderScheduler(ReminderService service) {
        this.service = service;
        this.executor = Executors.newSingleThreadScheduledExecutor();
    }

    public void start() {
        executor.scheduleAtFixedRate(() -> {
            try {
                service.processDue();
            } catch (Exception e) {
                System.err.println("Ошибка в планировщике: " + e.getMessage());
            }
        }, 0, 30, TimeUnit.SECONDS);
    }

    public void stop() {
        executor.shutdown();
    }
}

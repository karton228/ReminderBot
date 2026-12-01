package org.example.model;

import java.time.LocalDateTime;

public class Reminder {
    private Long id; // null пока не сохранён в БД
    private final long chatId;
    private final LocalDateTime dateTime;
    private final String text;

    public Reminder(long chatId, LocalDateTime dateTime, String text) {
        this.chatId = chatId;
        this.dateTime = dateTime;
        this.text = text;
    }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public long getChatId() { return chatId; }
    public LocalDateTime getDateTime() { return dateTime; }
    public String getText() { return text; }

    @Override
    public String toString() {
        return "[" + id + "] " + dateTime + " — " + text;
    }
}

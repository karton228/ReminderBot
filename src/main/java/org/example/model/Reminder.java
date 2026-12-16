package org.example.model;

import java.time.LocalDateTime;

public class Reminder {
    private Long id; // null пока не сохранён в БД
    private final long chatId;
    private final LocalDateTime dateTime;
    private final String text;
    private final RepeatRule repeatRule; // NONE, DAILY, WEEKLY
    private final Long seriesId;         // null для одиночных
    private final ReminderCategory category;
    private final ReminderPriority priority;


    public Reminder(long chatId, LocalDateTime dateTime, String text) {
        this(chatId, dateTime, text, RepeatRule.NONE, null);
    }

    public Reminder(long chatId, LocalDateTime dateTime, String text,
                    RepeatRule repeatRule, Long seriesId) {
        this(chatId, dateTime, text, repeatRule, seriesId,
                ReminderCategory.OTHER, ReminderPriority.NORMAL);
    }

    public Reminder(long chatId, LocalDateTime dateTime, String text,
                    RepeatRule repeatRule, Long seriesId,
                    ReminderCategory category, ReminderPriority priority) {

        this.chatId = chatId;
        this.dateTime = dateTime;
        this.text = text;
        this.repeatRule = repeatRule == null ? RepeatRule.NONE : repeatRule;
        this.seriesId = seriesId;
        this.category = category == null ? ReminderCategory.OTHER : category;
        this.priority = priority == null ? ReminderPriority.NORMAL : priority;
    }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public long getChatId() { return chatId; }
    public LocalDateTime getDateTime() { return dateTime; }
    public String getText() { return text; }
    public RepeatRule getRepeatRule() { return repeatRule; }
    public Long getSeriesId() { return seriesId; }

    public ReminderCategory getCategory() {
        return category;
    }

    public ReminderPriority getPriority() {
        return priority;
    }

    public boolean isRepeating() {
        return repeatRule != RepeatRule.NONE;
    }

    @Override
    public String toString() {
        return "[" + id + "] " + dateTime + " — " + text +
                (isRepeating() ? " (" + repeatRule + ")" : "");
    }
}

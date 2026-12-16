package org.example.model;

public enum ReminderCategory {
    WORK("Работа"),
    STUDY("Учёба"),
    PERSONAL("Личное"),
    OTHER("Другое");

    private final String displayName;

    ReminderCategory(String displayName) {
        this.displayName = displayName;
    }

    public String getDisplayName() {
        return displayName;
    }

    public static ReminderCategory fromValue(String value) {
        if (value == null) return OTHER;

        return switch (value.toLowerCase().trim()) {
            case "работа", "work" -> WORK;
            case "учёба", "учеба", "study" -> STUDY;
            case "личное", "personal" -> PERSONAL;
            case "другое", "other" -> OTHER;
            default -> throw new IllegalArgumentException(
                    "Неизвестная категория: " + value);
        };
    }
}




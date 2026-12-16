package org.example.model;

public enum ReminderPriority {
    NORMAL("Обычный"),
    HIGH("Высокий");

    private final String displayName;

    ReminderPriority(String displayName) {
        this.displayName = displayName;
    }

    public String getDisplayName() {
        return displayName;
    }

    public static ReminderPriority fromValue(String value) {
        if (value == null) return NORMAL;

        return switch (value.toLowerCase().trim()) {
            case "обычный", "normal" -> NORMAL;
            case "высокий", "high" -> HIGH;
            default -> throw new IllegalArgumentException(
                    "Неизвестный приоритет: " + value);
        };
    }
}

package com.progressdiary.model;

public enum ProgressLevel {
    LOW("Низкий прогресс"),
    MEDIUM("Средний прогресс"),
    HIGH("Высокий прогресс");

    private final String displayName;

    ProgressLevel(String displayName) {
        this.displayName = displayName;
    }

    public String getDisplayName() {
        return displayName;
    }
}
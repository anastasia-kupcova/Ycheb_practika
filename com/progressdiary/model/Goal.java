package com.progressdiary.model;

import java.time.LocalDate;

public class Goal {
    private int id;
    private String title;
    private String description;
    private LocalDate startDate;
    private LocalDate endDate;
    private int progress;
    private GoalStatus status;

    public enum GoalStatus {
        ACTIVE("Активная"),
        COMPLETED("Завершена"),
        CANCELLED("Отменена");

        private final String displayName;

        GoalStatus(String displayName) {
            this.displayName = displayName;
        }

        public String getDisplayName() {
            return displayName;
        }
    }

    public Goal() {
        this.progress = 0;
        this.status = GoalStatus.ACTIVE;
        this.startDate = LocalDate.now();
    }

    public Goal(String title) {
        this();
        this.title = title;
    }

    public Goal(int id, String title, String description, LocalDate startDate,
                LocalDate endDate, int progress, GoalStatus status) {
        this.id = id;
        this.title = title;
        this.description = description;
        this.startDate = startDate;
        this.endDate = endDate;
        this.progress = progress;
        this.status = status;
    }

    // Геттеры и сеттеры
    public int getId() {
        return id;
    }

    public void setId(int id) {
        this.id = id;
    }

    public String getTitle() {
        return title;
    }

    public void setTitle(String title) {
        this.title = title;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    public LocalDate getStartDate() {
        return startDate;
    }

    public void setStartDate(LocalDate startDate) {
        this.startDate = startDate;
    }

    public LocalDate getEndDate() {
        return endDate;
    }

    public void setEndDate(LocalDate endDate) {
        this.endDate = endDate;
    }

    public int getProgress() {
        return progress;
    }

    public void setProgress(int progress) {
        this.progress = Math.max(0, Math.min(100, progress));
        if (this.progress == 100) {
            this.status = GoalStatus.COMPLETED;
        }
    }

    public GoalStatus getStatus() {
        return status;
    }

    public void setStatus(GoalStatus status) {
        this.status = status;
        if (status == GoalStatus.COMPLETED && progress < 100) {
            progress = 100;
        }
    }

    public boolean isActive() {
        return status == GoalStatus.ACTIVE;
    }

    public boolean isCompleted() {
        return status == GoalStatus.COMPLETED;
    }

    public boolean isExpired() {
        return endDate != null && endDate.isBefore(LocalDate.now()) && !isCompleted();
    }

    public void updateProgress(int increment) {
        setProgress(progress + increment);
    }

    @Override
    public String toString() {
        return title + " - " + progress + "%";
    }
}
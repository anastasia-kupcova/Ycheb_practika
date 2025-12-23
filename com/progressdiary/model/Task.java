package com.progressdiary.model;

import java.time.LocalDate;

public class Task {
    private int id;
    private String title;
    private String description;
    private Category category;
    private Priority priority;
    private LocalDate dueDate;
    private RepeatType repeatType;
    private TaskStatus status;
    private LocalDate createdDate;
    private LocalDate completedDate;

    public enum Priority {
        LOW("Низкий"),
        MEDIUM("Средний"),
        HIGH("Высокий");

        private final String displayName;

        Priority(String displayName) {
            this.displayName = displayName;
        }

        public String getDisplayName() {
            return displayName;
        }

        public static Priority fromDisplayName(String displayName) {
            for (Priority p : Priority.values()) {
                if (p.displayName.equals(displayName)) {
                    return p;
                }
            }
            return null;
        }
    }

    public enum RepeatType {
        ONCE("Одноразово"),
        DAILY("Ежедневно"),
        WEEKLY("По дням недели"),
        MONTHLY("Ежемесячно");

        private final String displayName;

        RepeatType(String displayName) {
            this.displayName = displayName;
        }

        public String getDisplayName() {
            return displayName;
        }

        public static RepeatType fromDisplayName(String displayName) {
            for (RepeatType r : RepeatType.values()) {
                if (r.displayName.equals(displayName)) {
                    return r;
                }
            }
            return null;
        }
    }

    public enum TaskStatus {
        PENDING("Не выполнено"),
        COMPLETED("Выполнено");

        private final String displayName;

        TaskStatus(String displayName) {
            this.displayName = displayName;
        }

        public String getDisplayName() {
            return displayName;
        }
    }

    public Task() {
        this.status = TaskStatus.PENDING;
        this.createdDate = LocalDate.now();
        this.dueDate = LocalDate.now();
    }

    public Task(String title) {
        this();
        this.title = title;
    }

    public Task(int id, String title, String description, Category category,
                Priority priority, LocalDate dueDate, RepeatType repeatType,
                TaskStatus status, LocalDate createdDate, LocalDate completedDate) {
        this.id = id;
        this.title = title;
        this.description = description;
        this.category = category;
        this.priority = priority;
        this.dueDate = dueDate;
        this.repeatType = repeatType;
        this.status = status;
        this.createdDate = createdDate;
        this.completedDate = completedDate;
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

    public Category getCategory() {
        return category;
    }

    public void setCategory(Category category) {
        this.category = category;
    }

    public Priority getPriority() {
        return priority;
    }

    public void setPriority(Priority priority) {
        this.priority = priority;
    }

    public LocalDate getDueDate() {
        return dueDate;
    }

    public void setDueDate(LocalDate dueDate) {
        this.dueDate = dueDate;
    }

    public RepeatType getRepeatType() {
        return repeatType;
    }

    public void setRepeatType(RepeatType repeatType) {
        this.repeatType = repeatType;
    }

    public TaskStatus getStatus() {
        return status;
    }

    public void setStatus(TaskStatus status) {
        this.status = status;
    }

    public LocalDate getCreatedDate() {
        return createdDate;
    }

    public void setCreatedDate(LocalDate createdDate) {
        this.createdDate = createdDate;
    }

    public LocalDate getCompletedDate() {
        return completedDate;
    }

    public void setCompletedDate(LocalDate completedDate) {
        this.completedDate = completedDate;
    }

    public boolean isCompleted() {
        return status == TaskStatus.COMPLETED;
    }

    public boolean isOverdue() {
        return !isCompleted() && dueDate.isBefore(LocalDate.now());
    }

    @Override
    public String toString() {
        return title + " (" + status.getDisplayName() + ")";
    }
}
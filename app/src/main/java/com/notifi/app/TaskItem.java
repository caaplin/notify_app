package com.notifi.app;

public final class TaskItem {
    public final long id;
    public final String title;
    public final String note;
    public final boolean done;
    public final long createdAt;

    public TaskItem(long id, String title, String note, boolean done, long createdAt) {
        this.id = id;
        this.title = title;
        this.note = note;
        this.done = done;
        this.createdAt = createdAt;
    }
}

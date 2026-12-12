package com.notifi.app;

public final class TaskItem {
    public final long id;
    public final String title;
    public final boolean done;

    public TaskItem(long id, String title, boolean done) {
        this.id = id;
        this.title = title;
        this.done = done;
    }
}

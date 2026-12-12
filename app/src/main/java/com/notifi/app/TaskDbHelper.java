package com.notifi.app;

import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteOpenHelper;

import java.util.ArrayList;
import java.util.List;

public final class TaskDbHelper extends SQLiteOpenHelper {
    private static final String DB_NAME = "notifi.db";
    private static final int DB_VERSION = 1;

    private static final String TABLE = "tasks";
    private static final String COL_ID = "_id";
    private static final String COL_TITLE = "title";
    private static final String COL_NOTE = "note";
    private static final String COL_DONE = "done";
    private static final String COL_CREATED = "created_at";

    private static volatile TaskDbHelper instance;

    public static TaskDbHelper getInstance(Context context) {
        if (instance == null) {
            synchronized (TaskDbHelper.class) {
                if (instance == null) {
                    instance = new TaskDbHelper(context.getApplicationContext());
                }
            }
        }
        return instance;
    }

    private TaskDbHelper(Context context) {
        super(context, DB_NAME, null, DB_VERSION);
    }

    @Override
    public void onCreate(SQLiteDatabase db) {
        db.execSQL(
            "CREATE TABLE " + TABLE + " ("
                + COL_ID + " INTEGER PRIMARY KEY AUTOINCREMENT, "
                + COL_TITLE + " TEXT NOT NULL, "
                + COL_NOTE + " TEXT NOT NULL DEFAULT '', "
                + COL_DONE + " INTEGER NOT NULL DEFAULT 0, "
                + COL_CREATED + " INTEGER NOT NULL)"
        );
    }

    @Override
    public void onUpgrade(SQLiteDatabase db, int oldVersion, int newVersion) {
        db.execSQL("DROP TABLE IF EXISTS " + TABLE);
        onCreate(db);
    }

    public long insertTask(String title, String note) {
        ContentValues cv = new ContentValues();
        cv.put(COL_TITLE, title);
        cv.put(COL_NOTE, note == null ? "" : note);
        cv.put(COL_DONE, 0);
        cv.put(COL_CREATED, System.currentTimeMillis());
        return getWritableDatabase().insert(TABLE, null, cv);
    }

    public void setDone(long id, boolean done) {
        ContentValues cv = new ContentValues();
        cv.put(COL_DONE, done ? 1 : 0);
        getWritableDatabase().update(TABLE, cv, COL_ID + " = ?", new String[]{String.valueOf(id)});
    }

    public void deleteTask(long id) {
        getWritableDatabase().delete(TABLE, COL_ID + " = ?", new String[]{String.valueOf(id)});
    }

    public List<TaskItem> getAllTasks() {
        List<TaskItem> list = new ArrayList<>();
        Cursor c = getReadableDatabase().query(
            TABLE,
            new String[]{COL_ID, COL_TITLE, COL_NOTE, COL_DONE, COL_CREATED},
            null, null, null, null,
            COL_DONE + " ASC, " + COL_CREATED + " DESC"
        );
        try {
            while (c.moveToNext()) {
                list.add(new TaskItem(
                    c.getLong(0),
                    c.getString(1),
                    c.getString(2),
                    c.getInt(3) != 0,
                    c.getLong(4)
                ));
            }
        } finally {
            c.close();
        }
        return list;
    }

    public int getPendingCount() {
        Cursor c = getReadableDatabase().rawQuery(
            "SELECT COUNT(*) FROM " + TABLE + " WHERE " + COL_DONE + " = 0", null
        );
        try {
            return c.moveToFirst() ? c.getInt(0) : 0;
        } finally {
            c.close();
        }
    }

    public String getFirstPendingTitle() {
        Cursor c = getReadableDatabase().query(
            TABLE,
            new String[]{COL_TITLE},
            COL_DONE + " = 0",
            null, null, null,
            COL_CREATED + " DESC",
            "1"
        );
        try {
            return c.moveToFirst() ? c.getString(0) : null;
        } finally {
            c.close();
        }
    }
}

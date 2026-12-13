package com.simple.offlinenotes;

import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteOpenHelper;

import java.util.ArrayList;
import java.util.List;

final class NoteStore extends SQLiteOpenHelper {
    static final class Note {
        final long id;
        final String content;
        final long updatedAt;

        Note(long id, String content, long updatedAt) {
            this.id = id;
            this.content = content;
            this.updatedAt = updatedAt;
        }

        String title() {
            String normalized = content.trim().replaceAll("\\s+", " ");
            int count = Math.min(10, normalized.codePointCount(0, normalized.length()));
            return normalized.substring(0, normalized.offsetByCodePoints(0, count));
        }
    }

    NoteStore(Context context) {
        super(context.getApplicationContext(), "notes.db", null, 1);
    }

    @Override
    public void onCreate(SQLiteDatabase db) {
        db.execSQL("CREATE TABLE notes (" +
                "_id INTEGER PRIMARY KEY AUTOINCREMENT, " +
                "content TEXT NOT NULL, " +
                "updated_at INTEGER NOT NULL)");
    }

    @Override
    public void onUpgrade(SQLiteDatabase db, int oldVersion, int newVersion) {
    }

    List<Note> getAll() {
        List<Note> notes = new ArrayList<>();
        try (Cursor cursor = getReadableDatabase().query(
                "notes",
                new String[]{"_id", "content", "updated_at"},
                null,
                null,
                null,
                null,
                "updated_at DESC, _id DESC")) {
            while (cursor.moveToNext()) {
                notes.add(new Note(cursor.getLong(0), cursor.getString(1), cursor.getLong(2)));
            }
        }
        return notes;
    }

    void insert(String content) {
        insert(content, System.currentTimeMillis());
    }

    void insert(String content, long updatedAt) {
        ContentValues values = new ContentValues();
        values.put("content", content);
        values.put("updated_at", updatedAt);
        getWritableDatabase().insertOrThrow("notes", null, values);
    }

    void update(long id, String content) {
        ContentValues values = new ContentValues();
        values.put("content", content);
        values.put("updated_at", System.currentTimeMillis());
        getWritableDatabase().update("notes", values, "_id = ?", new String[]{String.valueOf(id)});
    }

    void delete(long id) {
        getWritableDatabase().delete("notes", "_id = ?", new String[]{String.valueOf(id)});
    }
}

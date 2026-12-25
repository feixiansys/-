package com.simple.history;

import android.content.Context;
import android.content.SharedPreferences;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;

/** 书籍数据的读取入口，以及阅读偏好（字号、夜间、上次读到哪）的存取。 */
final class Library {

    static final class Book {
        String id;
        String title;
        String author;
        String intro;
    }

    static final class Chapter {
        String title;
        String path;
        int index;
    }

    static final class Section {
        String title;
        final List<Chapter> chapters = new ArrayList<>();
    }

    static final class BookDetail {
        Book book;
        final List<Section> sections = new ArrayList<>();
        final List<Chapter> flat = new ArrayList<>();
    }

    private static List<Book> sBooks;

    private Library() {
    }

    static List<Book> books(Context context) {
        if (sBooks == null) {
            List<Book> list = new ArrayList<>();
            try {
                JSONArray array = new JSONObject(readAsset(context, "books.json")).getJSONArray("books");
                for (int i = 0; i < array.length(); i++) {
                    JSONObject o = array.getJSONObject(i);
                    Book b = new Book();
                    b.id = o.getString("id");
                    b.title = o.getString("title");
                    b.author = o.optString("author");
                    b.intro = o.optString("intro");
                    list.add(b);
                }
            } catch (Exception ignored) {
            }
            sBooks = list;
        }
        return sBooks;
    }

    static BookDetail detail(Context context, String bookId) {
        BookDetail detail = new BookDetail();
        try {
            JSONObject o = new JSONObject(readAsset(context, "books/" + bookId + ".json"));
            Book book = new Book();
            book.id = o.getString("id");
            book.title = o.getString("title");
            book.author = o.optString("author");
            book.intro = o.optString("intro");
            detail.book = book;

            JSONArray sections = o.getJSONArray("sections");
            for (int i = 0; i < sections.length(); i++) {
                JSONObject so = sections.getJSONObject(i);
                Section section = new Section();
                section.title = so.optString("title");
                JSONArray chapters = so.getJSONArray("chapters");
                for (int j = 0; j < chapters.length(); j++) {
                    JSONObject co = chapters.getJSONObject(j);
                    Chapter chapter = new Chapter();
                    chapter.title = co.getString("t");
                    chapter.path = co.getString("p");
                    chapter.index = detail.flat.size();
                    section.chapters.add(chapter);
                    detail.flat.add(chapter);
                }
                if (!section.chapters.isEmpty()) {
                    detail.sections.add(section);
                }
            }
        } catch (Exception ignored) {
        }
        return detail;
    }

    private static String readAsset(Context context, String name) throws Exception {
        try (InputStream in = context.getAssets().open(name)) {
            ByteArrayOutputStream out = new ByteArrayOutputStream();
            byte[] buffer = new byte[8192];
            int n;
            while ((n = in.read(buffer)) > 0) {
                out.write(buffer, 0, n);
            }
            return new String(out.toByteArray(), StandardCharsets.UTF_8);
        }
    }

    static SharedPreferences prefs(Context context) {
        return context.getSharedPreferences("reader", Context.MODE_PRIVATE);
    }

    static int fontSize(Context context) {
        return prefs(context).getInt("font_size", 19);
    }

    static void setFontSize(Context context, int size) {
        prefs(context).edit().putInt("font_size", size).apply();
    }

    static boolean night(Context context) {
        return prefs(context).getBoolean("night", false);
    }

    static void setNight(Context context, boolean night) {
        prefs(context).edit().putBoolean("night", night).apply();
    }
}

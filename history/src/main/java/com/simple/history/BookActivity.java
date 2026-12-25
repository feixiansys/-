package com.simple.history;

import android.app.Activity;
import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.view.ViewGroup;
import android.widget.BaseAdapter;
import android.widget.ListView;
import android.widget.TextView;

import java.util.ArrayList;
import java.util.List;

public class BookActivity extends Activity {

    static final String EXTRA_BOOK = "book_id";

    private static final int TYPE_SECTION = 0;
    private static final int TYPE_CHAPTER = 1;

    private static final class Row {
        String section;
        Library.Chapter chapter;
    }

    private Library.BookDetail detail;
    private final List<Row> rows = new ArrayList<>();
    private ChapterAdapter adapter;
    private View header;
    private TextView barTitle;
    private View barLine;
    private ListView list;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_book);

        String bookId = getIntent().getStringExtra(EXTRA_BOOK);
        detail = Library.detail(this, bookId);

        list = findViewById(R.id.list);
        barTitle = findViewById(R.id.bar_title);
        barLine = findViewById(R.id.bar_line);

        header = getLayoutInflater().inflate(R.layout.item_intro, list, false);
        TextView bookTitle = header.findViewById(R.id.book_title);
        TextView bookAuthor = header.findViewById(R.id.book_author);
        TextView bookIntro = header.findViewById(R.id.book_intro);
        bookTitle.setText(detail.book.title);
        bookAuthor.setText(detail.book.author);
        bookIntro.setText(detail.book.intro);
        list.addHeaderView(header, null, false);

        for (Library.Section section : detail.sections) {
            Row sectionRow = new Row();
            sectionRow.section = section.title;
            rows.add(sectionRow);
            for (Library.Chapter chapter : section.chapters) {
                Row chapterRow = new Row();
                chapterRow.chapter = chapter;
                rows.add(chapterRow);
            }
        }

        adapter = new ChapterAdapter();
        list.setAdapter(adapter);
        list.setOnItemClickListener((parent, view, position, id) -> {
            int index = position - 1;
            if (index < 0 || index >= rows.size()) {
                return;
            }
            Library.Chapter chapter = rows.get(index).chapter;
            if (chapter == null) {
                return;
            }
            startActivity(new Intent(this, ReaderActivity.class)
                    .putExtra(EXTRA_BOOK, detail.book.id)
                    .putExtra(ReaderActivity.EXTRA_INDEX, chapter.index));
        });

        barTitle.setText(detail.book.title);
        findViewById(R.id.btn_back).setOnClickListener(v -> finish());
    }

    @Override
    protected void onResume() {
        super.onResume();
        applyTheme();
    }

    private void applyTheme() {
        findViewById(R.id.root).setBackgroundColor(Palette.bg(this));
        barTitle.setTextColor(Palette.ink(this));
        barLine.setBackgroundColor(Palette.divider(this));
        ((TextView) header.findViewById(R.id.book_title)).setTextColor(Palette.ink(this));
        ((TextView) header.findViewById(R.id.book_author)).setTextColor(Palette.accent(this));
        ((TextView) header.findViewById(R.id.book_intro)).setTextColor(Palette.muted(this));
        Palette.applySystemBars(this, getWindow());
        if (adapter != null) {
            adapter.notifyDataSetChanged();
        }
    }

    private final class ChapterAdapter extends BaseAdapter {

        @Override
        public int getCount() {
            return rows.size();
        }

        @Override
        public Object getItem(int position) {
            return rows.get(position);
        }

        @Override
        public long getItemId(int position) {
            return position;
        }

        @Override
        public int getViewTypeCount() {
            return 2;
        }

        @Override
        public int getItemViewType(int position) {
            return rows.get(position).chapter == null ? TYPE_SECTION : TYPE_CHAPTER;
        }

        @Override
        public boolean isEnabled(int position) {
            return getItemViewType(position) == TYPE_CHAPTER;
        }

        @Override
        public View getView(int position, View convertView, ViewGroup parent) {
            Row row = rows.get(position);
            if (row.chapter == null) {
                View view = convertView;
                if (view == null) {
                    view = getLayoutInflater().inflate(R.layout.item_section, parent, false);
                }
                TextView section = view.findViewById(R.id.section);
                section.setText(row.section);
                section.setTextColor(Palette.accent(BookActivity.this));
                view.findViewById(R.id.line).setBackgroundColor(Palette.divider(BookActivity.this));
                return view;
            }
            View view = convertView;
            if (view == null) {
                view = getLayoutInflater().inflate(R.layout.item_chapter, parent, false);
            }
            TextView name = view.findViewById(R.id.name);
            name.setText(row.chapter.title);
            name.setTextColor(Palette.ink(BookActivity.this));
            return view;
        }
    }
}

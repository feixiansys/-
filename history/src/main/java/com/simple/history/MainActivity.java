package com.simple.history;

import android.app.Activity;
import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.view.ViewGroup;
import android.widget.BaseAdapter;
import android.widget.LinearLayout;
import android.widget.ListView;
import android.widget.TextView;

import java.util.List;
import java.util.Locale;

public class MainActivity extends Activity {

    private LinearLayout root;
    private TextView title;
    private TextView subtitle;
    private View resume;
    private TextView resumeTitle;
    private ListView list;
    private BookAdapter adapter;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        root = findViewById(R.id.root);
        title = findViewById(R.id.title);
        subtitle = findViewById(R.id.subtitle);
        resume = findViewById(R.id.resume);
        resumeTitle = findViewById(R.id.resume_title);
        list = findViewById(R.id.list);

        adapter = new BookAdapter(Library.books(this));
        list.setAdapter(adapter);
        list.setOnItemClickListener((parent, view, position, id) -> {
            Library.Book book = (Library.Book) adapter.getItem(position);
            startActivity(new Intent(this, BookActivity.class).putExtra(BookActivity.EXTRA_BOOK, book.id));
        });
        resume.setOnClickListener(v -> {
            String bookId = Library.prefs(this).getString("last_book", null);
            if (bookId != null) {
                startActivity(new Intent(this, ReaderActivity.class)
                        .putExtra(BookActivity.EXTRA_BOOK, bookId)
                        .putExtra(ReaderActivity.EXTRA_INDEX, Library.prefs(this).getInt("last_index", 0)));
            }
        });
    }

    @Override
    protected void onResume() {
        super.onResume();
        applyTheme();
        bindResume();
    }

    private void bindResume() {
        String label = Library.prefs(this).getString("last_label", null);
        if (label == null) {
            resume.setVisibility(View.GONE);
        } else {
            resume.setVisibility(View.VISIBLE);
            resumeTitle.setText(label);
        }
    }

    private void applyTheme() {
        int bg = Palette.bg(this);
        root.setBackgroundColor(bg);
        title.setTextColor(Palette.accent(this));
        subtitle.setTextColor(Palette.muted(this));
        resumeTitle.setTextColor(Palette.ink(this));
        Palette.applySystemBars(this, getWindow());
        adapter.notifyDataSetChanged();
    }

    private final class BookAdapter extends BaseAdapter {

        private final List<Library.Book> books;

        BookAdapter(List<Library.Book> books) {
            this.books = books;
        }

        @Override
        public int getCount() {
            return books.size();
        }

        @Override
        public Object getItem(int position) {
            return books.get(position);
        }

        @Override
        public long getItemId(int position) {
            return position;
        }

        @Override
        public View getView(int position, View convertView, ViewGroup parent) {
            View view = convertView;
            if (view == null) {
                view = getLayoutInflater().inflate(R.layout.item_book, parent, false);
            }
            Library.Book book = books.get(position);
            TextView no = view.findViewById(R.id.no);
            TextView name = view.findViewById(R.id.name);
            TextView author = view.findViewById(R.id.author);
            no.setText(String.format(Locale.US, "%02d", position + 1));
            no.setTextColor(Palette.accent(MainActivity.this));
            name.setText(book.title);
            name.setTextColor(Palette.ink(MainActivity.this));
            author.setText(book.author);
            author.setTextColor(Palette.muted(MainActivity.this));
            return view;
        }
    }
}

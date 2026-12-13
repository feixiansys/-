package com.simple.offlinenotes;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.Intent;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.ColorDrawable;
import android.net.Uri;
import android.os.Bundle;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.AdapterView;
import android.widget.BaseAdapter;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.ListView;
import android.widget.TextView;
import android.widget.Toast;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Locale;

public final class MainActivity extends Activity {
    private static final int REQUEST_EXPORT = 1;
    private static final int REQUEST_IMPORT = 2;

    private final List<NoteStore.Note> notes = new ArrayList<>();
    private NoteStore store;
    private NotesAdapter adapter;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        store = new NoteStore(this);

        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setBackgroundColor(getColor(R.color.background));
        applySystemBars(root);

        LinearLayout header = new LinearLayout(this);
        header.setOrientation(LinearLayout.HORIZONTAL);
        header.setGravity(Gravity.CENTER_VERTICAL);
        header.setPadding(dp(24), dp(20), dp(10), dp(12));

        TextView heading = new TextView(this);
        heading.setText("笔记");
        heading.setTextSize(30);
        heading.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
        heading.setTextColor(getColor(R.color.text));
        header.addView(heading, new LinearLayout.LayoutParams(
                0, ViewGroup.LayoutParams.WRAP_CONTENT, 1));

        TextView moreButton = new TextView(this);
        moreButton.setText("⋮");
        moreButton.setTextSize(26);
        moreButton.setTextColor(getColor(R.color.secondary_text));
        moreButton.setGravity(Gravity.CENTER);
        moreButton.setContentDescription("导入导出");
        moreButton.setPadding(dp(12), 0, dp(12), 0);
        moreButton.setClickable(true);
        moreButton.setFocusable(true);
        TypedValue ripple = new TypedValue();
        getTheme().resolveAttribute(android.R.attr.selectableItemBackgroundBorderless, ripple, true);
        moreButton.setBackgroundResource(ripple.resourceId);
        moreButton.setOnClickListener(view -> showDataMenu());
        header.addView(moreButton, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        root.addView(header, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        FrameLayout body = new FrameLayout(this);
        root.addView(body, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, 0, 1));

        ListView listView = new ListView(this);
        listView.setBackgroundColor(Color.TRANSPARENT);
        listView.setDivider(new ColorDrawable(getColor(R.color.divider)));
        listView.setDividerHeight(dp(1));
        listView.setClipToPadding(false);
        adapter = new NotesAdapter();
        listView.setAdapter(adapter);
        listView.setOnItemClickListener((parent, view, position, id) -> openReader(notes.get(position)));
        listView.setOnItemLongClickListener((parent, view, position, id) -> {
            showNoteActions(notes.get(position));
            return true;
        });

        TextView emptyView = new TextView(this);
        emptyView.setText("还没有笔记\n长按文章可修改或删除");
        emptyView.setTextSize(16);
        emptyView.setTextColor(getColor(R.color.secondary_text));
        emptyView.setGravity(Gravity.CENTER);
        emptyView.setLineSpacing(0, 1.4f);

        body.addView(listView, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
        body.addView(emptyView, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
        listView.setEmptyView(emptyView);

        TextView addButton = new TextView(this);
        addButton.setText("+");
        addButton.setTextSize(38);
        addButton.setTextColor(getColor(R.color.on_accent));
        addButton.setGravity(Gravity.CENTER);
        addButton.setContentDescription("新增笔记");
        addButton.setBackgroundResource(R.drawable.add_button_background);
        addButton.setElevation(dp(6));
        addButton.setClickable(true);
        addButton.setFocusable(true);
        addButton.setOnClickListener(view -> openEditor(null));
        LinearLayout.LayoutParams addParams = new LinearLayout.LayoutParams(dp(64), dp(64));
        addParams.gravity = Gravity.CENTER_HORIZONTAL;
        addParams.topMargin = dp(12);
        addParams.bottomMargin = dp(20);
        root.addView(addButton, addParams);

        setContentView(root);
    }

    @Override
    protected void onResume() {
        super.onResume();
        reloadNotes();
    }

    @Override
    protected void onDestroy() {
        store.close();
        super.onDestroy();
    }

    private void showNoteActions(NoteStore.Note note) {
        new AlertDialog.Builder(this)
                .setTitle(note.title())
                .setItems(new String[]{"修改", "删除"}, (dialog, which) -> {
                    if (which == 0) {
                        openEditor(note);
                    } else {
                        confirmDelete(note);
                    }
                })
                .show();
    }

    private void confirmDelete(NoteStore.Note note) {
        new AlertDialog.Builder(this)
                .setTitle("删除这篇笔记？")
                .setMessage("删除后无法恢复。")
                .setNegativeButton("取消", null)
                .setPositiveButton("删除", (dialog, which) -> {
                    store.delete(note.id);
                    reloadNotes();
                })
                .show();
    }

    private void reloadNotes() {
        notes.clear();
        notes.addAll(store.getAll());
        adapter.notifyDataSetChanged();
    }

    private void showDataMenu() {
        new AlertDialog.Builder(this)
                .setTitle("数据")
                .setItems(new String[]{"导出数据", "导入数据"}, (dialog, which) -> {
                    if (which == 0) {
                        startExport();
                    } else {
                        startImport();
                    }
                })
                .show();
    }

    private void startExport() {
        String name = "笔记备份-" +
                new SimpleDateFormat("yyyyMMdd-HHmm", Locale.getDefault()).format(new Date()) +
                ".json";
        Intent intent = new Intent(Intent.ACTION_CREATE_DOCUMENT);
        intent.addCategory(Intent.CATEGORY_OPENABLE);
        intent.setType("application/json");
        intent.putExtra(Intent.EXTRA_TITLE, name);
        startActivityForResult(intent, REQUEST_EXPORT);
    }

    private void startImport() {
        Intent intent = new Intent(Intent.ACTION_OPEN_DOCUMENT);
        intent.addCategory(Intent.CATEGORY_OPENABLE);
        intent.setType("*/*");
        startActivityForResult(intent, REQUEST_IMPORT);
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (resultCode != RESULT_OK || data == null || data.getData() == null) {
            return;
        }
        Uri uri = data.getData();
        if (requestCode == REQUEST_EXPORT) {
            exportTo(uri);
        } else if (requestCode == REQUEST_IMPORT) {
            importFrom(uri);
        }
    }

    private void exportTo(Uri uri) {
        List<NoteStore.Note> all = store.getAll();
        try {
            JSONArray array = new JSONArray();
            for (NoteStore.Note note : all) {
                JSONObject item = new JSONObject();
                item.put("content", note.content);
                item.put("updated_at", note.updatedAt);
                array.put(item);
            }
            JSONObject root = new JSONObject();
            root.put("version", 1);
            root.put("notes", array);

            try (OutputStream out = getContentResolver().openOutputStream(uri, "wt")) {
                if (out == null) {
                    throw new IllegalStateException("无法写入");
                }
                out.write(root.toString(2).getBytes(StandardCharsets.UTF_8));
            }
            Toast.makeText(this, "已导出 " + all.size() + " 条笔记", Toast.LENGTH_LONG).show();
        } catch (Exception e) {
            Toast.makeText(this, "导出失败，请换个位置再试", Toast.LENGTH_LONG).show();
        }
    }

    private void importFrom(Uri uri) {
        try (InputStream in = getContentResolver().openInputStream(uri)) {
            if (in == null) {
                throw new IllegalStateException("无法读取");
            }
            ByteArrayOutputStream buffer = new ByteArrayOutputStream();
            byte[] chunk = new byte[8192];
            int read;
            while ((read = in.read(chunk)) != -1) {
                buffer.write(chunk, 0, read);
            }
            JSONObject root = new JSONObject(new String(buffer.toByteArray(), StandardCharsets.UTF_8));
            JSONArray array = root.getJSONArray("notes");
            int count = 0;
            for (int i = 0; i < array.length(); i++) {
                JSONObject item = array.optJSONObject(i);
                if (item == null) {
                    continue;
                }
                String content = item.optString("content", "").trim();
                if (content.isEmpty()) {
                    continue;
                }
                store.insert(content, item.optLong("updated_at", System.currentTimeMillis()));
                count++;
            }
            reloadNotes();
            Toast.makeText(this, "已导入 " + count + " 条笔记", Toast.LENGTH_LONG).show();
        } catch (Exception e) {
            Toast.makeText(this, "导入失败，请确认选择了备份文件", Toast.LENGTH_LONG).show();
        }
    }

    private void openReader(NoteStore.Note note) {
        Intent intent = new Intent(this, ReadActivity.class);
        intent.putExtra(ReadActivity.EXTRA_NOTE_ID, note.id);
        intent.putExtra(ReadActivity.EXTRA_NOTE_CONTENT, note.content);
        intent.putExtra(ReadActivity.EXTRA_NOTE_TIME, note.updatedAt);
        startActivity(intent);
    }

    private void openEditor(NoteStore.Note note) {
        Intent intent = new Intent(this, EditorActivity.class);
        if (note != null) {
            intent.putExtra(EditorActivity.EXTRA_NOTE_ID, note.id);
            intent.putExtra(EditorActivity.EXTRA_NOTE_CONTENT, note.content);
        }
        startActivity(intent);
    }

    private void applySystemBars(View view) {
        view.setOnApplyWindowInsetsListener((v, insets) -> {
            v.setPadding(
                    insets.getSystemWindowInsetLeft(),
                    insets.getSystemWindowInsetTop(),
                    insets.getSystemWindowInsetRight(),
                    insets.getSystemWindowInsetBottom());
            return insets;
        });
    }

    private int dp(int value) {
        return Math.round(value * getResources().getDisplayMetrics().density);
    }

    private final class NotesAdapter extends BaseAdapter {
        private final SimpleDateFormat dateFormat =
                new SimpleDateFormat("yyyy年M月d日 HH:mm", Locale.getDefault());

        @Override
        public int getCount() {
            return notes.size();
        }

        @Override
        public NoteStore.Note getItem(int position) {
            return notes.get(position);
        }

        @Override
        public long getItemId(int position) {
            return notes.get(position).id;
        }

        @Override
        public boolean hasStableIds() {
            return true;
        }

        @Override
        public View getView(int position, View convertView, ViewGroup parent) {
            ViewHolder holder;
            if (convertView == null) {
                LinearLayout row = new LinearLayout(MainActivity.this);
                row.setOrientation(LinearLayout.VERTICAL);
                row.setGravity(Gravity.CENTER_VERTICAL);
                row.setMinimumHeight(dp(80));
                row.setPadding(dp(20), dp(14), dp(20), dp(14));

                TextView title = new TextView(MainActivity.this);
                title.setTextSize(18);
                title.setTextColor(getColor(R.color.text));
                title.setSingleLine(true);
                title.setEllipsize(android.text.TextUtils.TruncateAt.END);
                title.setIncludeFontPadding(false);
                row.addView(title, new LinearLayout.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

                TextView time = new TextView(MainActivity.this);
                time.setTextSize(13);
                time.setTextColor(getColor(R.color.secondary_text));
                time.setIncludeFontPadding(false);
                LinearLayout.LayoutParams timeParams = new LinearLayout.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
                timeParams.topMargin = dp(8);
                row.addView(time, timeParams);

                holder = new ViewHolder(title, time);
                row.setTag(holder);
                convertView = row;
            } else {
                holder = (ViewHolder) convertView.getTag();
            }

            NoteStore.Note note = getItem(position);
            holder.title.setText(note.title());
            holder.time.setText(dateFormat.format(new Date(note.updatedAt)));
            return convertView;
        }
    }

    private static final class ViewHolder {
        final TextView title;
        final TextView time;

        ViewHolder(TextView title, TextView time) {
            this.title = title;
            this.time = time;
        }
    }
}

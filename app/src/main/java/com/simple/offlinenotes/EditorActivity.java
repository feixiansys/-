package com.simple.offlinenotes;

import android.app.Activity;
import android.graphics.Typeface;
import android.os.Bundle;
import android.text.InputType;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.view.WindowManager;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

public final class EditorActivity extends Activity {
    static final String EXTRA_NOTE_ID = "note_id";
    static final String EXTRA_NOTE_CONTENT = "note_content";

    private NoteStore store;
    private EditText editor;
    private long noteId;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        store = new NoteStore(this);
        noteId = getIntent().getLongExtra(EXTRA_NOTE_ID, -1);

        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setBackgroundColor(getColor(R.color.background));
        root.setOnApplyWindowInsetsListener((v, insets) -> {
            v.setPadding(
                    insets.getSystemWindowInsetLeft(),
                    insets.getSystemWindowInsetTop(),
                    insets.getSystemWindowInsetRight(),
                    insets.getSystemWindowInsetBottom());
            return insets;
        });

        LinearLayout toolbar = new LinearLayout(this);
        toolbar.setOrientation(LinearLayout.HORIZONTAL);
        toolbar.setGravity(Gravity.CENTER_VERTICAL);
        toolbar.setPadding(dp(8), 0, dp(8), 0);
        root.addView(toolbar, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, dp(64)));

        Button cancel = toolbarButton("取消", false);
        cancel.setOnClickListener(view -> finish());
        toolbar.addView(cancel);

        TextView heading = new TextView(this);
        heading.setText(noteId == -1 ? "新笔记" : "修改笔记");
        heading.setTextSize(18);
        heading.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
        heading.setTextColor(getColor(R.color.text));
        heading.setGravity(Gravity.CENTER);
        toolbar.addView(heading, new LinearLayout.LayoutParams(0,
                ViewGroup.LayoutParams.WRAP_CONTENT, 1));

        Button save = toolbarButton("保存", true);
        save.setOnClickListener(view -> saveNote());
        toolbar.addView(save);

        editor = new EditText(this);
        editor.setTextSize(19);
        editor.setTextColor(getColor(R.color.text));
        editor.setHintTextColor(getColor(R.color.secondary_text));
        editor.setHint("写点什么…");
        editor.setGravity(Gravity.TOP | Gravity.START);
        editor.setBackground(null);
        editor.setPadding(dp(24), dp(16), dp(24), dp(24));
        editor.setLineSpacing(0, 1.25f);
        editor.setInputType(InputType.TYPE_CLASS_TEXT |
                InputType.TYPE_TEXT_FLAG_MULTI_LINE |
                InputType.TYPE_TEXT_FLAG_CAP_SENTENCES);
        editor.setVerticalScrollBarEnabled(true);
        editor.setText(getIntent().getStringExtra(EXTRA_NOTE_CONTENT));
        editor.setSelection(editor.getText().length());
        root.addView(editor, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, 0, 1));

        setContentView(root);
        editor.requestFocus();
        getWindow().setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_STATE_VISIBLE);
    }

    @Override
    protected void onDestroy() {
        store.close();
        super.onDestroy();
    }

    private Button toolbarButton(String text, boolean emphasized) {
        Button button = new Button(this);
        button.setText(text);
        button.setTextSize(16);
        button.setAllCaps(false);
        button.setTextColor(getColor(emphasized ? R.color.accent : R.color.secondary_text));
        TypedValue value = new TypedValue();
        getTheme().resolveAttribute(android.R.attr.selectableItemBackgroundBorderless, value, true);
        button.setBackgroundResource(value.resourceId);
        return button;
    }

    private void saveNote() {
        String content = editor.getText().toString().trim();
        if (content.isEmpty()) {
            Toast.makeText(this, "写点内容再保存", Toast.LENGTH_SHORT).show();
            return;
        }
        if (noteId == -1) {
            store.insert(content);
        } else {
            store.update(noteId, content);
        }
        finish();
    }

    private int dp(int value) {
        return Math.round(value * getResources().getDisplayMetrics().density);
    }
}

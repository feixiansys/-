package com.simple.offlinenotes;

import android.app.Activity;
import android.content.Intent;
import android.graphics.Typeface;
import android.os.Bundle;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

public final class ReadActivity extends Activity {
    static final String EXTRA_NOTE_ID = "note_id";
    static final String EXTRA_NOTE_CONTENT = "note_content";
    static final String EXTRA_NOTE_TIME = "note_time";

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        long noteId = getIntent().getLongExtra(EXTRA_NOTE_ID, -1);
        String content = getIntent().getStringExtra(EXTRA_NOTE_CONTENT);
        if (content == null) {
            content = "";
        }
        long updatedAt = getIntent().getLongExtra(EXTRA_NOTE_TIME, System.currentTimeMillis());
        final String noteContent = content;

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

        Button back = toolbarButton("←", false);
        back.setContentDescription("返回");
        back.setOnClickListener(view -> finish());
        toolbar.addView(back);

        TextView spacer = new TextView(this);
        toolbar.addView(spacer, new LinearLayout.LayoutParams(0,
                ViewGroup.LayoutParams.WRAP_CONTENT, 1));

        Button edit = toolbarButton("修改", true);
        edit.setOnClickListener(view -> {
            Intent intent = new Intent(this, EditorActivity.class);
            intent.putExtra(EditorActivity.EXTRA_NOTE_ID, noteId);
            intent.putExtra(EditorActivity.EXTRA_NOTE_CONTENT, noteContent);
            startActivity(intent);
            finish();
        });
        toolbar.addView(edit);

        ScrollView scrollView = new ScrollView(this);
        scrollView.setFillViewport(true);

        LinearLayout contentBox = new LinearLayout(this);
        contentBox.setOrientation(LinearLayout.VERTICAL);
        contentBox.setPadding(dp(24), dp(8), dp(24), dp(32));

        TextView body = new TextView(this);
        body.setText(noteContent);
        body.setTextSize(19);
        body.setTextColor(getColor(R.color.text));
        body.setLineSpacing(0, 1.3f);
        body.setTextIsSelectable(true);
        contentBox.addView(body, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        TextView time = new TextView(this);
        time.setText(new SimpleDateFormat("yyyy年M月d日 HH:mm", Locale.getDefault())
                .format(new Date(updatedAt)));
        time.setTextSize(13);
        time.setTextColor(getColor(R.color.secondary_text));
        LinearLayout.LayoutParams timeParams = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        timeParams.topMargin = dp(24);
        contentBox.addView(time, timeParams);

        scrollView.addView(contentBox, new ViewGroup.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        root.addView(scrollView, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, 0, 1));

        setContentView(root);
    }

    private Button toolbarButton(String text, boolean emphasized) {
        Button button = new Button(this);
        button.setText(text);
        button.setTextSize(emphasized ? 16 : 20);
        button.setAllCaps(false);
        button.setTextColor(getColor(emphasized ? R.color.accent : R.color.secondary_text));
        TypedValue value = new TypedValue();
        getTheme().resolveAttribute(android.R.attr.selectableItemBackgroundBorderless, value, true);
        button.setBackgroundResource(value.resourceId);
        return button;
    }

    private int dp(int value) {
        return Math.round(value * getResources().getDisplayMetrics().density);
    }
}

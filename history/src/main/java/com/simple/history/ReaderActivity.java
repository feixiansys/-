package com.simple.history;

import android.app.Activity;
import android.os.Bundle;
import android.view.View;
import android.webkit.JavascriptInterface;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import android.widget.TextView;
import android.widget.Toast;

public class ReaderActivity extends Activity {

    static final String EXTRA_INDEX = "chapter_index";

    private static final int MIN_FONT = 15;
    private static final int MAX_FONT = 30;

    private WebView web;
    private TextView title;
    private TextView btnPrev;
    private TextView btnNext;
    private TextView btnNight;
    private View barLine;
    private View bottomLine;

    private Library.BookDetail detail;
    private String bookId;
    private int index;
    private volatile int loadedIndex;
    private boolean pendingRestore = true;
    private boolean night;
    private int fontSize;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_reader);

        bookId = getIntent().getStringExtra(BookActivity.EXTRA_BOOK);
        index = Math.max(0, getIntent().getIntExtra(EXTRA_INDEX, 0));
        detail = Library.detail(this, bookId);
        if (detail.flat.isEmpty()) {
            finish();
            return;
        }
        night = Library.night(this);
        fontSize = Library.fontSize(this);

        web = findViewById(R.id.web);
        title = findViewById(R.id.title);
        btnPrev = findViewById(R.id.btn_prev);
        btnNext = findViewById(R.id.btn_next);
        btnNight = findViewById(R.id.btn_night);
        barLine = findViewById(R.id.bar_line);
        bottomLine = findViewById(R.id.bottom_line);

        WebSettings settings = web.getSettings();
        settings.setJavaScriptEnabled(true);
        settings.setAllowFileAccess(true);
        settings.setAllowContentAccess(false);
        settings.setBlockNetworkLoads(true);
        settings.setSupportZoom(false);
        settings.setDefaultTextEncodingName("utf-8");
        web.addJavascriptInterface(new Bridge(), "Android");
        web.setWebViewClient(new WebViewClient() {
            @Override
            public void onPageFinished(WebView view, String url) {
                int pos = pendingRestore ? Library.prefs(ReaderActivity.this).getInt(posKey(loadedIndex), 0) : 0;
                pendingRestore = false;
                view.evaluateJavascript("__apply(" + fontSize + "," + night + ");__goto(" + pos + ");", null);
            }
        });

        findViewById(R.id.btn_back).setOnClickListener(v -> finish());
        findViewById(R.id.btn_toc).setOnClickListener(v -> finish());
        findViewById(R.id.btn_smaller).setOnClickListener(v -> changeFont(-1));
        findViewById(R.id.btn_bigger).setOnClickListener(v -> changeFont(1));
        btnNight.setOnClickListener(v -> toggleNight());
        btnPrev.setOnClickListener(v -> open(index - 1));
        btnNext.setOnClickListener(v -> open(index + 1));

        applyTheme();
        open(index);
    }

    private String posKey(int chapterIndex) {
        return "pos_" + bookId + "_" + chapterIndex;
    }

    private void open(int target) {
        if (target < 0) {
            Toast.makeText(this, "已经是第一章了", Toast.LENGTH_SHORT).show();
            return;
        }
        if (target >= detail.flat.size()) {
            Toast.makeText(this, "已经是最后一章了", Toast.LENGTH_SHORT).show();
            return;
        }
        index = target;
        loadedIndex = target;
        pendingRestore = true;

        Library.Chapter chapter = detail.flat.get(target);
        title.setText(detail.book.title + " · " + chapter.title);
        btnPrev.setAlpha(target > 0 ? 1f : 0.35f);
        btnNext.setAlpha(target < detail.flat.size() - 1 ? 1f : 0.35f);

        Library.prefs(this).edit()
                .putString("last_book", bookId)
                .putInt("last_index", target)
                .putString("last_label", detail.book.title + " · " + chapter.title)
                .apply();

        web.setBackgroundColor(Palette.bg(this));
        web.loadUrl("file:///android_asset/" + chapter.path);
    }

    private void changeFont(int delta) {
        int size = Math.min(MAX_FONT, Math.max(MIN_FONT, fontSize + delta));
        if (size == fontSize) {
            return;
        }
        fontSize = size;
        Library.setFontSize(this, size);
        web.evaluateJavascript("__apply(" + fontSize + "," + night + ");", null);
    }

    private void toggleNight() {
        night = !night;
        Library.setNight(this, night);
        applyTheme();
        web.evaluateJavascript("__apply(" + fontSize + "," + night + ");", null);
    }

    private void applyTheme() {
        int bg = Palette.bg(this);
        findViewById(R.id.root).setBackgroundColor(bg);
        title.setTextColor(Palette.ink(this));
        btnPrev.setTextColor(Palette.ink(this));
        btnNext.setTextColor(Palette.ink(this));
        btnNight.setTextColor(Palette.muted(this));
        btnNight.setText(night ? "日" : "夜");
        ((TextView) findViewById(R.id.btn_toc)).setTextColor(Palette.accent(this));
        ((TextView) findViewById(R.id.btn_smaller)).setTextColor(Palette.muted(this));
        ((TextView) findViewById(R.id.btn_bigger)).setTextColor(Palette.muted(this));
        barLine.setBackgroundColor(Palette.divider(this));
        bottomLine.setBackgroundColor(Palette.divider(this));
        web.setBackgroundColor(bg);
        Palette.applySystemBars(this, getWindow());
    }

    private final class Bridge {
        @JavascriptInterface
        public void onScroll(final int position) {
            // JS 回调在后台线程，切到主线程再读 WebView 状态，避免旧页面迟到的上报写错章节
            runOnUiThread(() -> {
                int current = loadedIndex;
                if (current < 0 || current >= detail.flat.size()) {
                    return;
                }
                String url = web.getUrl();
                if (url == null || !url.endsWith(detail.flat.get(current).path)) {
                    return;
                }
                Library.prefs(ReaderActivity.this).edit()
                        .putInt(posKey(current), position)
                        .apply();
            });
        }
    }
}

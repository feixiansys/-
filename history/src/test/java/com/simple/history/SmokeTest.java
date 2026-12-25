package com.simple.history;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

import android.app.Activity;
import android.content.Intent;
import android.widget.ListView;
import android.widget.TextView;

import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.annotation.Config;

/** 冒烟测试：三个界面能启动、书目数量正确、章节导航可用。 */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34)
public class SmokeTest {

    @Before
    public void resetPrefs() {
        RuntimeEnvironment.getApplication()
                .getSharedPreferences("reader", 0)
                .edit().clear().commit();
    }

    @Test
    public void mainListsTwentyFourBooks() {
        MainActivity activity = Robolectric.buildActivity(MainActivity.class).setup().get();
        ListView list = activity.findViewById(R.id.list);
        assertNotNull(list);
        assertEquals(24, list.getAdapter().getCount());
        assertEquals("史记", ((Library.Book) list.getAdapter().getItem(0)).title);
        assertEquals("明史", ((Library.Book) list.getAdapter().getItem(23)).title);
    }

    @Test
    public void bookDetailMatchesManifest() {
        Library.BookDetail detail = Library.detail(RuntimeEnvironment.getApplication(), "b20");
        assertEquals("宋史", detail.book.title);
        assertEquals(496, detail.flat.size());
        assertTrue(detail.sections.size() > 0);
        assertEquals(0, detail.flat.get(0).index);
        assertTrue(detail.flat.get(0).path.startsWith("p/b20/"));
    }

    @Test
    public void bookScreenShowsSectionsAndChapters() {
        Intent intent = new Intent(RuntimeEnvironment.getApplication(), BookActivity.class)
                .putExtra(BookActivity.EXTRA_BOOK, "b01");
        BookActivity activity = Robolectric.buildActivity(BookActivity.class, intent).setup().get();
        ListView list = activity.findViewById(R.id.list);
        // 1 个简介头 + 130 章 + 5 个小节标题
        assertEquals(1 + 130 + 5, list.getAdapter().getCount());
    }

    @Test
    public void readerOpensChapterAndKeepsLastRead() {
        Intent intent = new Intent(RuntimeEnvironment.getApplication(), ReaderActivity.class)
                .putExtra(BookActivity.EXTRA_BOOK, "b01")
                .putExtra(ReaderActivity.EXTRA_INDEX, 3);
        ReaderActivity activity = Robolectric.buildActivity(ReaderActivity.class, intent).setup().get();
        TextView title = activity.findViewById(R.id.title);
        assertEquals("史记 · 第四章-周本纪", title.getText().toString());
        assertEquals("b01", Library.prefs(activity).getString("last_book", null));
        assertEquals(3, Library.prefs(activity).getInt("last_index", -1));
    }

    @Test
    public void readerFirstChapterDisablesPrev() {
        Intent intent = new Intent(RuntimeEnvironment.getApplication(), ReaderActivity.class)
                .putExtra(BookActivity.EXTRA_BOOK, "b01")
                .putExtra(ReaderActivity.EXTRA_INDEX, 0);
        Activity activity = Robolectric.buildActivity(ReaderActivity.class, intent).setup().get();
        assertEquals(0.35f, activity.findViewById(R.id.btn_prev).getAlpha(), 0.01f);
    }

    @Test
    public void readerNavigationNightAndFontWork() {
        Intent intent = new Intent(RuntimeEnvironment.getApplication(), ReaderActivity.class)
                .putExtra(BookActivity.EXTRA_BOOK, "b01")
                .putExtra(ReaderActivity.EXTRA_INDEX, 0);
        ReaderActivity activity = Robolectric.buildActivity(ReaderActivity.class, intent).setup().get();
        TextView title = activity.findViewById(R.id.title);

        activity.findViewById(R.id.btn_next).performClick();
        assertEquals("史记 · 第二章-夏本纪", title.getText().toString());

        TextView night = activity.findViewById(R.id.btn_night);
        night.performClick();
        assertTrue(Library.night(activity));
        assertEquals("日", night.getText().toString());

        activity.findViewById(R.id.btn_bigger).performClick();
        assertEquals(20, Library.fontSize(activity));
    }
}

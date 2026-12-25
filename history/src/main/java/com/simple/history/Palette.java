package com.simple.history;

import android.content.Context;
import android.view.View;
import android.view.Window;

/** 简单的日间/夜间配色，避免引入 AndroidX。 */
final class Palette {

    private Palette() {
    }

    static int bg(Context c) {
        return c.getColor(Library.night(c) ? R.color.night_bg : R.color.paper);
    }

    static int ink(Context c) {
        return c.getColor(Library.night(c) ? R.color.night_ink : R.color.ink);
    }

    static int muted(Context c) {
        return c.getColor(Library.night(c) ? R.color.night_ink_muted : R.color.ink_muted);
    }

    static int divider(Context c) {
        return c.getColor(Library.night(c) ? R.color.night_divider : R.color.divider);
    }

    static int accent(Context c) {
        return c.getColor(Library.night(c) ? R.color.night_accent : R.color.accent);
    }

    /** 状态栏/导航栏跟随阅读配色。 */
    static void applySystemBars(Context c, Window window) {
        boolean night = Library.night(c);
        window.setStatusBarColor(bg(c));
        window.setNavigationBarColor(bg(c));
        int flags = window.getDecorView().getSystemUiVisibility();
        if (night) {
            flags &= ~View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR;
            flags &= ~View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR;
        } else {
            flags |= View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR;
            flags |= View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR;
        }
        window.getDecorView().setSystemUiVisibility(flags);
    }
}

package com.gathin.tvhome;

import android.os.Handler;
import android.os.Looper;
import android.os.Process;

/**
 * The screensaver and the NAS page run in a process of their own (AndroidManifest.xml). Showing a web page loads a
 * browser engine that stays in memory, about 65 MB, for as long as its process lives; the launcher's never ends,
 * because the Home service is in it. This one ends as soon as nobody uses it.
 */
final class PageProcess {
    private PageProcess() {}

    /** Long enough for Android to finish closing the window. */
    private static final long END_AFTER_MS = 2_000L;
    private static final Handler HANDLER = new Handler(Looper.getMainLooper());
    private static final Runnable END = () -> Process.killProcess(Process.myPid());
    private static int users;

    /** From onCreate. */
    static void enter() {
        users++;
        HANDLER.removeCallbacks(END);
    }

    /** From onDestroy. */
    static void leave() {
        if (--users == 0) HANDLER.postDelayed(END, END_AFTER_MS);
    }
}

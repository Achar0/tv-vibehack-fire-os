package com.gathin.tvhome;

import android.content.Context;
import android.content.pm.ApplicationInfo;
import android.os.Handler;
import android.os.Looper;
import android.view.View;
import android.view.ViewGroup;
import android.webkit.RenderProcessGoneDetail;
import android.webkit.WebResourceError;
import android.webkit.WebResourceRequest;
import android.webkit.WebResourceResponse;
import android.webkit.WebView;
import android.webkit.WebViewClient;

/**
 * The NAS page (config.xml, nas_page_url), laid over a clock. It is visible only once it has loaded. When the NAS
 * can't be reached, or Android takes the page's process away to free memory, the clock is what's left on screen and
 * the page is tried again after {@code retryMs}. All calls on the main thread.
 */
final class NasPage {

    interface Listener {
        /** The page now covers the clock, or the clock is back. */
        void onPageShown(boolean shown);
    }

    private static final long LOAD_TIMEOUT_MS = 10_000L;

    private final Context context;
    private final ViewGroup parent;
    private final long retryMs;
    private final Listener listener;
    private final Handler handler = new Handler(Looper.getMainLooper());
    private final Runnable retry = this::open;
    private final Runnable giveUp = this::failed;
    private WebView web;
    private boolean shown;

    NasPage(Context context, ViewGroup parent, long retryMs, Listener listener) {
        this.context = context;
        this.parent = parent;
        this.retryMs = retryMs;
        this.listener = listener;
    }

    /** False when config.xml names no page: only the clock is used then. */
    static boolean isConfigured(Context context) {
        return !context.getString(R.string.nas_page_url).isEmpty();
    }

    void open() {
        if (web != null || !isConfigured(context)) return;
        try {
            web = new WebView(context);
        } catch (RuntimeException e) {   // the TV's WebView is missing, or being updated right now
            handler.postDelayed(retry, retryMs);
            return;
        }
        // Debug builds only: the page can be inspected from a computer (chrome://inspect over ADB)
        boolean debug = (context.getApplicationInfo().flags & ApplicationInfo.FLAG_DEBUGGABLE) != 0;
        if (debug) WebView.setWebContentsDebuggingEnabled(true);
        web.getSettings().setJavaScriptEnabled(true);
        web.setBackgroundColor(0xFF000000);
        web.setFocusable(false);
        web.setVisibility(View.INVISIBLE);
        web.setWebViewClient(new WebViewClient() {
            @Override
            public void onPageFinished(WebView view, String url) {
                if (view != web) return;   // already given up
                handler.removeCallbacks(giveUp);
                view.setVisibility(View.VISIBLE);
                if (shown) return;   // the page reloaded itself
                shown = true;
                listener.onPageShown(true);
            }

            @Override
            public void onReceivedError(WebView view, WebResourceRequest request, WebResourceError error) {
                if (view == web && request.isForMainFrame()) failed();
            }

            @Override
            public void onReceivedHttpError(WebView view, WebResourceRequest request, WebResourceResponse response) {
                if (view == web && request.isForMainFrame()) failed();
            }

            /** Without this answer Android ends the whole app: the launcher, and the service that brings Home back. */
            @Override
            public boolean onRenderProcessGone(WebView view, RenderProcessGoneDetail detail) {
                if (view == web) failed();
                return true;
            }
        });
        parent.addView(web, new ViewGroup.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
        web.loadUrl(context.getString(R.string.nas_page_url));
        handler.postDelayed(giveUp, LOAD_TIMEOUT_MS);
    }

    /** Closes the page for good, without a word to the listener: its window may already be gone. */
    void close() {
        handler.removeCallbacks(retry);
        remove();
    }

    /** Back to the clock, and another try later. */
    private void failed() {
        boolean wasShown = shown;
        remove();
        if (wasShown) listener.onPageShown(false);
        handler.postDelayed(retry, retryMs);
    }

    private void remove() {
        handler.removeCallbacks(giveUp);
        shown = false;
        if (web == null) return;
        WebView old = web;
        web = null;
        parent.removeView(old);
        old.destroy();
    }
}

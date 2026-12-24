package com.gathin.tvhome;

import android.app.Activity;
import android.content.Context;
import android.content.Intent;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.os.SystemClock;
import android.view.Gravity;
import android.view.KeyEvent;
import android.view.View;
import android.view.ViewGroup;
import android.view.WindowManager;
import android.widget.FrameLayout;

/**
 * The NAS page, opened by the schedule or by Back on Home. Any remote key leaves it and cancels the automatic
 * standby; if nobody touches the remote, the TV goes back to standby. While the NAS or the Wi-Fi isn't reachable
 * (the stick has only just woken up) it shows the clock and keeps retrying.
 */
public class TvPageActivity extends Activity {

    private static final long STANDBY_AFTER_MS = 90 * 60_000L;
    private static final long RETRY_MS = 30_000L;
    /** When the alarm that opened the page fired; missing when you opened it with Back. */
    private static final String EXTRA_FIRED_AT = "fired_at";

    private final Handler handler = new Handler(Looper.getMainLooper());
    private final Runnable standby = () -> {
        finish();
        sendBroadcast(new Intent(this, WakeReceiver.class).setAction(WakeReceiver.ACTION_STANDBY));
    };
    private NasPage page;

    /** The page as the scheduled alarm opens it. */
    static Intent scheduled(Context context) {
        return new Intent(context, TvPageActivity.class).putExtra(EXTRA_FIRED_AT, WakeSchedule.firedAt())
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
    }

    @Override
    protected void attachBaseContext(Context base) {
        super.attachBaseContext(LauncherLocale.wrap(base));
    }

    @Override
    protected void onCreate(Bundle saved) {
        super.onCreate(saved);
        PageProcess.enter();
        getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
        setTurnScreenOn(true);

        setContentView(R.layout.dream_clock);   // the clock, visible whenever the page isn't
        View clock = findViewById(R.id.dreamContent);
        FrameLayout.LayoutParams centred = new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT, Gravity.CENTER);
        clock.setLayoutParams(centred);

        page = new NasPage(this, (ViewGroup) clock.getParent(), RETRY_MS, shown -> { });
        page.open();
        handler.postDelayed(standby, STANDBY_AFTER_MS);
    }

    @Override
    public boolean dispatchKeyEvent(KeyEvent event) {
        finish();
        return true;
    }

    /** Fire OS's Home key never reaches apps, so leaving by Home is seen here. */
    @Override
    protected void onStop() {
        super.onStop();
        long firedAt = getIntent().getLongExtra(EXTRA_FIRED_AT, WakeSchedule.NEVER);
        // Waking up covers the page for a moment: that isn't you leaving it
        if (!WakeSchedule.pageWanted(firedAt, SystemClock.elapsedRealtime())) finish();
    }

    @Override
    protected void onDestroy() {
        handler.removeCallbacksAndMessages(null);
        page.close();
        super.onDestroy();
        PageProcess.leave();
    }
}

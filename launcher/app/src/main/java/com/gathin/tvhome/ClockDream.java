package com.gathin.tvhome;

import android.graphics.drawable.GradientDrawable;
import android.os.Handler;
import android.os.Looper;
import android.service.dreams.DreamService;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import java.util.Random;

/**
 * Screensaver: the NAS page, full-screen ({@link NasPage}). Until it has loaded, and whenever the NAS can't be
 * reached, the launcher's thin clock and date on black, over a slow ambient glow. Every minute the
 * clock drifts to a new spot and the glow shifts colour, so nothing burns in.
 */
public class ClockDream extends DreamService {

    /** A NAS that was off comes back within this time; the clock is there meanwhile. */
    private static final long RETRY_MS = 5 * 60_000L;
    private static final long MOVE_MS = 60_000L;
    /** Deep, low-brightness glow colours; the glow is drawn at partial alpha on black. */
    private static final int[] PALETTE = {0xFF2B5CFF, 0xFF00A39A, 0xFF8A3FFC, 0xFFE0661B, 0xFFD6336C};

    private final Handler handler = new Handler(Looper.getMainLooper());
    private final Random random = new Random();
    private View content;
    private View ambient;
    private GradientDrawable glow;
    private int colorIndex;
    private NasPage page;

    private final Runnable tick = new Runnable() {
        @Override
        public void run() {
            moveClock();
            handler.postDelayed(this, MOVE_MS);
        }
    };

    /** The launcher's language (Settings > Appearance > Language) for the date line too. */
    @Override
    protected void attachBaseContext(android.content.Context base) {
        super.attachBaseContext(LauncherLocale.wrap(base));
    }

    @Override
    public void onCreate() {
        super.onCreate();
        PageProcess.enter();
    }

    @Override
    public void onDestroy() {
        super.onDestroy();
        PageProcess.leave();
    }

    @Override
    public void onAttachedToWindow() {
        super.onAttachedToWindow();
        setInteractive(false);   // any key wakes the TV back to where it was
        setFullscreen(true);
        setScreenBright(false);
        // Inflated here and not by the window, which belongs to Android and speaks the TV's language
        LauncherLocale.useForDates(this);
        setContentView(LayoutInflater.from(this).inflate(R.layout.dream_clock, null));

        content = findViewById(R.id.dreamContent);
        ambient = findViewById(R.id.dreamAmbient);
        glow = new GradientDrawable();
        glow.setGradientType(GradientDrawable.RADIAL_GRADIENT);
        ambient.setBackground(glow);
        ambient.addOnLayoutChangeListener((v, l, t, r, b, ol, ot, or, ob) ->
                glow.setGradientRadius((r - l) * 0.55f));
        colorIndex = random.nextInt(PALETTE.length);
        setGlow(PALETTE[colorIndex]);
    }

    @Override
    public void onDreamingStarted() {
        super.onDreamingStarted();
        content.setAlpha(0f);
        content.post(() -> {
            placeClock();
            content.animate().alpha(1f).setDuration(1200).start();
        });
        handler.postDelayed(tick, MOVE_MS);
        page = new NasPage(this, (ViewGroup) content.getParent(), RETRY_MS, this::onPageShown);
        page.open();
    }

    /** Covered by the page, the clock needn't move; once it is back on screen it must. */
    private void onPageShown(boolean shown) {
        handler.removeCallbacks(tick);
        setScreenBright(shown);
        if (!shown) handler.postDelayed(tick, MOVE_MS);
    }

    @Override
    public void onDreamingStopped() {
        if (page != null) page.close();
        handler.removeCallbacks(tick);
        if (content != null) content.animate().cancel();
        if (ambient != null) ambient.animate().cancel();
        super.onDreamingStopped();
    }

    @Override
    public void onDetachedFromWindow() {
        handler.removeCallbacks(tick);
        if (content != null) content.animate().cancel();
        if (ambient != null) ambient.animate().cancel();
        super.onDetachedFromWindow();
    }

    /** Once a minute: fade clock and glow out, move them and change the colour, fade back in.
     *  Only alpha is animated (composited by the GPU); the gradient is redrawn once, while invisible. */
    private void moveClock() {
        ambient.animate().alpha(0f).setDuration(900).start();
        content.animate().alpha(0f).setDuration(900).withEndAction(() -> {
            colorIndex = (colorIndex + 1) % PALETTE.length;
            setGlow(PALETTE[colorIndex]);
            placeClock();
            ambient.animate().alpha(1f).setDuration(1200).start();
            content.animate().alpha(1f).setDuration(1200).start();
        }).start();
    }

    /** A random spot that keeps the whole clock on screen, with the glow centred behind it. */
    private void placeClock() {
        View parent = (View) content.getParent();
        int maxX = Math.max(0, parent.getWidth() - content.getWidth());
        int maxY = Math.max(0, parent.getHeight() - content.getHeight());
        float x = maxX * (0.1f + 0.8f * random.nextFloat());
        float y = maxY * (0.1f + 0.8f * random.nextFloat());
        content.setX(x);
        content.setY(y);
        if (parent.getWidth() > 0 && parent.getHeight() > 0) {
            glow.setGradientCenter((x + content.getWidth() / 2f) / parent.getWidth(),
                    (y + content.getHeight() / 2f) / parent.getHeight());
        }
    }

    private void setGlow(int color) {
        int c = color & 0x00FFFFFF;
        glow.setColors(new int[]{0x40000000 | c, 0x14000000 | c, 0x00000000 | c});
    }
}

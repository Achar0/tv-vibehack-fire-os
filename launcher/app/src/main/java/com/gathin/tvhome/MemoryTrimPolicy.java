package com.gathin.tvhome;

import android.content.ComponentCallbacks2;

/**
 * What Home gives back while an app covers it and the TV runs short of memory. The Home service keeps this process
 * in the foreground for Android, so nothing is freed unless we do it. From an idea in cleanyourtv, in two steps:
 * the wallpaper is the biggest single picture and comes back at once, the tiles take longer to rebuild.
 */
final class MemoryTrimPolicy {
    private MemoryTrimPolicy() {}

    enum Release { NOTHING, WALLPAPER, WALLPAPER_AND_TILES }

    /** {@code level}: a ComponentCallbacks2.TRIM_MEMORY_* value. Never anything while Home is on screen. */
    static Release at(int level, boolean homeVisible) {
        if (homeVisible) return Release.NOTHING;
        if (level >= ComponentCallbacks2.TRIM_MEMORY_BACKGROUND
                || level == ComponentCallbacks2.TRIM_MEMORY_RUNNING_CRITICAL) return Release.WALLPAPER_AND_TILES;
        return level == ComponentCallbacks2.TRIM_MEMORY_RUNNING_LOW ? Release.WALLPAPER : Release.NOTHING;
    }
}

package com.gathin.tvhome;

import static android.content.ComponentCallbacks2.TRIM_MEMORY_BACKGROUND;
import static android.content.ComponentCallbacks2.TRIM_MEMORY_COMPLETE;
import static android.content.ComponentCallbacks2.TRIM_MEMORY_RUNNING_CRITICAL;
import static android.content.ComponentCallbacks2.TRIM_MEMORY_RUNNING_LOW;
import static android.content.ComponentCallbacks2.TRIM_MEMORY_RUNNING_MODERATE;
import static android.content.ComponentCallbacks2.TRIM_MEMORY_UI_HIDDEN;
import static com.gathin.tvhome.MemoryTrimPolicy.Release.NOTHING;
import static com.gathin.tvhome.MemoryTrimPolicy.Release.WALLPAPER;
import static com.gathin.tvhome.MemoryTrimPolicy.Release.WALLPAPER_AND_TILES;
import static org.junit.Assert.assertEquals;

import org.junit.Test;

public class MemoryTrimPolicyTest {

    @Test
    public void openingAnAppKeepsEverythingReadyForTheWayBack() {
        assertEquals(NOTHING, MemoryTrimPolicy.at(TRIM_MEMORY_UI_HIDDEN, false));
        assertEquals(NOTHING, MemoryTrimPolicy.at(TRIM_MEMORY_RUNNING_MODERATE, false));
        assertEquals(NOTHING, MemoryTrimPolicy.at(0, false));
    }

    @Test
    public void lowMemoryTakesTheWallpaperAndCriticalTheTilesToo() {
        assertEquals(WALLPAPER, MemoryTrimPolicy.at(TRIM_MEMORY_RUNNING_LOW, false));
        assertEquals(WALLPAPER_AND_TILES, MemoryTrimPolicy.at(TRIM_MEMORY_RUNNING_CRITICAL, false));
        assertEquals(WALLPAPER_AND_TILES, MemoryTrimPolicy.at(TRIM_MEMORY_BACKGROUND, false));
        assertEquals(WALLPAPER_AND_TILES, MemoryTrimPolicy.at(TRIM_MEMORY_COMPLETE, false));
    }

    @Test
    public void nothingDisappearsWhileYouAreLookingAtHome() {
        for (int level : new int[]{TRIM_MEMORY_RUNNING_LOW, TRIM_MEMORY_RUNNING_CRITICAL, TRIM_MEMORY_BACKGROUND, TRIM_MEMORY_COMPLETE}) {
            assertEquals(NOTHING, MemoryTrimPolicy.at(level, true));
        }
    }
}

package com.gathin.tvhome;

import android.Manifest;
import android.content.ContentResolver;
import android.content.Context;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.provider.Settings;

import java.util.ArrayList;
import java.util.List;

/**
 * Brings the Home service back after a force stop. Android then takes it off the list of enabled accessibility
 * services and marks it as crashed, so the remote's Home would open Amazon's screen until someone turned the service
 * on again over ADB. The service notes that it is on; turning it off in the TV's settings removes the note, a force
 * stop can't. Home puts a noted service back when it isn't running (needs WRITE_SECURE_SETTINGS, granted by
 * build-and-install-firetv.sh). The method comes from cleanyourtv's ServiceRepair.
 */
final class ServiceRepair {
    private ServiceRepair() {}

    private static final String PACKAGE = "com.gathin.tvhome";
    static final String SERVICE = PACKAGE + "/" + PACKAGE + ".TvAccessibilityService";
    private static final String NOTE = "home_service_on";
    /** Android acts on a change of the list a moment after it is written. */
    private static final long STEP_MS = 1_000L;
    private static volatile boolean repairing;

    static void turnedOn(Context context) {
        prefs(context).edit().putBoolean(NOTE, true).apply();
    }

    static void turnedOff(Context context) {
        if (!repairing) prefs(context).edit().remove(NOTE).apply();
    }

    /** Call it a few seconds after Home appears: a service that is still on has connected by then. */
    static void check(Context context) {
        Context app = context.getApplicationContext();
        if (repairing || TvAccessibilityService.isRunning() || !prefs(app).getBoolean(NOTE, false)
                || app.checkSelfPermission(Manifest.permission.WRITE_SECURE_SETTINGS) != PackageManager.PERMISSION_GRANTED) return;
        repairing = true;
        new Thread(() -> {
            try {
                repair(app.getContentResolver());
            } catch (RuntimeException | InterruptedException refused) {   // it stays off, as it would have anyway
            } finally {
                repairing = false;
            }
        }, "home-service-repair").start();
    }

    /** The crashed mark goes away only when Android sees the service leave the list: so on it, off it, on it. */
    private static void repair(ContentResolver cr) throws InterruptedException {
        String found = read(cr);
        if (!replace(cr, found, with(found))) return;
        Thread.sleep(STEP_MS);
        if (!replace(cr, with(found), without(found))) return;
        Thread.sleep(STEP_MS);
        if (!replace(cr, without(found), with(found))) return;
        Settings.Secure.putInt(cr, Settings.Secure.ACCESSIBILITY_ENABLED, 1);
    }

    /** Writes only while the list still is what we last saw: a service turned on or off meanwhile isn't undone. */
    private static boolean replace(ContentResolver cr, String expected, String updated) {
        return read(cr).equals(expected)
                && Settings.Secure.putString(cr, Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES, updated);
    }

    private static String read(ContentResolver cr) {
        String list = Settings.Secure.getString(cr, Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES);
        return list == null ? "" : list;
    }

    /** The other apps' services, untouched. */
    static String without(String list) {
        List<String> others = new ArrayList<>();
        for (String entry : list.split(":")) {
            if (!entry.isEmpty() && !entry.equals(SERVICE) && !entry.equals(PACKAGE + "/.TvAccessibilityService")) others.add(entry);
        }
        return String.join(":", others);
    }

    static String with(String list) {
        String others = without(list);
        return others.isEmpty() ? SERVICE : others + ":" + SERVICE;
    }

    private static SharedPreferences prefs(Context context) {
        return context.getSharedPreferences("tvhome_prefs", Context.MODE_PRIVATE);
    }
}

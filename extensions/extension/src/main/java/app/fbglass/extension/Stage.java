package app.fbglass.extension;

import android.content.Context;
import android.content.SharedPreferences;

/**
 * Safety stages: if the glass bar's own code crashes Facebook, the next start uses a
 * more careful stage (full glass -> no refraction -> off).
 *
 * Fail-open rules (BOS): no method here ever throws into the host app; unreadable
 * preferences mean OFF (stock tab bar), never FULL. A start that never reached
 * survived() steps the stage down on the next start even if the app was reinstalled
 * or re-patched in between, so reinstalling a crash-looping build cannot reset the
 * watchdog back to full glass. Only a start that survived, followed by a reinstall,
 * retries FULL (the new build may have fixed the crash).
 */
final class Stage {
    static final int FULL = 0;
    static final int NO_LENS = 1;
    static final int OFF = 2;

    private Stage() {}

    private static SharedPreferences prefs(Context c) {
        return c.getApplicationContext().getSharedPreferences("fbglass", 0);
    }

    private static int clamp(int s) {
        return s < FULL ? FULL : Math.min(s, OFF);
    }

    static String name(int s) {
        switch (s) {
            case FULL: return "1 full glass";
            case NO_LENS: return "2 no refraction";
            default: return "3 off";
        }
    }

    static int current(Context c) {
        try {
            return clamp(prefs(c).getInt("stage2", FULL));
        } catch (Throwable ignored) {
            return OFF;
        }
    }

    /**
     * Called at start: the stage to run in. Records this start as not-yet-survived
     * (synchronously, before any glass work) so a native/GPU crash that leaves no
     * Java stack still steps the next start down.
     */
    static int begin(Context c) {
        try {
            SharedPreferences p = prefs(c);
            long installed = c.getPackageManager().getPackageInfo(c.getPackageName(), 0).lastUpdateTime;
            boolean installChanged = p.getLong("stageInstall", 0L) != installed;
            boolean survived = p.getBoolean("stageSurvived", true);
            int s = clamp(p.getInt("stage2", FULL));
            if (!survived) {
                // Previous start died young (or never proved itself): step down, even
                // across a reinstall/re-patch. This is what breaks a crash loop. The
                // one exception: OFF plus a new build retries NO_LENS (never the
                // refraction lens), so a fixed build can come back without clearing
                // app data; if that dies young too it returns to OFF.
                s = (s >= OFF && installChanged) ? NO_LENS : Math.min(OFF, s + 1);
            } else if (installChanged) {
                // Previous start survived and this is a new build: retry full glass.
                s = FULL;
            }
            p.edit().putLong("stageInstall", installed).putInt("stage2", s)
                .putBoolean("stageSurvived", false).commit();
            return s;
        } catch (Throwable ignored) {
            return OFF;
        }
    }

    /** The app stayed alive 10 s with the glass bar: this stage is safe. */
    static void survived(Context c) {
        try {
            prefs(c).edit().putBoolean("stageSurvived", true).apply();
        } catch (Throwable ignored) {
        }
    }

    /** The glass bar's own code crashed Facebook: the next start uses a more careful stage. */
    static void crashed(Context c) {
        try {
            int s = current(c);
            if (s < OFF) prefs(c).edit().putInt("stage2", s + 1).commit();
        } catch (Throwable ignored) {
        }
    }
}

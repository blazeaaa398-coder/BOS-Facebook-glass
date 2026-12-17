package app.fbglass.extension;

import android.app.Activity;
import android.content.Context;

import java.io.PrintWriter;
import java.io.StringWriter;

/**
 * BOS: counts glass-bar crashes for the safe-stage fallback. Writes no files.
 */
final class CrashLog {
    private static boolean installed = false;

    private CrashLog() {}

    static synchronized void install(Activity a) {
        if (installed) return;
        installed = true;
        try { installHandler(a); } catch (Throwable ignored) { }
    }

    private static void installHandler(Activity a) {
        final Context app = a.getApplicationContext();
        final Thread.UncaughtExceptionHandler prev = Thread.getDefaultUncaughtExceptionHandler();
        Thread.setDefaultUncaughtExceptionHandler((th, e) -> {
            try {
                // only a crash that comes from the glass bar's code is written down and counts
                if (stack(e).contains("app.fbglass.")) {
                    write(app, e);
                    Stage.crashed(app);
                }
            } catch (Throwable ignored) {
            }
            if (prev != null) prev.uncaughtException(th, e);
        });
    }

    private static String stack(Throwable t) {
        StringWriter sw = new StringWriter();
        t.printStackTrace(new PrintWriter(sw));
        return sw.toString();
    }

    static void write(Context c, Throwable t) {
        // BOS: never write crash files to Download.
    }
}

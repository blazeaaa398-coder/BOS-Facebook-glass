package app.fbglass.extension;

import android.app.Activity;

/** Facebook's entry point, injected at the start of its main screen's onCreate. */
public final class FbGlass {
    static final String MAIN_SCREEN = "com.facebook.katana.activity.FbMainTabActivity";

    private static volatile boolean disabled;

    private FbGlass() { }

    public static void onCreate(Activity activity) {
        // Fail-open entry boundary: injected at index 0 of the host onCreate, so nothing
        // here may throw into Facebook/Messenger startup. First failure latches glass off
        // for this process and the stock tab bar stays.
        if (disabled) return;
        try {
            GlassBar.attach(activity, MAIN_SCREEN, ViewTabs.FACEBOOK);
        } catch (Throwable ignored) {
            disabled = true;
        }
    }
}

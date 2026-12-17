package app.fbglass.extension;

import android.app.Activity;

/** Messenger's entry point, injected at the start of its main screen's onCreate. */
public final class MsgGlass {
    static final String MAIN_SCREEN = "com.facebook.messenger.neue.MainActivity";

    private static volatile boolean disabled;

    private MsgGlass() { }

    public static void onCreate(Activity activity) {
        // Fail-open entry boundary: injected at index 0 of the host onCreate, so nothing
        // here may throw into Facebook/Messenger startup. First failure latches glass off
        // for this process and the stock tab bar stays.
        if (disabled) return;
        try {
            GlassBar.attach(activity, MAIN_SCREEN, DrawnTabs.MESSENGER);
        } catch (Throwable ignored) {
            disabled = true;
        }
    }
}

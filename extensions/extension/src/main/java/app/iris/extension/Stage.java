package app.iris.extension;

import android.content.Context;
import android.content.SharedPreferences;

/**
 * Safety stages: if Instagram closes soon after the glass bar was put in, the next start uses a
 * more careful stage (full glass -> no refraction -> bar not folded -> off).
 */
final class Stage {
    static final int FULL = 0;
    static final int NO_LENS = 1;
    static final int NO_FOLD = 2;
    static final int OFF = 3;

    private Stage() {}

    private static SharedPreferences prefs(Context c) {
        return c.getApplicationContext().getSharedPreferences("iris_glass", 0);
    }

    static String name(int s) {
        switch (s) {
            case FULL: return "1 full glass";
            case NO_LENS: return "2 no refraction";
            case NO_FOLD: return "3 bar not folded";
            default: return "4 off";
        }
    }

    static int current(Context c) {
        return prefs(c).getInt("stage", FULL);
    }

    /** Called at start: if the last run didn't survive, go one stage more careful. */
    static int begin(Context c) {
        SharedPreferences p = prefs(c);
        int s = p.getInt("stage", FULL);
        if (p.getBoolean("running", false) && s < OFF) {
            s++;
            p.edit().putInt("stage", s).commit();
        }
        p.edit().putBoolean("running", true).commit();
        return s;
    }

    /** The app has been running fine for a while with the glass bar. */
    static void survived(Context c) {
        prefs(c).edit().putBoolean("running", false).apply();
    }

    static void crashed(Context c) {
        // "running" stays true, so the next start moves on a stage
        prefs(c).edit().putBoolean("running", true).commit();
    }
}

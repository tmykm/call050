package jp.local.call050;

import android.content.Context;

enum Mode {
    OFF, SILENCE, REJECT;

    private static final String PREFERENCES = "screening";
    private static final String KEY = "mode";

    static Mode load(Context context) {
        String saved = context.getSharedPreferences(PREFERENCES, Context.MODE_PRIVATE)
                .getString(KEY, SILENCE.name());
        for (Mode mode : values()) {
            if (mode.name().equals(saved)) {
                return mode;
            }
        }
        return OFF;
    }

    void save(Context context) {
        context.getSharedPreferences(PREFERENCES, Context.MODE_PRIVATE)
                .edit()
                .putString(KEY, name())
                .apply();
    }
}

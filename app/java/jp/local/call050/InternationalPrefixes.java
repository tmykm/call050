package jp.local.call050;

import android.content.Context;
import android.content.SharedPreferences;

final class InternationalPrefixes {
    private static final String PREFERENCES = "international_filter";
    private static final String KEY = "prefixes";

    private InternationalPrefixes() {}

    static String load(Context context) {
        return preferences(context).getString(KEY, "+1");
    }

    static void save(Context context, String prefixes) {
        preferences(context).edit().putString(KEY, prefixes).apply();
    }

    private static SharedPreferences preferences(Context context) {
        return context.getSharedPreferences(PREFERENCES, Context.MODE_PRIVATE);
    }
}

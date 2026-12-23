package app.batemo;

import android.content.Context;
import android.content.SharedPreferences;

/**
 * Loads and saves everything the app has to remember.
 */
final class Storage
{
    private static final String FILE_NAME = "batemo";
    private static final String KEY_HISTORY = "history";

    private final SharedPreferences preferences;

    Storage(Context context)
    {
        preferences = context.getSharedPreferences(FILE_NAME, Context.MODE_PRIVATE);
    }

    BatteryHistory loadHistory()
    {
        return HistoryText.read(preferences.getString(KEY_HISTORY, ""));
    }

    /** Adds the sample to the stored history and returns the history. */
    BatteryHistory addSample(BatterySample sample)
    {
        BatteryHistory history = loadHistory();
        if (history.add(sample))
        {
            preferences.edit().putString(KEY_HISTORY, HistoryText.write(history)).apply();
        }
        return history;
    }
}

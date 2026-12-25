package app.batemo;

import android.content.Context;
import android.content.SharedPreferences;
import android.os.SystemClock;

/**
 * Loads and saves everything the app has to remember.
 */
final class Storage
{
    private static final String FILE_NAME = "batemo";
    private static final String KEY_HISTORY = "history";
    private static final String KEY_TARGET_LEVEL = "target_level";
    private static final int DEFAULT_TARGET_LEVEL = 20;
    private static final String KEY_AVERAGE_ENABLED = "average_enabled";
    private static final String KEY_AVERAGE_MILLIS = "average_used_millis";
    private static final String KEY_AVERAGE_PERCENT = "average_used_percent";

    // Older versions saved wrong numbers with these names.
    private static final String KEY_OLD_AVERAGE_MILLIS = "average_millis";
    private static final String KEY_OLD_AVERAGE_PERCENT = "average_percent";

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
            SharedPreferences.Editor editor = preferences.edit();
            editor.putString(KEY_HISTORY, HistoryText.write(history));
            if (loadAverageEnabled())
            {
                putAverageRuntime(editor, history);
            }
            editor.apply();
        }
        return history;
    }

    /** Updates the average runtime with the newest sample. */
    private void putAverageRuntime(SharedPreferences.Editor editor, BatteryHistory history)
    {
        AverageRuntime average = loadSavedAverage();
        if (average.isKnown())
        {
            average.learnNewest(history, SystemClock.elapsedRealtime());
        }
        else
        {
            average = loadAverageRuntime(history);
        }
        editor.putLong(KEY_AVERAGE_MILLIS, average.getUsedMillis());
        editor.putLong(KEY_AVERAGE_PERCENT, average.getUsedPercent());
        editor.remove(KEY_OLD_AVERAGE_MILLIS);
        editor.remove(KEY_OLD_AVERAGE_PERCENT);
    }

    /** Uses the stored samples as long as not enough was learned. */
    AverageRuntime loadAverageRuntime(BatteryHistory history)
    {
        AverageRuntime average = loadSavedAverage();
        if (!average.isKnown())
        {
            average = new AverageRuntime(0, 0);
            average.learnAll(history);
        }
        return average;
    }

    private AverageRuntime loadSavedAverage()
    {
        return new AverageRuntime(preferences.getLong(KEY_AVERAGE_MILLIS, 0),
                preferences.getLong(KEY_AVERAGE_PERCENT, 0));
    }

    /** Tells if the app should learn the average runtime. */
    boolean loadAverageEnabled()
    {
        return preferences.getBoolean(KEY_AVERAGE_ENABLED, true);
    }

    /** If it gets disabled, everything that was learned is deleted. */
    void saveAverageEnabled(boolean enabled)
    {
        SharedPreferences.Editor editor = preferences.edit();
        editor.putBoolean(KEY_AVERAGE_ENABLED, enabled);
        if (!enabled)
        {
            editor.remove(KEY_AVERAGE_MILLIS);
            editor.remove(KEY_AVERAGE_PERCENT);
        }
        editor.apply();
    }

    /** The level (in percent) until which the runtime is calculated. */
    int loadTargetLevel()
    {
        return preferences.getInt(KEY_TARGET_LEVEL, DEFAULT_TARGET_LEVEL);
    }

    void saveTargetLevel(int targetLevel)
    {
        preferences.edit().putInt(KEY_TARGET_LEVEL, targetLevel).apply();
    }
}

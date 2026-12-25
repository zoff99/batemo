package app.batemo;

import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.os.BatteryManager;

/**
 * Asks Android for the current state of the battery.
 */
final class BatteryReader
{
    private BatteryReader()
    {
        // Only static methods, so no object is needed.
    }

    /** Returns null if the battery state is not known. */
    static BatterySample readNow(Context context)
    {
        // Android remembers the last battery message. Without a receiver we
        // just get this message, and nothing keeps running afterwards.
        IntentFilter filter = new IntentFilter(Intent.ACTION_BATTERY_CHANGED);
        Intent intent = context.getApplicationContext().registerReceiver(null, filter);
        return readIntent(intent);
    }

    /** Returns null if the message has no usable battery level. */
    static BatterySample readIntent(Intent intent)
    {
        if (intent == null)
        {
            return null;
        }

        int level = intent.getIntExtra(BatteryManager.EXTRA_LEVEL, -1);
        int scale = intent.getIntExtra(BatteryManager.EXTRA_SCALE, -1);
        if (level < 0 || scale <= 0)
        {
            return null;
        }

        // This is 0 without a charger. EXTRA_STATUS is not used, because many
        // phones say "not charging" when they are full but still plugged in.
        boolean charging = intent.getIntExtra(BatteryManager.EXTRA_PLUGGED, 0) != 0;

        int percent = Math.round(level * 100f / scale);
        return new BatterySample(System.currentTimeMillis(), percent, charging);
    }
}

package app.batemo;

import android.app.AlarmManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.os.Build;
import android.os.SystemClock;

/**
 * Lets Android call the SampleReceiver about every 15 minutes.
 */
final class SampleAlarm
{
    private static final long INTERVAL = AlarmManager.INTERVAL_FIFTEEN_MINUTES;

    private SampleAlarm()
    {
        // Only static methods, so no object is needed.
    }

    /** Starts the alarm. If it is already running, it is replaced. */
    static void start(Context context)
    {
        AlarmManager alarmManager =
                (AlarmManager) context.getSystemService(Context.ALARM_SERVICE);
        if (alarmManager == null)
        {
            return;
        }

        int flags = PendingIntent.FLAG_UPDATE_CURRENT;
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M)
        {
            flags |= PendingIntent.FLAG_IMMUTABLE;
        }
        Intent intent = new Intent(context, SampleReceiver.class);
        PendingIntent pendingIntent = PendingIntent.getBroadcast(context, 0, intent, flags);

        // ELAPSED_REALTIME (without _WAKEUP) never wakes up the phone. If it
        // sleeps, the alarm waits until something else wakes it up.
        // "Inexact" lets Android run it together with other alarms.
        alarmManager.setInexactRepeating(AlarmManager.ELAPSED_REALTIME,
                SystemClock.elapsedRealtime() + INTERVAL, INTERVAL, pendingIntent);
    }
}

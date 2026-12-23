package app.batemo;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;

/**
 * Android forgets all alarms when the phone is turned off.
 * This starts the alarm again after the phone was turned on.
 */
public final class BootReceiver extends BroadcastReceiver
{
    @Override
    public void onReceive(Context context, Intent intent)
    {
        if (Intent.ACTION_BOOT_COMPLETED.equals(intent.getAction()))
        {
            SampleAlarm.start(context);
        }
    }
}

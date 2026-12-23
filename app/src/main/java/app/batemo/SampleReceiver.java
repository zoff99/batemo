package app.batemo;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;

/**
 * Stores one battery sample each time the alarm is running.
 */
public final class SampleReceiver extends BroadcastReceiver
{
    @Override
    public void onReceive(Context context, Intent intent)
    {
        BatterySample sample = BatteryReader.readNow(context);
        if (sample != null)
        {
            new Storage(context).addSample(sample);
        }
    }
}

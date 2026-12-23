package app.batemo;

import android.app.Activity;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.os.Bundle;

/**
 * The main screen. It only works while it is visible.
 */
public final class MainActivity extends Activity
{
    private static final int DEFAULT_TARGET_LEVEL = 20;

    private Storage storage;
    private MainScreen screen;

    /** Android calls this when the battery changes. No polling is needed. */
    private final BroadcastReceiver batteryReceiver = new BroadcastReceiver()
    {
        @Override
        public void onReceive(Context context, Intent intent)
        {
            showSample(BatteryReader.readIntent(intent));
        }
    };

    @Override
    protected void onCreate(Bundle savedInstanceState)
    {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);
        storage = new Storage(this);
        screen = new MainScreen(findViewById(R.id.main));
    }

    @Override
    protected void onStart()
    {
        super.onStart();
        showSample(BatteryReader.readNow(this));
        registerReceiver(batteryReceiver, new IntentFilter(Intent.ACTION_BATTERY_CHANGED));
    }

    @Override
    protected void onStop()
    {
        unregisterReceiver(batteryReceiver);
        super.onStop();
    }

    /** The sample may be null if the battery state is not known. */
    private void showSample(BatterySample sample)
    {
        BatteryHistory history;
        if (sample == null)
        {
            history = storage.loadHistory();
        }
        else
        {
            history = storage.addSample(sample);
        }
        screen.show(history, DEFAULT_TARGET_LEVEL);
    }
}

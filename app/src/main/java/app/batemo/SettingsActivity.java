package app.batemo;

import android.app.Activity;
import android.os.Bundle;

/**
 * The settings screen.
 */
public final class SettingsActivity extends Activity
{
    private Storage storage;
    private SettingsScreen screen;

    @Override
    protected void onCreate(Bundle savedInstanceState)
    {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_settings);
        storage = new Storage(this);
        screen = new SettingsScreen(findViewById(R.id.settings_screen),
                storage.loadTargetLevel(), storage.loadAverageEnabled());
    }

    @Override
    protected void onPause()
    {
        super.onPause();
        storage.saveTargetLevel(screen.getTargetLevel());
        storage.saveAverageEnabled(screen.isAverageEnabled());
    }
}

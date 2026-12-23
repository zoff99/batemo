package app.batemo;

import android.view.View;
import android.widget.SeekBar;
import android.widget.TextView;

/**
 * Connects the slider of the settings screen with the text above it.
 */
final class SettingsScreen implements SeekBar.OnSeekBarChangeListener
{
    private final TextView targetText;
    private final SeekBar targetBar;

    SettingsScreen(View root, int targetLevel)
    {
        targetText = root.findViewById(R.id.target_text);
        targetBar = root.findViewById(R.id.target_bar);
        targetBar.setProgress(targetLevel);
        targetBar.setOnSeekBarChangeListener(this);
        updateText();
    }

    int getTargetLevel()
    {
        return targetBar.getProgress();
    }

    private void updateText()
    {
        targetText.setText(targetText.getResources().getString(
                R.string.settings_target, getTargetLevel()));
    }

    @Override
    public void onProgressChanged(SeekBar seekBar, int progress, boolean fromUser)
    {
        updateText();
    }

    @Override
    public void onStartTrackingTouch(SeekBar seekBar)
    {
        // Nothing to do.
    }

    @Override
    public void onStopTrackingTouch(SeekBar seekBar)
    {
        // Nothing to do.
    }
}

package app.batemo;

import android.view.View;
import android.widget.SeekBar;
import android.widget.Switch;
import android.widget.TextView;

/**
 * Fills the settings screen and reads what the user has chosen.
 */
final class SettingsScreen implements SeekBar.OnSeekBarChangeListener
{
    private final TextView targetText;
    private final SeekBar targetBar;
    private final Switch averageSwitch;

    SettingsScreen(View root, int targetLevel, boolean averageEnabled)
    {
        targetText = root.findViewById(R.id.target_text);
        targetBar = root.findViewById(R.id.target_bar);
        targetBar.setProgress(targetLevel);
        targetBar.setOnSeekBarChangeListener(this);
        changeOnClick(root.findViewById(R.id.target_minus), -1);
        changeOnClick(root.findViewById(R.id.target_plus), 1);
        averageSwitch = root.findViewById(R.id.average_switch);
        averageSwitch.setChecked(averageEnabled);
        updateText();
    }

    /** Lets the button move the slider. The slider stops at its ends. */
    private void changeOnClick(View button, final int change)
    {
        button.setOnClickListener(new View.OnClickListener()
        {
            @Override
            public void onClick(View view)
            {
                targetBar.setProgress(getTargetLevel() + change);
            }
        });
    }

    int getTargetLevel()
    {
        return targetBar.getProgress();
    }

    boolean isAverageEnabled()
    {
        return averageSwitch.isChecked();
    }

    private void updateText()
    {
        targetText.setText(targetText.getResources().getString(
                R.string.level, getTargetLevel()));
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

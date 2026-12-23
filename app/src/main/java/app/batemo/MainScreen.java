package app.batemo;

import android.content.res.Resources;
import android.view.View;
import android.widget.TextView;

/**
 * Fills the views of the main screen.
 */
final class MainScreen
{
    private static final long MINUTE_MILLIS = 60 * 1000L;

    private final Resources resources;
    private final TextView levelView;
    private final TextView stateView;
    private final TextView estimateView;
    private final TextView targetView;
    private final BatteryGraphView graphView;

    MainScreen(View root)
    {
        resources = root.getResources();
        levelView = root.findViewById(R.id.level);
        stateView = root.findViewById(R.id.state);
        estimateView = root.findViewById(R.id.estimate);
        targetView = root.findViewById(R.id.legend_target);
        graphView = root.findViewById(R.id.graph);
    }

    void show(BatteryHistory history, int targetLevel)
    {
        graphView.show(history, targetLevel);
        targetView.setText(resources.getString(R.string.legend_target, targetLevel));

        BatterySample newest = history.getNewest();
        if (newest == null)
        {
            levelView.setText(R.string.level_unknown);
            stateView.setText("");
            estimateView.setText("");
            return;
        }

        levelView.setText(resources.getString(R.string.level, newest.level));
        long estimate = RuntimeEstimator.estimateMillis(history, targetLevel);
        if (newest.charging)
        {
            stateView.setText(R.string.charging);
            stateView.setTextColor(resources.getColor(R.color.charging));
            estimateView.setText(getChargingText(estimate));
        }
        else
        {
            stateView.setText(R.string.discharging);
            stateView.setTextColor(resources.getColor(R.color.discharging));
            estimateView.setText(getDischargingText(estimate, targetLevel));
        }
    }

    private String getChargingText(long estimate)
    {
        if (estimate == RuntimeEstimator.UNKNOWN)
        {
            return resources.getString(R.string.estimate_unknown);
        }
        if (estimate == 0)
        {
            return resources.getString(R.string.estimate_full);
        }
        return resources.getString(R.string.estimate_charging, formatDuration(estimate));
    }

    private String getDischargingText(long estimate, int targetLevel)
    {
        if (estimate == RuntimeEstimator.UNKNOWN)
        {
            return resources.getString(R.string.estimate_unknown);
        }
        if (estimate == 0)
        {
            return resources.getString(R.string.estimate_target_reached, targetLevel);
        }
        return resources.getString(R.string.estimate_discharging,
                formatDuration(estimate), targetLevel);
    }

    private String formatDuration(long millis)
    {
        long minutes = millis / MINUTE_MILLIS;
        if (minutes < 60)
        {
            return resources.getString(R.string.duration_minutes, minutes);
        }
        return resources.getString(R.string.duration, minutes / 60, minutes % 60);
    }
}

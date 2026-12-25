package app.batemo;

import android.content.res.Resources;
import android.util.TypedValue;
import android.view.View;
import android.widget.TextView;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

/**
 * Fills the views of the main screen.
 */
final class MainScreen
{
    private static final long MINUTE_MILLIS = 60 * 1000L;

    /** Without any change for this long, the charging does not work well. */
    private static final long CHARGING_STUCK_MILLIS = 60 * MINUTE_MILLIS;

    /** Example: "Mon. 28.12.2026 14:35" */
    private static final String END_TIME_FORMAT = "EEE. dd.MM.yyyy HH:mm";

    private final Resources resources;
    private final TextView levelView;
    private final TextView stateView;
    private final TextView estimateView;
    private final TextView endTimeView;
    private final View averageView;
    private final TextView averageTimeView;
    private final TextView averageRangeView;
    private final TextView targetView;
    private final BatteryGraphView graphView;

    MainScreen(View root)
    {
        resources = root.getResources();
        levelView = root.findViewById(R.id.level);
        stateView = root.findViewById(R.id.state);
        estimateView = root.findViewById(R.id.estimate);
        endTimeView = root.findViewById(R.id.end_time);
        averageView = root.findViewById(R.id.average);
        averageTimeView = root.findViewById(R.id.average_time);
        averageRangeView = root.findViewById(R.id.average_range);
        targetView = root.findViewById(R.id.legend_target);
        graphView = root.findViewById(R.id.graph);

        limitTextSize((TextView) root.findViewById(R.id.legend_discharging));
        limitTextSize((TextView) root.findViewById(R.id.legend_charging));
        limitTextSize(targetView);
    }

    /** Keeps the text on one line if the user has set a very large text. */
    private void limitTextSize(TextView view)
    {
        float maxSize = resources.getDimension(R.dimen.graph_max_text_size);
        if (view.getTextSize() > maxSize)
        {
            view.setTextSize(TypedValue.COMPLEX_UNIT_PX, maxSize);
        }
    }

    /** Lets the graph show the newest days again. */
    void resetZoom()
    {
        graphView.resetZoom();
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
            endTimeView.setVisibility(View.GONE);
            return;
        }

        levelView.setText(resources.getString(R.string.level, newest.level));
        long estimate = RuntimeEstimator.estimateMillis(history, targetLevel);
        showEndTime(history, estimate);
        if (newest.charging)
        {
            stateView.setText(R.string.charging);
            stateView.setTextColor(resources.getColor(R.color.charging));
            estimateView.setText(getChargingText(history, estimate));
        }
        else
        {
            stateView.setText(R.string.discharging);
            stateView.setTextColor(resources.getColor(R.color.discharging));
            estimateView.setText(getDischargingText(history, estimate, targetLevel));
        }
    }

    /** Shows how long a full battery lasts on average until the target level. */
    void showAverage(AverageRuntime average, int targetLevel)
    {
        long millis = average.getMillis(targetLevel);
        if (millis == AverageRuntime.UNKNOWN)
        {
            averageTimeView.setText(resources.getString(R.string.average_unknown,
                    average.getUsedPercent(), AverageRuntime.MIN_USED_PERCENT));
        }
        else
        {
            averageTimeView.setText(formatDays(millis));
        }
        averageRangeView.setText(resources.getString(R.string.average_range, targetLevel));
        averageView.setVisibility(View.VISIBLE);
    }

    void hideAverage()
    {
        averageView.setVisibility(View.GONE);
    }

    /** Shows the date and time when the estimated time is over. */
    private void showEndTime(BatteryHistory history, long estimate)
    {
        BatterySample newest = history.getNewest();
        boolean chargingProblem = newest.charging
                && (isChargingStuck(history) || history.isDroppingWhileCharging());

        // The estimate is not above 0 if it is unknown or already over.
        if (estimate <= 0 || chargingProblem)
        {
            endTimeView.setVisibility(View.GONE);
            return;
        }

        SimpleDateFormat format = new SimpleDateFormat(END_TIME_FORMAT, Locale.ENGLISH);
        endTimeView.setText(format.format(new Date(newest.timeMillis + estimate)));
        endTimeView.setVisibility(View.VISIBLE);
    }

    private static boolean isChargingStuck(BatteryHistory history)
    {
        return history.getUnchangedMillis() >= CHARGING_STUCK_MILLIS;
    }

    private String getChargingText(BatteryHistory history, long estimate)
    {
        if (estimate == 0)
        {
            return resources.getString(R.string.estimate_full);
        }
        if (isChargingStuck(history))
        {
            return resources.getString(R.string.charging_stuck,
                    formatDuration(history.getUnchangedMillis()));
        }
        if (history.isDroppingWhileCharging())
        {
            return resources.getString(R.string.charging_too_weak);
        }
        if (estimate == RuntimeEstimator.UNKNOWN)
        {
            return resources.getString(R.string.charging_unknown);
        }
        return resources.getString(R.string.estimate_charging, formatDuration(estimate));
    }

    private String getDischargingText(BatteryHistory history, long estimate,
            int targetLevel)
    {
        if (estimate == RuntimeEstimator.UNKNOWN)
        {
            return getUnknownRuntimeText(history);
        }
        if (estimate == 0)
        {
            return resources.getString(R.string.estimate_target_reached, targetLevel);
        }
        return resources.getString(R.string.estimate_discharging,
                formatDuration(estimate), targetLevel);
    }

    /** Explains what the app is waiting for. */
    private String getUnknownRuntimeText(BatteryHistory history)
    {
        long unchangedMillis = history.getUnchangedMillis();
        if (unchangedMillis < MINUTE_MILLIS)
        {
            return resources.getString(R.string.runtime_unknown);
        }
        return resources.getString(R.string.runtime_unknown_unchanged,
                history.getNewest().level, formatDuration(unchangedMillis));
    }

    /** Like formatDuration, but with days if it is long enough. */
    private String formatDays(long millis)
    {
        long hours = millis / MINUTE_MILLIS / 60;
        if (hours < 24)
        {
            return formatDuration(millis);
        }
        long minutes = millis / MINUTE_MILLIS % 60;
        return resources.getString(R.string.duration_days, hours / 24, hours % 24, minutes);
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

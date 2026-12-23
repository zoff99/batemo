package app.batemo;

import java.util.ArrayList;

/**
 * The list of battery samples, sorted from oldest to newest.
 * The size is limited, so it can never use much memory.
 */
final class BatteryHistory
{
    /** With one sample every 15 minutes this is enough for 10 days. */
    static final int MAX_SAMPLES = 1000;

    /** An unchanged battery is only stored again after this time. */
    static final long MIN_INTERVAL_MILLIS = 10 * 60 * 1000L;

    private final ArrayList<BatterySample> samples = new ArrayList<>();

    int size()
    {
        return samples.size();
    }

    BatterySample get(int index)
    {
        return samples.get(index);
    }

    /** Returns the newest sample, or null if there is none. */
    BatterySample getNewest()
    {
        if (samples.isEmpty())
        {
            return null;
        }
        return samples.get(samples.size() - 1);
    }

    /**
     * Adds a new sample at the end.
     * Returns false if it was not needed, because nothing has changed.
     */
    boolean add(BatterySample sample)
    {
        removeSamplesAfter(sample.timeMillis);

        BatterySample newest = getNewest();
        if (newest != null)
        {
            boolean sameValues = newest.level == sample.level
                    && newest.charging == sample.charging;
            long age = sample.timeMillis - newest.timeMillis;
            if (sameValues && age < MIN_INTERVAL_MILLIS)
            {
                return false;
            }
        }

        samples.add(sample);
        if (samples.size() > MAX_SAMPLES)
        {
            samples.remove(0);
        }
        return true;
    }

    /**
     * If the user sets the clock back, old samples would be in the future.
     * They are removed, so that the list always stays sorted.
     */
    private void removeSamplesAfter(long timeMillis)
    {
        while (!samples.isEmpty() && getNewest().timeMillis > timeMillis)
        {
            samples.remove(samples.size() - 1);
        }
    }
}

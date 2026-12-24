package app.batemo;

import java.util.ArrayList;

/**
 * The list of battery samples, sorted from oldest to newest.
 * The size is limited, so it can never use much memory.
 */
final class BatteryHistory
{
    /** With one sample every 15 minutes this is enough for 60 days. */
    static final int MAX_SAMPLES = 60 * 24 * 4;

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

    /** Returns for how long the level and the mode have stayed the same. */
    long getUnchangedMillis()
    {
        if (samples.isEmpty())
        {
            return 0;
        }
        return getNewest().timeMillis - samples.get(getUnchangedIndex()).timeMillis;
    }

    /** Tells if the last change was a lower level, even with a charger. */
    boolean isDroppingWhileCharging()
    {
        int index = getUnchangedIndex();
        if (index < 1)
        {
            return false;
        }
        BatterySample before = samples.get(index - 1);
        return before.charging && getNewest().charging
                && before.level > getNewest().level;
    }

    /** Finds the oldest sample that is followed only by equal samples. */
    private int getUnchangedIndex()
    {
        int index = samples.size() - 1;
        while (index > 0 && samples.get(index - 1).level == getNewest().level
                && samples.get(index - 1).charging == getNewest().charging)
        {
            index--;
        }
        return index;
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

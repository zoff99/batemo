package app.batemo;

/**
 * Calculates how long it takes until the battery reaches a level.
 *
 * It looks at the newest samples first and measures how fast the level was
 * changing. It then expects that the level keeps changing at this speed.
 */
final class RuntimeEstimator
{
    /** The result if there are not enough samples yet. */
    static final long UNKNOWN = -1;

    /** Older samples are ignored once this much time was measured. */
    private static final long MAX_MEASURED_MILLIS = 12 * 60 * 60 * 1000L;

    /**
     * Once the level changed this much since the charger was plugged in or
     * out, the time before that is ignored.
     */
    private static final int ENOUGH_CHANGE = 3;

    private RuntimeEstimator()
    {
        // Only static methods, so no object is needed.
    }

    /**
     * Returns the milliseconds from the newest sample until the battery is
     * full (while charging) or until it drops to the target level.
     * Returns UNKNOWN if this can not be calculated yet.
     */
    static long estimateMillis(BatteryHistory history, int targetLevel)
    {
        BatterySample newest = history.getNewest();
        if (newest == null)
        {
            return UNKNOWN;
        }

        int missingLevel;
        if (newest.charging)
        {
            missingLevel = 100 - newest.level;
        }
        else
        {
            missingLevel = newest.level - targetLevel;
        }
        if (missingLevel <= 0)
        {
            return 0;
        }

        long measuredMillis = 0;
        int measuredChange = 0;
        for (int i = history.size() - 1; i > 0; i--)
        {
            BatterySample older = history.get(i - 1);
            BatterySample newer = history.get(i);

            if (isUsable(older, newer, newest.charging))
            {
                measuredMillis += newer.timeMillis - older.timeMillis;
                measuredChange += Math.abs(newer.level - older.level);
            }
            else if (measuredChange >= ENOUGH_CHANGE)
            {
                break;
            }

            if (measuredMillis >= MAX_MEASURED_MILLIS)
            {
                break;
            }
        }

        if (measuredChange == 0)
        {
            return UNKNOWN;
        }
        return measuredMillis * missingLevel / measuredChange;
    }

    /**
     * Only the time between two samples in the same mode as now is measured.
     */
    private static boolean isUsable(BatterySample older, BatterySample newer, boolean charging)
    {
        if (older.charging != charging || newer.charging != charging)
        {
            return false;
        }
        if (charging)
        {
            // A full battery stays at 100, this says nothing about the speed.
            return older.level < 100 && newer.level >= older.level;
        }
        return newer.level <= older.level;
    }
}

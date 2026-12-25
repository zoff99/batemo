package app.batemo;

/**
 * Learns how long the battery lasts on average.
 *
 * It only remembers two numbers: how long the battery was used without a
 * charger, and how many percent it lost in this time. The average time for
 * one percent is the first number divided by the second. The more the
 * battery is used, the less a single unusual day matters.
 */
final class AverageRuntime
{
    /** The result if the battery was not used enough yet. */
    static final long UNKNOWN = -1;

    /** Before this many percent were used, the average is too inexact. */
    static final int MIN_USED_PERCENT = 10;

    /**
     * Only about this many percent (30 full batteries) are remembered. Older
     * use slowly loses its weight, so the average follows an aging battery.
     */
    static final int MAX_USED_PERCENT = 3000;

    /** This much drop shows that the phone is not plugged in any more. */
    private static final int UNPLUGGED_DROP = 3;

    /** A longer time between two samples is not used, the clock may be wrong. */
    private static final long MAX_GAP_MILLIS = 24 * 60 * 60 * 1000L;

    private long usedMillis;
    private long usedPercent;

    AverageRuntime(long usedMillis, long usedPercent)
    {
        this.usedMillis = Math.max(0, usedMillis);
        this.usedPercent = Math.max(0, usedPercent);
    }

    long getUsedMillis()
    {
        return usedMillis;
    }

    long getUsedPercent()
    {
        return usedPercent;
    }

    /** Tells if the battery was used enough to know the average. */
    boolean isKnown()
    {
        return usedPercent >= MIN_USED_PERCENT;
    }

    /**
     * Learns from all stored samples.
     *
     * Samples of older versions can say "not charging" for a full phone that
     * is still plugged in. So after charging, nothing is learned until the
     * level has clearly dropped.
     */
    void learnAll(BatteryHistory history)
    {
        if (history.size() == 0)
        {
            return;
        }

        boolean maybePluggedIn = true;
        int chargedLevel = history.get(0).level;
        for (int i = 1; i < history.size(); i++)
        {
            BatterySample older = history.get(i - 1);
            BatterySample newer = history.get(i);
            if (newer.charging || newer.level > older.level)
            {
                maybePluggedIn = true;
                chargedLevel = newer.level;
            }
            else if (!maybePluggedIn)
            {
                learn(older, newer);
            }
            else if (newer.level <= chargedLevel - UNPLUGGED_DROP)
            {
                maybePluggedIn = false;
            }
        }
    }

    /**
     * Learns from the newest sample. The uptime is the time since the phone
     * was turned on. If the phone was off since the sample before, this time
     * is not used, because the battery was not used either.
     */
    void learnNewest(BatteryHistory history, long uptimeMillis)
    {
        if (history.size() < 2)
        {
            return;
        }
        BatterySample older = history.get(history.size() - 2);
        BatterySample newer = history.getNewest();
        if (newer.timeMillis - older.timeMillis <= uptimeMillis)
        {
            learn(older, newer);
        }
    }

    private void learn(BatterySample older, BatterySample newer)
    {
        long millis = newer.timeMillis - older.timeMillis;
        boolean charged = older.charging || newer.charging || newer.level > older.level;
        if (charged || millis > MAX_GAP_MILLIS)
        {
            return;
        }

        usedMillis += millis;
        usedPercent += older.level - newer.level;
        if (usedPercent > MAX_USED_PERCENT)
        {
            // Both numbers get smaller, so the average stays the same.
            usedMillis = usedMillis * MAX_USED_PERCENT / usedPercent;
            usedPercent = MAX_USED_PERCENT;
        }
    }

    /**
     * Returns how long a full battery lasts until the target level.
     * Returns UNKNOWN if there was not enough use yet.
     */
    long getMillis(int targetLevel)
    {
        if (!isKnown())
        {
            return UNKNOWN;
        }
        return usedMillis * (100 - targetLevel) / usedPercent;
    }
}

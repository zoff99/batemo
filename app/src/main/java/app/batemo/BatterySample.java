package app.batemo;

/**
 * One battery measurement. It can not be changed after it was created.
 */
final class BatterySample
{
    /** When it was measured, in milliseconds since 1970. */
    final long timeMillis;

    /** How full the battery was, from 0 to 100 percent. */
    final int level;

    /** True if the battery was charging (or already full on the charger). */
    final boolean charging;

    BatterySample(long timeMillis, int level, boolean charging)
    {
        this.timeMillis = timeMillis;
        this.level = Math.max(0, Math.min(100, level));
        this.charging = charging;
    }

    /**
     * Tells if the battery was charging in the time between two samples.
     */
    static boolean isChargingBetween(BatterySample older, BatterySample newer)
    {
        if (newer.level > older.level)
        {
            // The level can only rise while charging.
            return true;
        }
        return older.charging && newer.charging;
    }
}

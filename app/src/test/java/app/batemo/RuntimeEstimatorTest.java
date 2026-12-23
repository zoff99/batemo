package app.batemo;

import static org.junit.Assert.assertEquals;

import org.junit.Test;

public class RuntimeEstimatorTest
{
    private static final long HOUR = 60 * 60 * 1000L;

    private final BatteryHistory history = new BatteryHistory();

    private void add(double hours, int level, boolean charging)
    {
        history.add(new BatterySample((long) (hours * HOUR), level, charging));
    }

    @Test
    public void unknownWithoutEnoughSamples()
    {
        assertEquals(RuntimeEstimator.UNKNOWN, RuntimeEstimator.estimateMillis(history, 20));
        add(0, 80, false);
        assertEquals(RuntimeEstimator.UNKNOWN, RuntimeEstimator.estimateMillis(history, 20));
        add(1, 80, false);
        assertEquals(RuntimeEstimator.UNKNOWN, RuntimeEstimator.estimateMillis(history, 20));
    }

    @Test
    public void runtimeUntilTargetLevel()
    {
        // 5 percent per hour, 50 percent left until the target.
        add(0, 80, false);
        add(1, 75, false);
        add(2, 70, false);
        assertEquals(10 * HOUR, RuntimeEstimator.estimateMillis(history, 20));
    }

    @Test
    public void zeroWhenTargetIsReached()
    {
        add(0, 25, false);
        add(1, 20, false);
        assertEquals(0, RuntimeEstimator.estimateMillis(history, 20));
        assertEquals(0, RuntimeEstimator.estimateMillis(history, 50));
    }

    @Test
    public void timeUntilFullWhenCharging()
    {
        // The slow discharging before must not matter.
        add(0, 41, false);
        add(5, 40, false);
        add(5.1, 40, true);
        add(6.1, 80, true);
        assertEquals(HOUR / 2, RuntimeEstimator.estimateMillis(history, 20));
    }

    @Test
    public void zeroWhenFull()
    {
        add(0, 90, true);
        add(1, 100, true);
        add(9, 100, true);
        assertEquals(0, RuntimeEstimator.estimateMillis(history, 20));
    }

    @Test
    public void earlierDischargingIsUsedAfterUnplugging()
    {
        add(0, 50, false);
        add(1, 40, false);
        add(1.1, 40, true);
        add(2, 100, true);
        add(2.1, 100, false);
        assertEquals(8 * HOUR, RuntimeEstimator.estimateMillis(history, 20));
    }

    @Test
    public void unseenChargingIsIgnored()
    {
        add(0, 60, false);
        add(1, 50, false);
        add(3, 90, false);
        add(4, 80, false);
        assertEquals(6 * HOUR, RuntimeEstimator.estimateMillis(history, 20));
    }
}

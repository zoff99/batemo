package app.batemo;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

public class BatteryHistoryTest
{
    private static final long MINUTE = 60 * 1000L;

    private final BatteryHistory history = new BatteryHistory();

    @Test
    public void emptyHistoryHasNoNewestSample()
    {
        assertEquals(0, history.size());
        assertNull(history.getNewest());
    }

    @Test
    public void unchangedSampleIsOnlyStoredAfterSomeTime()
    {
        assertTrue(history.add(new BatterySample(0, 50, false)));
        assertFalse(history.add(new BatterySample(MINUTE, 50, false)));
        assertTrue(history.add(new BatterySample(10 * MINUTE, 50, false)));
    }

    @Test
    public void changedSampleIsStoredAtOnce()
    {
        history.add(new BatterySample(0, 50, false));
        assertTrue(history.add(new BatterySample(1, 49, false)));
        assertTrue(history.add(new BatterySample(2, 49, true)));
        assertEquals(3, history.size());
    }

    @Test
    public void oldestSamplesAreRemovedWhenFull()
    {
        for (int i = 0; i < BatteryHistory.MAX_SAMPLES + 5; i++)
        {
            history.add(new BatterySample(i * 15 * MINUTE, 50, false));
        }
        assertEquals(BatteryHistory.MAX_SAMPLES, history.size());
        assertEquals(5 * 15 * MINUTE, history.get(0).timeMillis);
    }

    @Test
    public void samplesFromTheFutureAreRemoved()
    {
        history.add(new BatterySample(100 * MINUTE, 50, false));
        history.add(new BatterySample(200 * MINUTE, 40, false));
        history.add(new BatterySample(150 * MINUTE, 45, false));
        assertEquals(2, history.size());
        assertEquals(45, history.getNewest().level);
    }

    @Test
    public void wrongLevelIsCorrected()
    {
        assertEquals(100, new BatterySample(0, 500, false).level);
        assertEquals(0, new BatterySample(0, -1, false).level);
    }

    @Test
    public void risingLevelMeansCharging()
    {
        BatterySample low = new BatterySample(0, 20, false);
        BatterySample high = new BatterySample(1, 80, false);
        assertTrue(BatterySample.isChargingBetween(low, high));
        assertFalse(BatterySample.isChargingBetween(high, low));
    }

    @Test
    public void unchangedTimeStartsAtTheLastChange()
    {
        assertEquals(0, history.getUnchangedMillis());
        history.add(new BatterySample(0, 51, false));
        assertEquals(0, history.getUnchangedMillis());
        history.add(new BatterySample(15 * MINUTE, 50, false));
        history.add(new BatterySample(30 * MINUTE, 50, false));
        history.add(new BatterySample(45 * MINUTE, 50, false));
        assertEquals(30 * MINUTE, history.getUnchangedMillis());
        history.add(new BatterySample(50 * MINUTE, 50, true));
        assertEquals(0, history.getUnchangedMillis());
    }

    @Test
    public void droppingWhileChargingIsDetected()
    {
        assertFalse(history.isDroppingWhileCharging());
        history.add(new BatterySample(0, 50, false));
        history.add(new BatterySample(15 * MINUTE, 49, true));
        assertFalse(history.isDroppingWhileCharging());
        history.add(new BatterySample(30 * MINUTE, 48, true));
        history.add(new BatterySample(45 * MINUTE, 48, true));
        assertTrue(history.isDroppingWhileCharging());
        history.add(new BatterySample(60 * MINUTE, 49, true));
        assertFalse(history.isDroppingWhileCharging());
    }
}

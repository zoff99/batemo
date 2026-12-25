package app.batemo;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

import java.util.Random;

public class AverageRuntimeTest
{
    private static final long MINUTE = 60 * 1000L;
    private static final long HOUR = 60 * MINUTE;
    private static final long LONG_UPTIME = 1000 * HOUR;

    private final BatteryHistory history = new BatteryHistory();
    private final AverageRuntime average = new AverageRuntime(0, 0);

    private void add(double hours, int level, boolean charging)
    {
        history.add(new BatterySample((long) (hours * HOUR), level, charging));
        average.learnNewest(history, LONG_UPTIME);
    }

    @Test
    public void unknownWithoutEnoughUse()
    {
        assertEquals(AverageRuntime.UNKNOWN, average.getMillis(20));
        add(0, 100, false);
        add(9, 91, false);
        assertEquals(AverageRuntime.UNKNOWN, average.getMillis(20));
        add(10, 90, false);
        assertEquals(80 * HOUR, average.getMillis(20));
    }

    @Test
    public void targetLevelChangesTheResult()
    {
        add(0, 100, false);
        add(10, 80, false);
        assertEquals(50 * HOUR, average.getMillis(0));
        assertEquals(25 * HOUR, average.getMillis(50));
    }

    @Test
    public void chargingIsNotUsed()
    {
        add(0, 100, false);
        add(10, 80, false);
        add(11, 79, true);
        add(12, 100, true);
        add(20, 100, true);
        add(21, 100, false);
        add(31, 80, false);
        assertEquals(20 * HOUR, average.getUsedMillis());
        assertEquals(40, average.getUsedPercent());
    }

    @Test
    public void unseenChargingIsNotUsed()
    {
        add(0, 50, false);
        add(1, 60, false);
        assertEquals(0, average.getUsedMillis());
    }

    @Test
    public void timeWhileTurnedOffIsNotUsed()
    {
        history.add(new BatterySample(0, 50, false));
        history.add(new BatterySample(8 * HOUR, 50, false));
        average.learnNewest(history, HOUR);
        assertEquals(0, average.getUsedMillis());
        average.learnNewest(history, 9 * HOUR);
        assertEquals(8 * HOUR, average.getUsedMillis());
    }

    @Test
    public void learnsFromStoredSamples()
    {
        // Plugged in for 10 hours, but the old samples say "not charging".
        add(0, 90, true);
        add(1, 100, true);
        add(2, 100, false);
        add(11, 100, false);
        add(12, 97, false);
        add(22, 77, false);

        AverageRuntime other = new AverageRuntime(0, 0);
        other.learnAll(history);
        assertEquals(10 * HOUR, other.getUsedMillis());
        assertEquals(20, other.getUsedPercent());
        assertTrue(other.isKnown());
    }

    @Test
    public void emptyHistoryTeachesNothing()
    {
        average.learnAll(history);
        assertEquals(0, average.getUsedMillis());
        assertFalse(average.isKnown());
    }

    @Test
    public void oldUseLosesItsWeight()
    {
        // The battery got worse: 1 hour per percent before, now half of it.
        AverageRuntime old = new AverageRuntime(
                AverageRuntime.MAX_USED_PERCENT * HOUR, AverageRuntime.MAX_USED_PERCENT);
        assertEquals(100 * HOUR, old.getMillis(0));

        BatteryHistory battery = new BatteryHistory();
        for (int i = 0; i < 200; i++)
        {
            battery.add(new BatterySample(i * 100 * HOUR, 100, false));
            old.learnNewest(battery, 0);
            battery.add(new BatterySample(i * 100 * HOUR + 20 * HOUR, 60, false));
            old.learnNewest(battery, LONG_UPTIME);
        }
        assertEquals(AverageRuntime.MAX_USED_PERCENT, old.getUsedPercent());
        assertEquals(50, old.getMillis(0) / (double) HOUR, 5);
    }

    /**
     * Simulates phones with very different use from hour to hour and checks
     * that the error gets smaller with time.
     */
    @Test
    public void getsMoreExactWithTime()
    {
        double errorAfterOneDay = getSimulatedError(1);
        double errorAfterTwoWeeks = getSimulatedError(14);
        double errorAfterTwoMonths = getSimulatedError(60);

        assertTrue(errorAfterTwoWeeks < errorAfterOneDay / 2);
        assertTrue(errorAfterTwoMonths < errorAfterTwoWeeks);
        assertTrue(errorAfterTwoMonths < 5);
    }

    /** Returns the average error of 200 simulated phones in percent. */
    private static double getSimulatedError(int days)
    {
        int phones = 200;
        double sum = 0;
        for (int phone = 0; phone < phones; phone++)
        {
            sum += getErrorOfOnePhone(new Random(phone), days);
        }
        return sum / phones;
    }

    private static double getErrorOfOnePhone(Random random, int days)
    {
        BatteryHistory battery = new BatteryHistory();
        AverageRuntime learned = new AverageRuntime(0, 0);
        double level = 100;
        double percentPerHour = 0;
        boolean charging = false;

        for (int quarter = 0; quarter < days * 24 * 4; quarter++)
        {
            if (quarter % 4 == 0)
            {
                // From 0 to 10, so the true average is 5 percent per hour.
                percentPerHour = random.nextDouble() * 10;
            }
            level += charging ? 15 : -percentPerHour / 4;
            if (level < 25)
            {
                charging = true;
            }
            if (level >= 100)
            {
                level = 100;
                charging = false;
            }
            battery.add(new BatterySample(quarter * 15 * MINUTE, (int) level, charging));
            learned.learnNewest(battery, LONG_UPTIME);
        }

        double trueHours = 80 / 5.0;
        double learnedHours = learned.getMillis(20) / (double) HOUR;
        return Math.abs(learnedHours - trueHours) / trueHours * 100;
    }
}

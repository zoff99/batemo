package app.batemo;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import android.os.SystemClock;
import android.view.MotionEvent;
import android.view.View;
import android.widget.ImageView;
import android.widget.TextView;

import app.cash.paparazzi.DeviceConfig;
import app.cash.paparazzi.Paparazzi;

import com.android.resources.ScreenOrientation;

import org.junit.Before;
import org.junit.Rule;
import org.junit.Test;

import java.util.Locale;
import java.util.TimeZone;

/**
 * Renders the screens to pictures, without a phone or emulator.
 * Run "./gradlew recordPaparazziDebug" to create them.
 */
public class ScreenshotTest
{
    private static final long MINUTE = 60 * 1000L;

    /** 2026-01-05 08:00 UTC, a Monday. */
    private static final long START = 1767600000000L;

    @Rule
    public final Paparazzi paparazzi = new Paparazzi();

    private final BatteryHistory history = new BatteryHistory();
    private long now = START;

    @Before
    public void useSameTimeFormatEverywhere()
    {
        TimeZone.setDefault(TimeZone.getTimeZone("UTC"));
        Locale.setDefault(Locale.US);
        useDevice(DeviceConfig.NEXUS_5);
    }

    /** Adds samples every 15 minutes until the level is reached. */
    private void addUntil(int endLevel, double percentPerSample, boolean charging)
    {
        double level = history.size() == 0 ? 100 : history.getNewest().level;
        while (level != endLevel)
        {
            if (charging)
            {
                level = Math.min(endLevel, level + percentPerSample);
            }
            else
            {
                level = Math.max(endLevel, level - percentPerSample);
            }
            now += 15 * MINUTE;
            history.add(new BatterySample(now, (int) Math.round(level), charging));
        }
    }

    private void addThreeDays()
    {
        for (int day = 0; day < 3; day++)
        {
            addUntil(65, 1.5, false);
            addUntil(35, 0.6, false);
            addUntil(100, 9, true);
        }
        addUntil(73, 1.2, false);
    }

    private View showMain(int targetLevel)
    {
        View root = paparazzi.inflate(R.layout.activity_main);
        root.setBackgroundResource(R.color.background);
        MainScreen screen = new MainScreen(root);
        screen.show(history, targetLevel);

        screen.showAverage(learnAverage(), targetLevel);
        return root;
    }

    /** Learns like the app does: after each sample. */
    private AverageRuntime learnAverage()
    {
        AverageRuntime average = new AverageRuntime(0, 0);
        BatteryHistory learned = new BatteryHistory();
        for (int i = 0; i < history.size(); i++)
        {
            learned.add(history.get(i));
            average.learnNewest(learned, Long.MAX_VALUE);
        }
        return average;
    }

    private static String getText(View root, int id)
    {
        return ((TextView) root.findViewById(id)).getText().toString();
    }

    private static void assertEndTimeIsHidden(View root)
    {
        assertEquals(View.GONE, root.findViewById(R.id.end_time).getVisibility());
    }

    @Test
    public void mainDischarging()
    {
        addThreeDays();
        View root = showMain(20);
        paparazzi.snapshot(root);
        assertEquals("73 %", getText(root, R.id.level));
        assertEquals("Discharging", getText(root, R.id.state));
        assertEquals("11 h 12 min until 20 %", getText(root, R.id.estimate));
        assertEquals("Thu. 08.01.2026 14:27", getText(root, R.id.end_time));
        assertEquals("22 h 6 min", getText(root, R.id.average_time));
        assertEquals("100 % to 20 %", getText(root, R.id.average_range));
    }

    @Test
    public void mainCharging()
    {
        addThreeDays();
        addUntil(40, 1.5, false);
        addUntil(70, 8, true);
        View root = showMain(20);
        paparazzi.snapshot(root);
        assertEquals("Charging", getText(root, R.id.state));
        assertEquals("Thu. 08.01.2026 10:46", getText(root, R.id.end_time));
    }

    @Test
    public void mainFull()
    {
        addThreeDays();
        addUntil(100, 9, true);
        View root = showMain(20);
        paparazzi.snapshot(root);
        assertEquals("Fully charged", getText(root, R.id.estimate));
        assertEndTimeIsHidden(root);
    }

    @Test
    public void mainFirstStart()
    {
        history.add(new BatterySample(now, 57, false));
        View root = showMain(20);
        paparazzi.snapshot(root);
        assertEquals("Runtime is shown after the level drops by 1 %",
                getText(root, R.id.estimate));
        assertEquals("learning, 0 of 10 %", getText(root, R.id.average_time));
        assertEndTimeIsHidden(root);
    }

    @Test
    public void mainWaitingForFirstDrop()
    {
        history.add(new BatterySample(now, 57, false));
        history.add(new BatterySample(now + 45 * MINUTE, 57, false));
        View root = showMain(20);
        paparazzi.snapshot(root);
        assertEquals("Still at 57 % after 45 min. "
                + "Runtime is shown after the level drops by 1 %",
                getText(root, R.id.estimate));
        assertEndTimeIsHidden(root);
    }

    @Test
    public void mainChargingJustStarted()
    {
        history.add(new BatterySample(now, 57, true));
        View root = showMain(20);
        paparazzi.snapshot(root);
        assertEquals("Time is shown after the level rises by 1 %",
                getText(root, R.id.estimate));
        assertEndTimeIsHidden(root);
    }

    @Test
    public void mainChargingStuck()
    {
        addThreeDays();
        addUntil(80, 5, true);
        history.add(new BatterySample(now + 90 * MINUTE, 80, true));
        View root = showMain(20);
        paparazzi.snapshot(root);
        assertEquals("No change for 1 h 30 min. "
                + "Charging may be paused, or the charger is too weak",
                getText(root, R.id.estimate));
        assertEndTimeIsHidden(root);
    }

    @Test
    public void mainChargerTooWeak()
    {
        addThreeDays();
        history.add(new BatterySample(now + 15 * MINUTE, 73, true));
        history.add(new BatterySample(now + 30 * MINUTE, 72, true));
        View root = showMain(20);
        paparazzi.snapshot(root);
        assertEquals("The level drops while charging. The charger may be too weak",
                getText(root, R.id.estimate));
        assertEndTimeIsHidden(root);
    }

    @Test
    public void mainWithoutSamples()
    {
        paparazzi.snapshot(showMain(20));
    }

    @Test
    public void mainLandscape()
    {
        useDevice(turnToLandscape(DeviceConfig.NEXUS_5));
        addThreeDays();
        paparazzi.snapshot(showMain(20));
    }

    @Test
    public void mainSmallPhone()
    {
        useDevice(DeviceConfig.NEXUS_4);
        addThreeDays();
        paparazzi.snapshot(showMain(20));
    }

    @Test
    public void mainLargeText()
    {
        addThreeDays();
        float[] textSizes = {1.3f, 1.5f, 2.0f};
        for (float textSize : textSizes)
        {
            useDevice(withTextSize(DeviceConfig.NEXUS_5, textSize));
            paparazzi.snapshot(showMain(20), "size_" + textSize);
        }
    }

    @Test
    public void mainAverageOfSomeDays()
    {
        addThreeDays();
        View root = paparazzi.inflate(R.layout.activity_main);
        root.setBackgroundResource(R.color.background);
        MainScreen screen = new MainScreen(root);
        screen.show(history, 20);

        // 29 minutes per percent
        screen.showAverage(new AverageRuntime(2900 * MINUTE, 100), 20);
        paparazzi.snapshot(root, "on");
        assertEquals("1 d 14 h 40 min", getText(root, R.id.average_time));

        screen.hideAverage();
        paparazzi.snapshot(root, "off");
        assertEquals(View.GONE, root.findViewById(R.id.average).getVisibility());
    }

    @Test
    public void mainManyDays()
    {
        for (int i = 0; i < 20; i++)
        {
            addThreeDays();
        }
        View root = showMain(20);
        paparazzi.snapshot(root, "at_first");

        View graph = root.findViewById(R.id.graph);
        for (int i = 0; i < 5; i++)
        {
            pinch(graph, 900, 200);
        }
        paparazzi.snapshot(root, "zoomed_out");
    }

    @Test
    public void mainPinchZoom()
    {
        addThreeDays();
        View root = showMain(20);
        paparazzi.snapshot(root, "before");

        // Two fingers move apart, so a smaller part is visible.
        View graph = root.findViewById(R.id.graph);
        pinch(graph, 200, 800);
        paparazzi.snapshot(root, "zoomed_in");

        // Two fingers move together, so more of the time line is visible.
        pinch(graph, 800, 500);
        paparazzi.snapshot(root, "zoomed_out");
    }

    @Test
    public void mainResetZoom()
    {
        addThreeDays();
        View root = paparazzi.inflate(R.layout.activity_main);
        root.setBackgroundResource(R.color.background);
        MainScreen screen = new MainScreen(root);
        screen.show(history, 20);
        paparazzi.snapshot(root, "before");
        pinch(root.findViewById(R.id.graph), 200, 800);

        // This happens when the app is opened again.
        screen.resetZoom();
        screen.show(history, 20);
        paparazzi.snapshot(root, "after");
    }

    @Test
    public void icon()
    {
        ImageView view = new ImageView(paparazzi.getContext());
        view.setBackgroundResource(R.color.icon_background);
        view.setImageResource(R.drawable.ic_launcher_foreground);
        paparazzi.snapshot(view);
    }

    @Test
    public void settings()
    {
        View root = paparazzi.inflate(R.layout.activity_settings);
        root.setBackgroundResource(R.color.background);
        new SettingsScreen(root, 20, true);
        paparazzi.snapshot(root);
    }

    @Test
    public void settingsLandscape()
    {
        useDevice(turnToLandscape(DeviceConfig.NEXUS_5));
        settings();
    }

    @Test
    public void settingsButtonsChangeByOne()
    {
        View root = paparazzi.inflate(R.layout.activity_settings);
        SettingsScreen screen = new SettingsScreen(root, 98, true);
        View minus = root.findViewById(R.id.target_minus);
        View plus = root.findViewById(R.id.target_plus);

        plus.performClick();
        assertEquals(99, screen.getTargetLevel());
        assertEquals("99 %", getText(root, R.id.target_text));
        plus.performClick();
        assertEquals(99, screen.getTargetLevel());

        for (int i = 0; i < 100; i++)
        {
            minus.performClick();
        }
        assertEquals(0, screen.getTargetLevel());
        assertEquals("0 %", getText(root, R.id.target_text));
    }

    @Test
    public void settingsAverageCanBeTurnedOff()
    {
        View root = paparazzi.inflate(R.layout.activity_settings);
        SettingsScreen screen = new SettingsScreen(root, 20, true);
        assertTrue(screen.isAverageEnabled());
        root.findViewById(R.id.average_switch).performClick();
        assertFalse(screen.isAverageEnabled());
    }

    private void useDevice(DeviceConfig device)
    {
        paparazzi.unsafeUpdateConfig(device, "AppTheme", null);
    }

    /** Swaps width and height, everything else stays the same. */
    private static DeviceConfig turnToLandscape(DeviceConfig device)
    {
        return change(device, device.getScreenHeight(), device.getScreenWidth(),
                ScreenOrientation.LANDSCAPE, device.getFontScale());
    }

    /** Changes the text size. 1 is normal, 2 is twice as large. */
    private static DeviceConfig withTextSize(DeviceConfig device, float textSize)
    {
        return change(device, device.getScreenWidth(), device.getScreenHeight(),
                device.getOrientation(), textSize);
    }

    private static DeviceConfig change(DeviceConfig device, int width, int height,
            ScreenOrientation orientation, float textSize)
    {
        return device.copy(
                width,
                height,
                device.getXdpi(),
                device.getYdpi(),
                orientation,
                device.getUiMode(),
                device.getNightMode(),
                device.getDensity(),
                textSize,
                device.getLayoutDirection(),
                device.getLocale(),
                device.getRatio(),
                device.getSize(),
                device.getKeyboard(),
                device.getTouchScreen(),
                device.getKeyboardState(),
                device.getSoftButtons(),
                device.getNavigation(),
                device.getScreenRound());
    }

    /** Changes the distance between two fingers on the view. */
    private static void pinch(View view, float startDistance, float endDistance)
    {
        int steps = 10;
        long downTime = SystemClock.uptimeMillis();
        sendTouch(view, downTime, 0, MotionEvent.ACTION_DOWN, 1, startDistance);

        int secondFinger = 1 << MotionEvent.ACTION_POINTER_INDEX_SHIFT;
        sendTouch(view, downTime, 0, MotionEvent.ACTION_POINTER_DOWN | secondFinger,
                2, startDistance);
        for (int i = 1; i <= steps; i++)
        {
            float distance = startDistance + (endDistance - startDistance) * i / steps;
            sendTouch(view, downTime, i, MotionEvent.ACTION_MOVE, 2, distance);
        }
        sendTouch(view, downTime, steps, MotionEvent.ACTION_POINTER_UP | secondFinger,
                2, endDistance);
        sendTouch(view, downTime, steps, MotionEvent.ACTION_UP, 1, endDistance);
    }

    private static void sendTouch(View view, long downTime, int step, int action,
            int fingers, float distance)
    {
        MotionEvent.PointerProperties[] ids = new MotionEvent.PointerProperties[fingers];
        MotionEvent.PointerCoords[] positions = new MotionEvent.PointerCoords[fingers];
        for (int i = 0; i < fingers; i++)
        {
            ids[i] = new MotionEvent.PointerProperties();
            ids[i].id = i;
            positions[i] = new MotionEvent.PointerCoords();
            positions[i].x = 500 + (i == 0 ? -distance / 2 : distance / 2);
            positions[i].y = 300;
        }

        long eventTime = downTime + step * 16;
        MotionEvent event = MotionEvent.obtain(downTime, eventTime, action, fingers,
                ids, positions, 0, 0, 1, 1, 0, 0, 0, 0);
        view.dispatchTouchEvent(event);
        event.recycle();
    }
}

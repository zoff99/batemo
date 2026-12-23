package app.batemo;

import static org.junit.Assert.assertEquals;

import org.junit.Before;
import org.junit.Test;

public class GraphRangeTest
{
    private static final long HOUR = 60 * 60 * 1000L;

    private final GraphRange range = new GraphRange();

    @Before
    public void setTenDaysOfData()
    {
        range.setData(0, 240 * HOUR);
    }

    private void assertRange(long startHour, long endHour)
    {
        assertEquals(startHour * HOUR, range.getStart());
        assertEquals(endHour * HOUR, range.getEnd());
    }

    @Test
    public void newestDayIsShownFirst()
    {
        assertRange(216, 240);
        range.setData(0, 250 * HOUR);
        assertRange(226, 250);
    }

    @Test
    public void shortHistoryIsShownCompletely()
    {
        range.setData(100 * HOUR, 105 * HOUR);
        assertRange(100, 105);
    }

    @Test
    public void singleSampleStillHasAVisibleRange()
    {
        range.setData(100 * HOUR, 100 * HOUR);
        assertEquals(GraphRange.MIN_SPAN, range.getEnd() - range.getStart());
    }

    @Test
    public void zoomKeepsTheFocusInPlace()
    {
        range.zoom(2, 0.5f);
        assertRange(222, 234);
        range.zoom(0.5f, 0.5f);
        assertRange(216, 240);
    }

    @Test
    public void zoomIsLimited()
    {
        range.zoom(1000000, 0.5f);
        assertEquals(GraphRange.MIN_SPAN, range.getEnd() - range.getStart());
        range.zoom(0.000001f, 0.5f);
        assertRange(0, 240);
    }

    @Test
    public void wrongZoomFactorIsIgnored()
    {
        range.zoom(0, 0.5f);
        range.zoom(-1, 0.5f);
        range.zoom(Float.NaN, 0.5f);
        assertRange(216, 240);
    }

    @Test
    public void moveStopsAtTheEnds()
    {
        range.move(-0.5f);
        assertRange(204, 228);
        range.move(-1000);
        assertRange(0, 24);
        range.move(1000);
        assertRange(216, 240);
    }

    @Test
    public void newDataKeepsTheZoomOfTheUser()
    {
        range.move(-0.5f);
        range.setData(0, 250 * HOUR);
        assertRange(204, 228);
        range.reset();
        assertRange(226, 250);
    }
}

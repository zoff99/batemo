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

    /** Zooms out, so that all data is visible. */
    private void zoomOut()
    {
        range.zoom(0.01f, 0.5f);
        assertRange(0, 240);
    }

    /** Zooms in to the hours 180 to 240 and then moves to 90 to 150. */
    private void zoomAndMove()
    {
        zoomOut();
        range.zoom(4, 1);
        assertRange(180, 240);
        range.move(-1.5f);
        assertRange(90, 150);
    }

    @Test
    public void newestFourDaysAreShownFirst()
    {
        assertRange(144, 240);
        range.setData(0, 250 * HOUR);
        assertRange(154, 250);
    }

    @Test
    public void shortHistoryIsShownCompletely()
    {
        range.setData(100 * HOUR, 105 * HOUR);
        assertRange(100, 105);
        range.setData(100 * HOUR, 106 * HOUR);
        assertRange(100, 106);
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
        zoomOut();
        range.zoom(2, 0.5f);
        assertRange(60, 180);
        range.zoom(0.5f, 0.5f);
        assertRange(0, 240);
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
        assertRange(144, 240);
    }

    @Test
    public void moveStopsAtTheEnds()
    {
        zoomAndMove();
        range.move(-1000);
        assertRange(0, 60);
        range.move(1000);
        assertRange(180, 240);
    }

    @Test
    public void newDataKeepsTheZoomOfTheUser()
    {
        zoomAndMove();
        range.setData(0, 250 * HOUR);
        assertRange(90, 150);
    }

    @Test
    public void resetShowsTheNewestFourDays()
    {
        zoomAndMove();
        range.reset();
        assertRange(144, 240);
        zoomOut();
        range.reset();
        assertRange(144, 240);
    }

    @Test
    public void newDataStaysVisibleAfterZoomingOutCompletely()
    {
        zoomOut();
        range.setData(0, 250 * HOUR);
        assertRange(0, 250);
    }
}

package app.batemo;

/**
 * The part of the time line that is visible in the graph.
 * All times are in milliseconds since 1970.
 */
final class GraphRange
{
    /** The user can not zoom in further than this. */
    static final long MIN_SPAN = 30 * 60 * 1000L;

    private long dataStart = 0;
    private long dataEnd = MIN_SPAN;
    private long start = 0;
    private long end = MIN_SPAN;
    private boolean changedByUser = false;

    long getStart()
    {
        return start;
    }

    long getEnd()
    {
        return end;
    }

    /** Sets the time of the oldest and the newest sample. */
    void setData(long oldestMillis, long newestMillis)
    {
        dataEnd = newestMillis;
        dataStart = Math.min(oldestMillis, newestMillis - MIN_SPAN);

        if (changedByUser)
        {
            show(start, end - start);
        }
        else
        {
            reset();
        }
    }

    /** Goes back to the default: everything is visible. */
    void reset()
    {
        changedByUser = false;
        show(dataStart, dataEnd - dataStart);
    }

    /**
     * Zooms in (factor above 1) or out (factor below 1).
     * The focus is the point that stays in place, from 0 (left) to 1 (right).
     */
    void zoom(float factor, float focus)
    {
        if (Float.isNaN(factor) || factor <= 0)
        {
            return;
        }

        long span = end - start;
        long focusMillis = start + (long) (span * focus);
        long newSpan = limitSpan((long) (span / factor));
        show(focusMillis - (long) (newSpan * focus), newSpan);
        changedByUser = !isEverythingVisible();
    }

    /** Moves by a part of the visible width. 1 is the full width. */
    void move(float part)
    {
        long span = end - start;
        show(start + (long) (span * part), span);
        changedByUser = !isEverythingVisible();
    }

    private boolean isEverythingVisible()
    {
        return start == dataStart && end == dataEnd;
    }

    private long limitSpan(long span)
    {
        return Math.max(MIN_SPAN, Math.min(dataEnd - dataStart, span));
    }

    /** Shows the wanted part, but never anything outside of the data. */
    private void show(long wantedStart, long wantedSpan)
    {
        long span = limitSpan(wantedSpan);
        long latestStart = dataEnd - span;
        start = Math.max(dataStart, Math.min(latestStart, wantedStart));
        end = start + span;
    }
}

package app.batemo;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.text.format.DateUtils;
import android.util.AttributeSet;
import android.util.TypedValue;
import android.view.GestureDetector;
import android.view.MotionEvent;
import android.view.ScaleGestureDetector;
import android.view.View;

/**
 * Shows the battery level over time as a line.
 *
 * All objects are created before drawing. This way onDraw() needs no new
 * memory and stays fast.
 */
public final class BatteryGraphView extends View
{
    /** In a longer time, the same day of the week could be there twice. */
    private static final long MAX_WEEKDAY_SPAN = 6 * DateUtils.DAY_IN_MILLIS;

    private final GraphRange range = new GraphRange();
    private final Paint linePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint gridPaint = new Paint();
    private final Paint textPaint = new Paint(Paint.ANTI_ALIAS_FLAG);

    private final int chargingColor;
    private final int dischargingColor;
    private final int gridColor;
    private final int targetColor;

    /** The space between the labels and the graph. */
    private final float gap;

    private final ScaleGestureDetector zoomDetector;
    private final GestureDetector moveDetector;

    private BatteryHistory history = new BatteryHistory();
    private int targetLevel = 0;
    private String startLabel = "";
    private String middleLabel = "";
    private String endLabel = "";

    // The edges of the area with the lines, without the labels around it.
    private float left;
    private float top;
    private float right;
    private float bottom;

    public BatteryGraphView(Context context, AttributeSet attributes)
    {
        super(context, attributes);

        chargingColor = getResources().getColor(R.color.charging);
        dischargingColor = getResources().getColor(R.color.discharging);
        gridColor = getResources().getColor(R.color.grid);
        targetColor = getResources().getColor(R.color.target);
        gap = toPixels(TypedValue.COMPLEX_UNIT_DIP, 6);

        linePaint.setStrokeWidth(toPixels(TypedValue.COMPLEX_UNIT_DIP, 2.5f));
        linePaint.setStrokeCap(Paint.Cap.ROUND);
        gridPaint.setStrokeWidth(toPixels(TypedValue.COMPLEX_UNIT_DIP, 1));
        textPaint.setTextSize(Math.min(toPixels(TypedValue.COMPLEX_UNIT_SP, 12),
                getResources().getDimension(R.dimen.graph_max_text_size)));
        textPaint.setColor(getResources().getColor(R.color.text_weak));

        zoomDetector = new ScaleGestureDetector(context, new ZoomListener());
        zoomDetector.setQuickScaleEnabled(false);
        moveDetector = new GestureDetector(context, new MoveListener());
    }

    private float toPixels(int unit, float value)
    {
        return TypedValue.applyDimension(unit, value, getResources().getDisplayMetrics());
    }

    /** Sets what the graph shows. */
    void show(BatteryHistory newHistory, int newTargetLevel)
    {
        history = newHistory;
        targetLevel = newTargetLevel;
        if (history.size() > 0)
        {
            range.setData(history.get(0).timeMillis, history.getNewest().timeMillis);
        }
        onRangeChanged();
    }

    /** Zooms out, so that all data is visible. */
    void resetZoom()
    {
        range.reset();
        onRangeChanged();
    }

    /** Has to be called after every change of the visible range. */
    private void onRangeChanged()
    {
        if (history.size() > 0)
        {
            long middle = range.getStart() + (range.getEnd() - range.getStart()) / 2;
            startLabel = formatTime(range.getStart());
            middleLabel = formatTime(middle);
            endLabel = formatTime(range.getEnd());
        }
        invalidate();
    }

    /** Example: "Mon, 14:30", or "Dec 28" if many days are visible. */
    private String formatTime(long timeMillis)
    {
        int flags = DateUtils.FORMAT_SHOW_TIME
                | DateUtils.FORMAT_SHOW_WEEKDAY
                | DateUtils.FORMAT_ABBREV_WEEKDAY;
        if (range.getEnd() - range.getStart() > MAX_WEEKDAY_SPAN)
        {
            flags = DateUtils.FORMAT_SHOW_DATE
                    | DateUtils.FORMAT_ABBREV_MONTH
                    | DateUtils.FORMAT_NO_YEAR;
        }
        return DateUtils.formatDateTime(getContext(), timeMillis, flags);
    }

    @Override
    protected void onSizeChanged(int width, int height, int oldWidth, int oldHeight)
    {
        super.onSizeChanged(width, height, oldWidth, oldHeight);
        float textHeight = textPaint.getTextSize();
        left = textPaint.measureText("100") + gap;
        top = textHeight;
        right = width - gap;
        bottom = height - textHeight - 2 * gap;
    }

    @Override
    protected void onDraw(Canvas canvas)
    {
        super.onDraw(canvas);
        if (right <= left || bottom <= top)
        {
            // There is not enough space to draw anything.
            return;
        }

        drawLevelLine(canvas, 0, gridColor);
        drawLevelLine(canvas, 50, gridColor);
        drawLevelLine(canvas, 100, gridColor);
        drawLevelLine(canvas, targetLevel, targetColor);
        drawLevelLabels(canvas);
        drawTimeLabels(canvas);
        drawHistory(canvas);
    }

    private void drawLevelLine(Canvas canvas, int level, int color)
    {
        gridPaint.setColor(color);
        canvas.drawLine(left, getY(level), right, getY(level), gridPaint);
    }

    private void drawLevelLabels(Canvas canvas)
    {
        // Moves the text down, so that its middle is on the line.
        float offset = textPaint.getTextSize() / 3;
        textPaint.setTextAlign(Paint.Align.RIGHT);
        canvas.drawText("0", left - gap, getY(0) + offset, textPaint);
        canvas.drawText("50", left - gap, getY(50) + offset, textPaint);
        canvas.drawText("100", left - gap, getY(100) + offset, textPaint);
    }

    private void drawTimeLabels(Canvas canvas)
    {
        float y = getHeight() - gap;
        textPaint.setTextAlign(Paint.Align.LEFT);
        canvas.drawText(startLabel, left, y, textPaint);
        textPaint.setTextAlign(Paint.Align.RIGHT);
        canvas.drawText(endLabel, right, y, textPaint);
        if (hasSpaceForMiddleLabel())
        {
            textPaint.setTextAlign(Paint.Align.CENTER);
            canvas.drawText(middleLabel, (left + right) / 2, y, textPaint);
        }
    }

    /** With large text, the middle label would cover the other two. */
    private boolean hasSpaceForMiddleLabel()
    {
        float sideWidth = Math.max(textPaint.measureText(startLabel),
                textPaint.measureText(endLabel));
        float middleWidth = textPaint.measureText(middleLabel);
        return 2 * sideWidth + middleWidth + 2 * gap <= right - left;
    }

    private void drawHistory(Canvas canvas)
    {
        // Lines that reach out of the visible range are cut off here.
        canvas.save();
        canvas.clipRect(left, 0, right, getHeight());

        for (int i = 1; i < history.size(); i++)
        {
            BatterySample older = history.get(i - 1);
            BatterySample newer = history.get(i);
            boolean visible = newer.timeMillis >= range.getStart()
                    && older.timeMillis <= range.getEnd();
            if (visible)
            {
                drawPart(canvas, older, newer);
            }
        }

        canvas.restore();
    }

    private void drawPart(Canvas canvas, BatterySample older, BatterySample newer)
    {
        if (BatterySample.isChargingBetween(older, newer))
        {
            linePaint.setColor(chargingColor);
        }
        else
        {
            linePaint.setColor(dischargingColor);
        }
        canvas.drawLine(getX(older.timeMillis), getY(older.level),
                getX(newer.timeMillis), getY(newer.level), linePaint);
    }

    private float getX(long timeMillis)
    {
        double span = range.getEnd() - range.getStart();
        double part = (timeMillis - range.getStart()) / span;
        return (float) (left + part * (right - left));
    }

    private float getY(int level)
    {
        return bottom - level * (bottom - top) / 100f;
    }

    @Override
    public boolean onTouchEvent(MotionEvent event)
    {
        zoomDetector.onTouchEvent(event);
        moveDetector.onTouchEvent(event);
        return true;
    }

    /** Zooms when two fingers are moved apart or together. */
    private final class ZoomListener extends ScaleGestureDetector.SimpleOnScaleGestureListener
    {
        @Override
        public boolean onScale(ScaleGestureDetector detector)
        {
            float width = right - left;
            if (width > 0)
            {
                float focus = (detector.getFocusX() - left) / width;
                focus = Math.max(0, Math.min(1, focus));
                range.zoom(detector.getScaleFactor(), focus);
                onRangeChanged();
            }
            return true;
        }
    }

    /** Moves the graph with the finger. A double tap resets the zoom. */
    private final class MoveListener extends GestureDetector.SimpleOnGestureListener
    {
        @Override
        public boolean onDown(MotionEvent event)
        {
            return true;
        }

        @Override
        public boolean onScroll(MotionEvent first, MotionEvent current,
                float distanceX, float distanceY)
        {
            float width = right - left;
            if (width > 0)
            {
                range.move(distanceX / width);
                onRangeChanged();
            }
            return true;
        }

        @Override
        public boolean onDoubleTap(MotionEvent event)
        {
            resetZoom();
            return true;
        }
    }
}

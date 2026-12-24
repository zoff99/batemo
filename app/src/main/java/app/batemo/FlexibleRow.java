package app.batemo;

import android.content.Context;
import android.util.AttributeSet;
import android.widget.LinearLayout;

/**
 * Shows its views side by side. If there is not enough space for that, they
 * are shown below each other.
 */
public final class FlexibleRow extends LinearLayout
{
    public FlexibleRow(Context context, AttributeSet attributes)
    {
        super(context, attributes);
    }

    @Override
    protected void onMeasure(int widthMeasureSpec, int heightMeasureSpec)
    {
        // First find out how wide the row would like to be.
        int noLimit = MeasureSpec.makeMeasureSpec(0, MeasureSpec.UNSPECIFIED);
        setOrientation(HORIZONTAL);
        super.onMeasure(noLimit, noLimit);

        if (getMeasuredWidth() > MeasureSpec.getSize(widthMeasureSpec))
        {
            setOrientation(VERTICAL);
        }
        super.onMeasure(widthMeasureSpec, heightMeasureSpec);
    }
}

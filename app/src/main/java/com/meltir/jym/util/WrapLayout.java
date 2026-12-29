package com.meltir.jym.util;

import android.content.Context;
import android.util.AttributeSet;
import android.view.View;
import android.widget.LinearLayout;

/** Строка с переносом: что не влезло по ширине, уходит на следующую. */
public class WrapLayout extends LinearLayout {
    public WrapLayout(Context c, AttributeSet a) { super(c, a); }

    @Override
    protected void onMeasure(int widthSpec, int heightSpec) {
        int width = MeasureSpec.getSize(widthSpec);
        setMeasuredDimension(width, arrange(width, widthSpec, heightSpec, false));
    }

    @Override
    protected void onLayout(boolean changed, int l, int t, int r, int b) {
        arrange(r - l, 0, 0, true);
    }

    private int arrange(int width, int widthSpec, int heightSpec, boolean place) {
        int x = 0, y = 0, line = 0, start = 0;
        for (int i = 0; i < getChildCount(); i++) {
            View v = getChildAt(i);
            if (v.getVisibility() == GONE) continue;
            if (!place) measureChildWithMargins(v, widthSpec, 0, heightSpec, 0);
            MarginLayoutParams p = (MarginLayoutParams) v.getLayoutParams();
            int w = v.getMeasuredWidth() + p.getMarginStart() + p.getMarginEnd();
            int h = v.getMeasuredHeight() + p.topMargin + p.bottomMargin;
            if (x + w > width && x > 0) {
                if (place) placeLine(start, i, y, line);
                y += line;
                x = 0;
                line = 0;
                start = i;
            }
            x += w;
            line = Math.max(line, h);
        }
        if (place) placeLine(start, getChildCount(), y, line);
        return y + line;
    }

    private void placeLine(int from, int to, int top, int height) {
        int x = 0;
        for (int i = from; i < to; i++) {
            View v = getChildAt(i);
            if (v.getVisibility() == GONE) continue;
            MarginLayoutParams p = (MarginLayoutParams) v.getLayoutParams();
            x += p.getMarginStart();
            int y = top + (height - v.getMeasuredHeight()) / 2;
            v.layout(x, y, x + v.getMeasuredWidth(), y + v.getMeasuredHeight());
            x += v.getMeasuredWidth() + p.getMarginEnd();
        }
    }
}

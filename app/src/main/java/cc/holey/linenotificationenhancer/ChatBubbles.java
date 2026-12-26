package cc.holey.linenotificationenhancer;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.ColorFilter;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.PixelFormat;
import android.graphics.RectF;
import android.graphics.drawable.Drawable;
import android.text.Layout;
import android.view.ViewGroup;
import android.widget.TextView;

/**
 * The reading view's chat look: message bubbles that group runs from one sender with a tail on the last
 * bubble, and a time stamp that sits inside the bubble on the last line of text when it fits.
 */
final class ChatBubbles {
    private ChatBubbles() { }

    /** Background for day labels and notes between messages. */
    static int pillColor(Context c) { return Ui.color(c, R.color.neutral_surface); }

    /** Text on {@link #pillColor}. */
    static int pillText(Context c) { return Ui.color(c, R.color.muted); }

    /**
     * A bubble shape for incoming messages. Corners that face another bubble of the same run are tighter,
     * and the last bubble of a run has a tail at its bottom-left. The tail is drawn in the left padding.
     */
    static final class Shape extends Drawable {
        private final Paint fill = new Paint(Paint.ANTI_ALIAS_FLAG), shadow = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Path path = new Path();
        private final boolean first, last;
        private final float density, tail;

        Shape(Context c, int color, boolean first, boolean last) {
            this.first = first; this.last = last;
            density = c.getResources().getDisplayMetrics().density;
            tail = TAIL_DP * density;
            fill.setColor(color);
            shadow.setColor(ColorSettings.dark(c) ? 0x33000000 : 0x1a0b2a1c);
        }

        static final float TAIL_DP = 8;

        @Override protected void onBoundsChange(android.graphics.Rect bounds) {
            path.reset();
            float d = density, big = 16 * d, small = 6 * d;
            float l = bounds.left + tail, t = bounds.top, r = bounds.right, b = bounds.bottom;
            float topLeft = first ? big : small, bottomLeft = last ? 0 : small;
            path.moveTo(l + topLeft, t);
            path.lineTo(r - big, t);
            path.arcTo(new RectF(r - 2 * big, t, r, t + 2 * big), -90, 90);
            path.lineTo(r, b - big);
            path.arcTo(new RectF(r - 2 * big, b - 2 * big, r, b), 0, 90);
            if (last) {
                // The tail: a point at the bottom-left that curves back up into the bubble's side.
                path.lineTo(bounds.left + d, b);
                path.quadTo(bounds.left - .5f * d, b, bounds.left + .8f * d, b - 1.5f * d);
                path.cubicTo(l - 2 * d, b - 5 * d, l, b - 8 * d, l, Math.max(t + topLeft, b - 18 * d));
            } else {
                path.lineTo(l + bottomLeft, b);
                path.arcTo(new RectF(l, b - 2 * bottomLeft, l + 2 * bottomLeft, b), 90, 90);
            }
            path.lineTo(l, t + topLeft);
            path.arcTo(new RectF(l, t, l + 2 * topLeft, t + 2 * topLeft), 180, 90);
            path.close();
        }

        @Override public void draw(Canvas canvas) {
            int save = canvas.save();
            canvas.translate(0, density);
            canvas.drawPath(path, shadow);
            canvas.restoreToCount(save);
            canvas.drawPath(path, fill);
        }
        @Override public void setAlpha(int alpha) { fill.setAlpha(alpha); invalidateSelf(); }
        @Override public void setColorFilter(ColorFilter filter) { fill.setColorFilter(filter); invalidateSelf(); }
        @Override public int getOpacity() { return PixelFormat.TRANSLUCENT; }
    }

    /**
     * Lays out an optional sender name, the message text, and the time. The time sits at the end of the
     * last text line when there is room, and otherwise on its own line, always at the bubble's end.
     */
    @android.annotation.SuppressLint("ViewConstructor") // Created in code with the sender, message, timestamp and width.
    static final class Content extends ViewGroup {
        private final TextView sender, body, time;
        /** An optional row under the message, such as the hint for a message LINE cut short. */
        private TextView footer;
        private final int maxWidth, gap;
        private boolean inline;

        Content(Context c, TextView sender, TextView body, TextView time, int maxWidth) {
            super(c);
            this.sender = sender; this.body = body; this.time = time; this.maxWidth = maxWidth;
            gap = Ui.dp(c, 10);
            if (sender != null) addView(sender);
            addView(body); addView(time);
        }

        /** Adds a row under the message; the time then follows that row instead. */
        void setFooter(TextView view) {
            if (footer != null) removeView(footer);
            footer = view;
            if (view != null) addView(view);
        }

        @Override protected void onMeasure(int widthSpec, int heightSpec) {
            int padH = getPaddingLeft() + getPaddingRight(), padV = getPaddingTop() + getPaddingBottom();
            int limit = MeasureSpec.getMode(widthSpec) == MeasureSpec.UNSPECIFIED ? maxWidth
                : Math.min(maxWidth, MeasureSpec.getSize(widthSpec));
            int available = Math.max(0, limit - padH);
            int atMost = MeasureSpec.makeMeasureSpec(available, MeasureSpec.AT_MOST);
            int free = MeasureSpec.makeMeasureSpec(0, MeasureSpec.UNSPECIFIED);
            time.measure(free, free);
            body.measure(atMost, free);
            int footerWidth = 0, footerHeight = 0;
            if (footer != null) { footer.measure(atMost, free); footerWidth = footer.getMeasuredWidth(); footerHeight = footer.getMeasuredHeight(); }
            TextView end = footer != null ? footer : body;
            int senderWidth = 0, senderHeight = 0;
            if (sender != null) { sender.measure(atMost, free); senderWidth = sender.getMeasuredWidth(); senderHeight = sender.getMeasuredHeight(); }
            int bodyWidth = Math.max(body.getMeasuredWidth(), footerWidth), timeWidth = time.getMeasuredWidth();
            Layout layout = end.getLayout();
            // Right-to-left text ends on the left side, so its time always takes its own line.
            float last = bodyWidth;
            boolean fits = true;
            if (layout != null && layout.getLineCount() > 0) {
                int line = layout.getLineCount() - 1;
                if (layout.getParagraphDirection(line) == Layout.DIR_RIGHT_TO_LEFT) fits = false;
                else last = layout.getLineWidth(line) + end.getTotalPaddingLeft()
                    + (footer != null ? footer.getTotalPaddingRight() : 0);
            }
            int width;
            if (fits && last + gap + timeWidth <= available) {
                width = Math.max(bodyWidth, Math.round(last) + gap + timeWidth);
                inline = true;
            } else {
                inline = false;
                width = Math.max(bodyWidth, timeWidth);
            }
            width = Math.max(width, senderWidth);
            int height = senderHeight + body.getMeasuredHeight() + footerHeight + (inline ? 0 : time.getMeasuredHeight());
            setMeasuredDimension(width + padH, height + padV);
        }

        @Override protected void onLayout(boolean changed, int left, int top, int right, int bottom) {
            int x = getPaddingLeft(), y = getPaddingTop();
            int inner = getMeasuredWidth() - getPaddingRight();
            if (sender != null) { sender.layout(x, y, x + sender.getMeasuredWidth(), y + sender.getMeasuredHeight()); y += sender.getMeasuredHeight(); }
            body.layout(x, y, x + body.getMeasuredWidth(), y + body.getMeasuredHeight());
            y += body.getMeasuredHeight();
            TextView end = body;
            if (footer != null) {
                footer.layout(x, y, x + footer.getMeasuredWidth(), y + footer.getMeasuredHeight());
                y += footer.getMeasuredHeight(); end = footer;
            }
            int timeBottom = inline ? y - (footer != null ? footer.getTotalPaddingBottom() : 0) - Math.round(end.getPaint().descent() * .25f)
                : y + time.getMeasuredHeight();
            time.layout(inner - time.getMeasuredWidth(), timeBottom - time.getMeasuredHeight(), inner, timeBottom);
        }
    }
}

package cc.holey.linenotificationenhancer;

import android.graphics.Canvas;
import android.graphics.ColorFilter;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.PixelFormat;
import android.graphics.Rect;
import android.graphics.drawable.Drawable;

/** A static circuit-board pattern behind the app's content. */
final class CircuitBackground extends Drawable {
    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Path grid = new Path();
    private final Path traces = new Path();
    private final Path contacts = new Path();
    private final float density;
    private final int fill, gridColor, traceColor;

    CircuitBackground(float density, int fill, int accent, boolean dark) {
        this.density = density;
        this.fill = fill;
        gridColor = Ui.alpha(accent, dark ? .09f : .08f);
        traceColor = Ui.alpha(accent, dark ? .26f : .22f);
        paint.setStrokeJoin(Paint.Join.ROUND);
        paint.setStrokeCap(Paint.Cap.ROUND);
    }

    @Override protected void onBoundsChange(Rect bounds) {
        grid.rewind();
        traces.rewind();
        contacts.rewind();
        float w = bounds.width() / density;
        float h = bounds.height() / density;
        for (float x = 12; x < w; x += 24) {
            grid.moveTo(x, 0);
            grid.lineTo(x, h);
        }
        for (float y = 12; y < h; y += 24) {
            grid.moveTo(0, y);
            grid.lineTo(w, y);
        }
        // Route traces from the edges into the spaces around the content.
        for (float y = 36; y < h; y += 186) {
            trace(0, y, 18, y, 42, y + 24, 76, y + 24);
            trace(0, y + 37, 23, y + 37, 44, y + 58, 56, y + 58);
            trace(w, y + 6, w - 39, y + 6, w - 68, y + 35, w - 119, y + 35);
            trace(w, y + 60, w - 25, y + 60, w - 47, y + 82, w - 74, y + 82);
        }
    }

    private void trace(float startX, float startY, float bendX, float bendY,
            float nextX, float nextY, float endX, float endY) {
        traces.moveTo(startX, startY);
        traces.lineTo(bendX, bendY);
        traces.lineTo(nextX, nextY);
        traces.lineTo(endX, endY);
        contacts.addCircle(endX, endY, 2.5f, Path.Direction.CW);
    }

    @Override public void draw(Canvas canvas) {
        Rect bounds = getBounds();
        paint.setStyle(Paint.Style.FILL);
        paint.setColor(fill);
        canvas.drawRect(bounds, paint);
        canvas.save();
        canvas.clipRect(bounds);
        canvas.translate(bounds.left, bounds.top);
        canvas.scale(density, density);
        paint.setStyle(Paint.Style.STROKE);
        paint.setStrokeWidth(.65f);
        paint.setColor(gridColor);
        canvas.drawPath(grid, paint);
        paint.setStrokeWidth(1.25f);
        paint.setColor(traceColor);
        canvas.drawPath(traces, paint);
        canvas.drawPath(contacts, paint);
        canvas.restore();
    }

    @Override public void setAlpha(int alpha) { }
    @Override public void setColorFilter(ColorFilter filter) { }
    @Override public int getOpacity() { return PixelFormat.OPAQUE; }
}

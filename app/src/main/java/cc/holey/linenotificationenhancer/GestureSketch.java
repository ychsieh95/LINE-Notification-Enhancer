package cc.holey.linenotificationenhancer;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.PorterDuff;
import android.graphics.PorterDuffColorFilter;
import android.graphics.RectF;
import android.graphics.drawable.Drawable;
import android.view.View;

/**
 * A small picture of a conversation row swiped one way, beside a swipe setting: the action's colour and
 * icon where the row has moved aside, or the row at rest when that direction is off.
 */
@android.annotation.SuppressLint("ViewConstructor") // Created in code with the swipe direction.
final class GestureSketch extends View {
    private final boolean right;
    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final RectF bounds = new RectF();
    private String action = RowGestures.NONE;
    private Drawable icon;

    GestureSketch(Context c, boolean right) {
        super(c);
        this.right = right;
        setImportantForAccessibility(IMPORTANT_FOR_ACCESSIBILITY_NO);
    }

    void show(String action) {
        this.action = action;
        if (RowGestures.NONE.equals(action)) icon = null;
        else {
            icon = getContext().getDrawable(RowGestureActions.icon(getContext(), action, new RowGestureActions.State())).mutate();
            icon.setColorFilter(new PorterDuffColorFilter(Color.WHITE, PorterDuff.Mode.SRC_IN));
        }
        invalidate();
    }

    @Override protected void onDraw(Canvas canvas) {
        float w = getWidth(), h = getHeight(), radius = Ui.dp(getContext(), 10);
        Context c = getContext();
        boolean off = RowGestures.NONE.equals(action);
        bounds.set(0, 0, w, h);
        paint.setColor(off ? Ui.color(c, R.color.neutral_surface) : RowGestureActions.fill(c, action));
        canvas.drawRoundRect(bounds, radius, radius, paint);
        float shift = off ? 0 : w * 0.45f;
        if (icon != null) {
            int size = Ui.dp(c, 16);
            int cx = (int) (right ? shift / 2 : w - shift / 2), cy = (int) (h / 2);
            icon.setBounds(cx - size / 2, cy - size / 2, cx + size / 2, cy + size / 2);
            icon.draw(canvas);
        }
        // The row, moved aside by the swipe, with an avatar dot and two lines of text.
        float left = right ? shift : -shift;
        bounds.set(left, 0, left + w, h);
        paint.setColor(Ui.color(c, R.color.surface));
        canvas.save();
        canvas.clipRect(0, 0, w, h);
        canvas.drawRoundRect(bounds, radius, radius, paint);
        paint.setColor(Ui.color(c, R.color.accent_surface));
        float dot = h * 0.22f;
        canvas.drawCircle(left + h * 0.42f, h / 2, dot, paint);
        paint.setColor(Ui.color(c, R.color.divider));
        float line = Ui.dp(c, 3);
        float textLeft = left + h * 0.78f;
        canvas.drawRoundRect(textLeft, h * 0.32f, textLeft + w * 0.42f, h * 0.32f + line, line, line, paint);
        canvas.drawRoundRect(textLeft, h * 0.58f, textLeft + w * 0.3f, h * 0.58f + line, line, line, paint);
        canvas.restore();
    }
}

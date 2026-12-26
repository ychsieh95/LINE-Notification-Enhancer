package cc.holey.linenotificationenhancer;

import android.annotation.SuppressLint;
import android.content.Context;
import android.graphics.Color;
import android.graphics.PorterDuff;
import android.graphics.PorterDuffColorFilter;
import android.view.Gravity;
import android.view.HapticFeedbackConstants;
import android.view.MotionEvent;
import android.view.VelocityTracker;
import android.view.View;
import android.view.ViewConfiguration;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;
import java.util.List;

/**
 * Wraps a list row so it can be dragged sideways. Dragging right reveals the {@code right} action at the
 * row's left edge, and dragging left reveals the {@code left} action at its right edge; a null action keeps
 * the row from running anything that way. Past the threshold, or after a quick fling, the action runs: an
 * action that {@code slidesOff} first slides the row away and must call {@link #reset()} if it is
 * cancelled; the other springs the row back and then runs. When a side has buttons, a shorter drag stops
 * the row partway with them showing; tapping one runs it, and tapping the row or dragging it back closes
 * them. Other drags spring back. Vertical drags still scroll the list.
 */
@SuppressLint("ViewConstructor")
final class SwipeRow extends FrameLayout {
    /** One action: its colour, icon, short label, and what it does. */
    static final class Action {
        final int fill, icon; final CharSequence label; final boolean slidesOff; final Runnable run;
        Action(int fill, int icon, CharSequence label, boolean slidesOff, Runnable run) {
            this.fill = fill; this.icon = icon; this.label = label; this.slidesOff = slidesOff; this.run = run;
        }
    }

    /** Told when a row stops open with its buttons showing, so others can close theirs. */
    interface Listener { void opened(SwipeRow row); }

    private final View content;
    private final View behind;
    private final FrameLayout layer;
    private final View start;
    private final View end;
    private final LinearLayout leftButtons;
    private final LinearLayout rightButtons;
    private final Action right;
    private final Action left;
    private final Listener listener;
    private final int slop;
    private final float minFling;
    private VelocityTracker tracker;
    private float downX, downY, startOffset;
    private boolean dragging, tracking, armed, settled;

    // The trays must stay on the physical edge uncovered by a left or right swipe in either layout direction.
    @SuppressLint("RtlHardcoded")
    SwipeRow(Context c, View content, Action right, Action left, List<Action> rightTray, List<Action> leftTray, Listener listener) {
        super(c);
        this.content = content;
        this.right = right;
        this.left = left;
        this.listener = listener;
        ViewConfiguration config = ViewConfiguration.get(c);
        slop = config.getScaledTouchSlop();
        minFling = config.getScaledMinimumFlingVelocity() * 8f;
        FrameLayout back = new FrameLayout(c);
        back.setVisibility(INVISIBLE);
        layer = new FrameLayout(c);
        layer.setImportantForAccessibility(IMPORTANT_FOR_ACCESSIBILITY_NO_HIDE_DESCENDANTS);
        start = right == null ? new View(c) : mark(c, right, Ui.Type.LABEL);
        end = left == null ? new View(c) : mark(c, left, Ui.Type.LABEL);
        int side = Ui.dp(c, 24);
        LayoutParams atLeft = new LayoutParams(-2, -2, Gravity.LEFT | Gravity.CENTER_VERTICAL);
        atLeft.leftMargin = side;
        LayoutParams atRight = new LayoutParams(-2, -2, Gravity.RIGHT | Gravity.CENTER_VERTICAL);
        atRight.rightMargin = side;
        layer.addView(start, atLeft);
        layer.addView(end, atRight);
        back.addView(layer, new LayoutParams(-1, -1));
        // Dragging right uncovers the left edge, so the right-swipe buttons sit there.
        leftButtons = tray(c, rightTray);
        rightButtons = tray(c, leftTray);
        back.addView(leftButtons, new LayoutParams(-2, -1, Gravity.LEFT));
        back.addView(rightButtons, new LayoutParams(-2, -1, Gravity.RIGHT));
        behind = back;
        addView(behind, new LayoutParams(-1, -1));
        addView(content, new LayoutParams(-1, -2));
    }

    /** The action's icon over its label, in white on the action's colour. */
    private static LinearLayout mark(Context c, Action action, Ui.Type type) {
        LinearLayout mark = new LinearLayout(c);
        mark.setOrientation(LinearLayout.VERTICAL);
        mark.setGravity(Gravity.CENTER);
        ImageView icon = new ImageView(c);
        android.graphics.drawable.Drawable drawable = c.getDrawable(action.icon).mutate();
        drawable.setColorFilter(new PorterDuffColorFilter(Color.WHITE, PorterDuff.Mode.SRC_IN));
        icon.setImageDrawable(drawable);
        int size = Ui.dp(c, 24);
        mark.addView(icon, new LinearLayout.LayoutParams(size, size));
        TextView label = Ui.text(c, action.label, type, Color.WHITE);
        label.setTypeface(Ui.MEDIUM);
        label.setGravity(Gravity.CENTER);
        label.setMaxLines(2);
        mark.addView(label, new LinearLayout.LayoutParams(-2, -2));
        return mark;
    }

    /** The buttons a short swipe uncovers, each a colored square that closes the row and runs. */
    private LinearLayout tray(Context c, List<Action> actions) {
        LinearLayout tray = new LinearLayout(c);
        tray.setOrientation(LinearLayout.HORIZONTAL);
        tray.setVisibility(INVISIBLE);
        // The row's own accessibility actions offer the same choices.
        tray.setImportantForAccessibility(IMPORTANT_FOR_ACCESSIBILITY_NO_HIDE_DESCENDANTS);
        if (actions != null) for (Action action : actions) {
            LinearLayout button = mark(c, action, Ui.Type.CAPTION);
            button.setBackgroundColor(action.fill);
            button.setPadding(Ui.dp(c, 6), 0, Ui.dp(c, 6), 0);
            button.setClickable(true);
            button.setOnClickListener(view -> close(action.run));
            tray.addView(button, new LinearLayout.LayoutParams(Ui.dp(c, 80), -1));
        }
        return tray;
    }

    private int trayWidth(LinearLayout tray) { return tray.getChildCount() * Ui.dp(getContext(), 80); }

    /** Whether the row is stopped partway with buttons showing. */
    boolean isOpen() { return content.getTranslationX() != 0 && !dragging && !settled; }

    /** Slides the row back into place, as after a cancelled delete or when another row opens. */
    void reset() { close(null); }

    private void close(Runnable then) {
        settled = false;
        content.animate().translationX(0).setDuration(200).withEndAction(() -> {
            behind.setVisibility(INVISIBLE);
            if (then != null) then.run();
        }).start();
    }

    private Action actionFor(float x) { return x > 0 ? right : x < 0 ? left : null; }

    private LinearLayout trayFor(float x) { return x > 0 ? leftButtons : rightButtons; }

    private float clamp(float x) {
        return SwipeDecisions.clamp(x, right != null, trayWidth(leftButtons), left != null, trayWidth(rightButtons));
    }

    private boolean insideContent(MotionEvent ev) {
        float shift = content.getTranslationX();
        return ev.getX() >= content.getLeft() + shift && ev.getX() <= content.getRight() + shift;
    }

    @Override public boolean onInterceptTouchEvent(MotionEvent ev) {
        if (settled) return true;
        switch (ev.getActionMasked()) {
            case MotionEvent.ACTION_DOWN:
                downX = ev.getX(); downY = ev.getY(); startOffset = content.getTranslationX();
                dragging = false; armed = false; tracking = false;
                track(ev);
                // An open row closes when its visible part is touched; its buttons take their own taps.
                if (startOffset != 0 && insideContent(ev)) { tracking = true; return true; }
                return false;
            case MotionEvent.ACTION_MOVE:
                track(ev);
                if (beginDrag(ev)) return true;
                return false;
            case MotionEvent.ACTION_UP:
            case MotionEvent.ACTION_CANCEL:
                recycle();
                return false;
            default:
                return false;
        }
    }

    private boolean beginDrag(MotionEvent ev) {
        float dx = ev.getX() - downX, dy = ev.getY() - downY;
        if (Math.abs(dx) <= slop || Math.abs(dx) <= Math.abs(dy) * 1.5f) return false;
        if (clamp(startOffset + dx) == startOffset) return false;
        dragging = true;
        downX += Math.signum(dx) * slop;
        getParent().requestDisallowInterceptTouchEvent(true);
        return true;
    }

    @SuppressLint("ClickableViewAccessibility")
    @Override public boolean onTouchEvent(MotionEvent ev) {
        if (!dragging && !tracking) return false;
        track(ev);
        switch (ev.getActionMasked()) {
            case MotionEvent.ACTION_DOWN:
                return true;
            case MotionEvent.ACTION_MOVE: {
                if (!dragging && !beginDrag(ev)) return true;
                show(clamp(startOffset + ev.getX() - downX));
                return true;
            }
            case MotionEvent.ACTION_UP: {
                if (!dragging) { tracking = false; recycle(); reset(); return true; }
                float x = content.getTranslationX();
                tracker.computeCurrentVelocity(1000);
                float velocity = tracker.getXVelocity();
                finish(x, SwipeDecisions.release(x, getWidth(), velocity, minFling, actionFor(x) != null, trayWidth(trayFor(x))));
                return true;
            }
            case MotionEvent.ACTION_CANCEL:
                finish(0, SwipeDecisions.Release.BACK);
                return true;
            default:
                return true;
        }
    }

    /** Draws the row moved to {@code x}: buttons while within their width, the action's layer beyond. */
    private void show(float x) {
        content.setTranslationX(x);
        behind.setVisibility(x == 0 ? INVISIBLE : VISIBLE);
        LinearLayout tray = trayFor(x), other = tray == leftButtons ? rightButtons : leftButtons;
        Action action = actionFor(x);
        int width = trayWidth(tray);
        boolean buttons = x != 0 && width > 0 && (Math.abs(x) <= width || action == null);
        tray.setVisibility(buttons ? VISIBLE : INVISIBLE);
        other.setVisibility(INVISIBLE);
        boolean full = x != 0 && !buttons && action != null;
        layer.setVisibility(full ? VISIBLE : INVISIBLE);
        if (full) layer.setBackgroundColor(action.fill);
        start.setAlpha(x > 0 ? 1 : 0);
        end.setAlpha(x < 0 ? 1 : 0);
        boolean past = action != null && SwipeDecisions.armed(x, getWidth(), width);
        if (past != armed) {
            armed = past;
            performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK);
            float scale = past ? 1.2f : 1f;
            (x > 0 ? start : end).animate().scaleX(scale).scaleY(scale).setDuration(120).start();
        }
    }

    private void unscale() {
        start.animate().cancel(); end.animate().cancel();
        start.setScaleX(1); start.setScaleY(1); end.setScaleX(1); end.setScaleY(1);
    }

    private void finish(float x, SwipeDecisions.Release release) {
        dragging = false; tracking = false; armed = false;
        recycle();
        unscale();
        Action action = actionFor(x);
        if (release == SwipeDecisions.Release.REVEAL) {
            LinearLayout tray = trayFor(x);
            float target = Math.signum(x) * trayWidth(tray);
            tray.setVisibility(VISIBLE);
            layer.setVisibility(INVISIBLE);
            content.animate().translationX(target).setDuration(160).start();
            if (listener != null) listener.opened(this);
            return;
        }
        if (release == SwipeDecisions.Release.BACK || action == null) { reset(); return; }
        if (!action.slidesOff) { close(action.run); return; }
        settled = true;
        layer.setVisibility(VISIBLE);
        layer.setBackgroundColor(action.fill);
        trayFor(x).setVisibility(INVISIBLE);
        content.animate().translationX(Math.signum(x) * getWidth()).setDuration(180).withEndAction(action.run).start();
    }

    private void track(MotionEvent ev) {
        if (tracker == null) tracker = VelocityTracker.obtain();
        tracker.addMovement(ev);
    }

    private void recycle() {
        if (tracker != null) { tracker.recycle(); tracker = null; }
    }
}

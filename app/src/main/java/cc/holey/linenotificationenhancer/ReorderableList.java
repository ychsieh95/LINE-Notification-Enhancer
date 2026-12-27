package cc.holey.linenotificationenhancer;

import android.content.Context;
import android.graphics.drawable.Drawable;
import android.os.Bundle;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewConfiguration;
import android.view.accessibility.AccessibilityNodeInfo;
import java.util.List;

/**
 * Lets the rows of a list be put in a new order by dragging each row's handle. While a row is dragged it
 * lifts and follows the finger, and the other rows slide aside to show where it will land. The handles
 * also offer Move up and Move down to accessibility services, so the order can change without dragging.
 */
final class ReorderableList {
    private ReorderableList() { }

    interface Moved { void moved(int from, int to); }

    /**
     * {@code rows} are in their current order and share one parent; {@code handles} and {@code names} match
     * them. {@code moved} is called once, when a drag ends somewhere new or an accessibility action runs,
     * and is expected to save the new order and rebuild the rows.
     */
    static void attach(Context context, List<View> rows, List<View> handles, List<CharSequence> names, Moved moved) {
        for (int i = 0; i < rows.size(); i++) {
            int index = i;
            View handle = handles.get(i);
            // Ui.icon defaults to decorative. These handles provide the non-drag actions below.
            handle.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_YES);
            handle.setFocusable(true);
            handle.setContentDescription(context.getString(R.string.reorder_button, names.get(i)));
            handle.setOnTouchListener(new Drag(context, rows, index, moved, null));
            handle.setAccessibilityDelegate(new View.AccessibilityDelegate() {
                @Override public void onInitializeAccessibilityNodeInfo(View host, AccessibilityNodeInfo info) {
                    super.onInitializeAccessibilityNodeInfo(host, info);
                    if (index > 0) info.addAction(new AccessibilityNodeInfo.AccessibilityAction(R.id.action_move_up,
                        context.getString(R.string.move_up)));
                    if (index < rows.size() - 1) info.addAction(new AccessibilityNodeInfo.AccessibilityAction(R.id.action_move_down,
                        context.getString(R.string.move_down)));
                }
                @Override public boolean performAccessibilityAction(View host, int action, Bundle arguments) {
                    if (action == R.id.action_move_up && index > 0) { moved.moved(index, index - 1); return true; }
                    if (action == R.id.action_move_down && index < rows.size() - 1) { moved.moved(index, index + 1); return true; }
                    return super.performAccessibilityAction(host, action, arguments);
                }
            });
        }
    }

    /**
     * The same for {@code items} side by side, which are dragged themselves instead of by a handle. Up and
     * down still scrolls the page, and a tap runs {@code tap}, which must offer a way to reorder without dragging.
     */
    static void attachSideways(Context context, List<View> items, Runnable tap, Moved moved) {
        for (int i = 0; i < items.size(); i++) items.get(i).setOnTouchListener(new Drag(context, items, i, moved, tap));
    }

    private static final class Drag implements View.OnTouchListener {
        private final Context context;
        private final List<View> rows;
        private final int index;
        private final Moved moved;
        /** Set when the rows are side by side: what a tap does. */
        private final Runnable tap;
        private final boolean sideways;
        private float startX, startY;
        private int target;
        private boolean dragging;
        private Drawable background;

        Drag(Context context, List<View> rows, int index, Moved moved, Runnable tap) {
            this.context = context; this.rows = rows; this.index = index; this.moved = moved;
            this.tap = tap; sideways = tap != null;
        }

        private int start(View row) { return sideways ? row.getLeft() : row.getTop(); }
        private int end(View row) { return sideways ? row.getRight() : row.getBottom(); }
        private float center(View row) { return (start(row) + end(row)) / 2f; }
        private float shift(View row) { return sideways ? row.getTranslationX() : row.getTranslationY(); }
        private void shift(View row, float by) { if (sideways) row.setTranslationX(by); else row.setTranslationY(by); }

        /** Dividers stay put while rows slide, so they hide during a drag. */
        private void dividers(View row, float alpha) {
            android.view.ViewGroup parent = (android.view.ViewGroup) row.getParent();
            for (int i = 0; i < parent.getChildCount(); i++)
                if (!rows.contains(parent.getChildAt(i))) parent.getChildAt(i).setAlpha(alpha);
        }

        private void lift(View handle, View row) {
            dragging = true;
            // Keep the page from scrolling while the row follows the finger.
            handle.getParent().requestDisallowInterceptTouchEvent(true);
            background = row.getBackground();
            row.setBackground(Ui.rounded(context, Ui.color(context, R.color.surface), 16));
            // A higher elevation draws the row above its neighbors without changing the list order.
            row.setElevation(Ui.dp(context, 8));
            dividers(row, 0f);
            handle.setPressed(true);
        }

        // A handle's tap has no action; it exposes Move up and Move down instead of a click. Items side by
        // side pass a tap on, to a view that is also clickable without touch.
        @android.annotation.SuppressLint("ClickableViewAccessibility")
        @Override public boolean onTouch(View handle, MotionEvent event) {
            View row = rows.get(index);
            switch (event.getActionMasked()) {
                case MotionEvent.ACTION_DOWN:
                    startX = event.getRawX(); startY = event.getRawY(); target = index; dragging = false;
                    if (!sideways) lift(handle, row);
                    return true;
                case MotionEvent.ACTION_MOVE: {
                    float dx = event.getRawX() - startX, dy = event.getRawY() - startY;
                    if (!dragging) {
                        // Only a clearly sideways move drags; the page takes the others to scroll.
                        if (Math.abs(dx) <= ViewConfiguration.get(context).getScaledTouchSlop() || Math.abs(dx) <= Math.abs(dy)) return true;
                        lift(handle, row);
                    }
                    View first = rows.get(0), last = rows.get(rows.size() - 1);
                    float by = Math.max(start(first) - start(row), Math.min(end(last) - end(row), sideways ? dx : dy));
                    shift(row, by);
                    float center = center(row) + by;
                    int place = 0;
                    for (int j = 0; j < rows.size(); j++) {
                        if (j == index) continue;
                        // A row is passed once the dragged row's center reaches its center; the drag stops at
                        // the last row's place, so reaching (not crossing) it must count.
                        float otherCenter = center(rows.get(j));
                        if (j < index ? otherCenter < center : otherCenter <= center) place++;
                    }
                    target = place;
                    // Each row moves by one slot: the dragged row's size plus the gap between rows.
                    int gap = rows.size() > 1 ? start(rows.get(1)) - end(rows.get(0)) : 0;
                    int slot = end(row) - start(row) + gap;
                    for (int j = 0; j < rows.size(); j++) {
                        if (j == index) continue;
                        float shift = index < j && j <= target ? -slot : target <= j && j < index ? slot : 0;
                        View other = rows.get(j);
                        if (shift(other) == shift) continue;
                        if (!Ui.motion()) shift(other, shift);
                        else if (sideways) other.animate().translationX(shift).setDuration(140).start();
                        else other.animate().translationY(shift).setDuration(140).start();
                    }
                    return true;
                }
                case MotionEvent.ACTION_UP:
                case MotionEvent.ACTION_CANCEL:
                    boolean up = event.getActionMasked() == MotionEvent.ACTION_UP;
                    if (!dragging) {
                        int slop = ViewConfiguration.get(context).getScaledTouchSlop();
                        if (up && Math.hypot(event.getRawX() - startX, event.getRawY() - startY) <= slop) tap.run();
                        return true;
                    }
                    dragging = false;
                    handle.setPressed(false);
                    handle.getParent().requestDisallowInterceptTouchEvent(false);
                    for (View other : rows) { other.animate().cancel(); shift(other, 0); }
                    row.setElevation(0);
                    row.setBackground(background);
                    dividers(row, 1f);
                    if (up && target != index) moved.moved(index, target);
                    return true;
                default:
                    return false;
            }
        }
    }
}

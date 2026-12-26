package cc.holey.linenotificationenhancer;

import android.content.Context;
import android.graphics.drawable.Drawable;
import android.os.Bundle;
import android.view.MotionEvent;
import android.view.View;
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
            handle.setOnTouchListener(new Drag(context, rows, index, moved));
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

    private static final class Drag implements View.OnTouchListener {
        private final Context context;
        private final List<View> rows;
        private final int index;
        private final Moved moved;
        private float startY;
        private int target;
        private Drawable background;

        Drag(Context context, List<View> rows, int index, Moved moved) {
            this.context = context; this.rows = rows; this.index = index; this.moved = moved;
        }

        /** Dividers stay put while rows slide, so they hide during a drag. */
        private void dividers(View row, float alpha) {
            android.view.ViewGroup parent = (android.view.ViewGroup) row.getParent();
            for (int i = 0; i < parent.getChildCount(); i++)
                if (!rows.contains(parent.getChildAt(i))) parent.getChildAt(i).setAlpha(alpha);
        }

        // A tap has no action. The handle exposes Move up and Move down instead of a click.
        @android.annotation.SuppressLint("ClickableViewAccessibility")
        @Override public boolean onTouch(View handle, MotionEvent event) {
            View row = rows.get(index);
            switch (event.getActionMasked()) {
                case MotionEvent.ACTION_DOWN:
                    startY = event.getRawY(); target = index;
                    // Keep the page from scrolling while the row follows the finger.
                    handle.getParent().requestDisallowInterceptTouchEvent(true);
                    background = row.getBackground();
                    row.setBackground(Ui.rounded(context, Ui.color(context, R.color.surface), 16));
                    // A higher elevation draws the row above its neighbors without changing the list order.
                    row.setElevation(Ui.dp(context, 8));
                    dividers(row, 0f);
                    handle.setPressed(true);
                    return true;
                case MotionEvent.ACTION_MOVE: {
                    View first = rows.get(0), last = rows.get(rows.size() - 1);
                    float dy = event.getRawY() - startY;
                    dy = Math.max(first.getTop() - row.getTop(), Math.min(last.getBottom() - row.getBottom(), dy));
                    row.setTranslationY(dy);
                    float center = row.getTop() + row.getHeight() / 2f + dy;
                    int place = 0;
                    for (int j = 0; j < rows.size(); j++) {
                        if (j == index) continue;
                        // A row is passed once the dragged row's center reaches its center; the drag stops at
                        // the last row's place, so reaching (not crossing) it must count.
                        View other = rows.get(j);
                        float otherCenter = other.getTop() + other.getHeight() / 2f;
                        if (j < index ? otherCenter < center : otherCenter <= center) place++;
                    }
                    target = place;
                    // Each row moves by one slot: the dragged row's height plus the gap between rows.
                    int gap = rows.size() > 1 ? rows.get(1).getTop() - rows.get(0).getBottom() : 0;
                    int slot = row.getHeight() + gap;
                    for (int j = 0; j < rows.size(); j++) {
                        if (j == index) continue;
                        float shift = index < j && j <= target ? -slot : target <= j && j < index ? slot : 0;
                        View other = rows.get(j);
                        if (other.getTranslationY() != shift) {
                            if (Ui.motion()) other.animate().translationY(shift).setDuration(140).start();
                            else other.setTranslationY(shift);
                        }
                    }
                    return true;
                }
                case MotionEvent.ACTION_UP:
                case MotionEvent.ACTION_CANCEL:
                    handle.setPressed(false);
                    handle.getParent().requestDisallowInterceptTouchEvent(false);
                    for (View other : rows) { other.animate().cancel(); other.setTranslationY(0); }
                    row.setElevation(0);
                    row.setBackground(background);
                    dividers(row, 1f);
                    if (event.getActionMasked() == MotionEvent.ACTION_UP && target != index) moved.moved(index, target);
                    return true;
                default:
                    return false;
            }
        }
    }
}

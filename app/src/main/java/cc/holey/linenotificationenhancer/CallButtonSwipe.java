package cc.holey.linenotificationenhancer;

import android.annotation.SuppressLint;
import android.graphics.Rect;
import android.view.HapticFeedbackConstants;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewConfiguration;
import android.view.ViewGroup;

/**
 * Makes a call button work by dragging it, either up or to a target in the center, instead of tapping it,
 * so a stray touch does nothing. The button's click listener does the work: a finished swipe clicks it, and
 * so do screen readers, switches, and keyboards, which need no swipe. A tap only hops the button to show the way.
 */
final class CallButtonSwipe implements View.OnTouchListener {
    /** Lets the call screen show that the button is held and whether letting go now would use it. */
    interface Listener {
        void held(boolean held);
        void reached(boolean reached);
    }

    private final View button, target;
    private final ViewGroup area;
    private final Listener listener;
    private final int slop;
    private float startX, startY, toX, toY;
    private boolean tracking, reached;

    /** The button moves in a straight line to {@code target}, which {@code area} also holds, or up when it is null. */
    CallButtonSwipe(View button, View target, ViewGroup area, Listener listener) {
        this.button = button; this.target = target; this.area = area; this.listener = listener;
        slop = ViewConfiguration.get(button.getContext()).getScaledTouchSlop();
    }

    // Letting go of a button that is far enough along calls performClick; a tap is ignored on purpose.
    @SuppressLint("ClickableViewAccessibility")
    @Override public boolean onTouch(View view, MotionEvent event) {
        switch (event.getActionMasked()) {
            case MotionEvent.ACTION_DOWN:
                button.animate().cancel();
                button.setTranslationX(0); button.setTranslationY(0);
                aim();
                startX = event.getRawX(); startY = event.getRawY();
                tracking = true; reached = false;
                button.setPressed(true);
                listener.held(true);
                return true;
            case MotionEvent.ACTION_MOVE:
                if (tracking) move(progress(event));
                return true;
            case MotionEvent.ACTION_UP:
                if (!tracking) return true;
                boolean done = CallRules.swiped(progress(event));
                boolean tap = Math.hypot(event.getRawX() - startX, event.getRawY() - startY) < slop;
                release();
                if (done) button.performClick();
                else if (tap) hop();
                return true;
            case MotionEvent.ACTION_POINTER_DOWN: // A second finger or a palm is not a deliberate swipe.
            case MotionEvent.ACTION_CANCEL:
                if (tracking) release();
                return true;
            default:
                return true;
        }
    }

    /** Measures the way to the target from where both were laid out, whatever is animating. */
    private void aim() {
        if (target == null) { toX = 0; toY = -Ui.dp(button.getContext(), CallRules.SWIPE_UP_DP); return; }
        Rect from = place(button), to = place(target);
        toX = to.exactCenterX() - from.exactCenterX(); toY = to.exactCenterY() - from.exactCenterY();
    }

    private Rect place(View view) {
        Rect rect = new Rect(0, 0, view.getWidth(), view.getHeight());
        area.offsetDescendantRectToMyCoords(view, rect);
        return rect;
    }

    private float progress(MotionEvent event) {
        return CallRules.swipeProgress(event.getRawX() - startX, event.getRawY() - startY, toX, toY);
    }

    private void move(float progress) {
        button.setTranslationX(toX * progress); button.setTranslationY(toY * progress);
        boolean now = CallRules.swiped(progress);
        if (now == reached) return;
        reached = now;
        if (now) button.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK);
        listener.reached(now);
    }

    private void release() {
        tracking = false;
        button.setPressed(false);
        button.animate().translationX(0).translationY(0).setDuration(180);
        if (reached) listener.reached(false);
        reached = false;
        listener.held(false);
    }

    private void hop() {
        button.animate().translationX(toX * CallRules.SWIPE_HOP).translationY(toY * CallRules.SWIPE_HOP).setDuration(140)
            .withEndAction(() -> button.animate().translationX(0).translationY(0).setDuration(180));
    }
}

package cc.holey.linenotificationenhancer;

import android.annotation.SuppressLint;
import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Path;
import android.view.HapticFeedbackConstants;
import android.view.MotionEvent;
import android.view.View;

/** Nine dots to connect with one finger; lifting it hands over the pattern. */
@android.annotation.SuppressLint("ViewConstructor") // Created in code with a pattern completion callback.
final class PatternView extends View {
    private final java.util.function.Consumer<String> drawn;
    private final Paint dots = new Paint(Paint.ANTI_ALIAS_FLAG), line = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Path path = new Path();
    private final int idle, active, wrong;
    private String pattern = "";
    private float x, y;
    private boolean drawing, error;

    PatternView(Context context, java.util.function.Consumer<String> drawn) {
        super(context);
        this.drawn = drawn;
        idle = Ui.color(context, R.color.muted); active = Ui.color(context, R.color.accent); wrong = Ui.color(context, R.color.danger_text);
        line.setStyle(Paint.Style.STROKE); line.setStrokeWidth(Ui.dp(context, 5));
        line.setStrokeCap(Paint.Cap.ROUND); line.setStrokeJoin(Paint.Join.ROUND);
        setContentDescription(context.getText(R.string.app_lock_pattern_area));
    }

    void clear() { pattern = ""; drawing = error = false; invalidate(); }

    /** Shows the drawn pattern as wrong until the next one starts or {@link #clear}. */
    void showError() { error = true; invalidate(); }

    /** Clears a wrong pattern, unless a new one has been started. */
    void clearError() { if (error) clear(); }

    private float center(int index) { return getWidth() * (2 * index + 1) / 6f; }

    @Override protected void onMeasure(int widthSpec, int heightSpec) {
        int size = resolveSize(Ui.dp(getContext(), 300), widthSpec);
        setMeasuredDimension(size, size);
    }

    @SuppressLint("ClickableViewAccessibility")
    @Override public boolean onTouchEvent(MotionEvent event) {
        if (!isEnabled()) return true;
        switch (event.getActionMasked()) {
            case MotionEvent.ACTION_DOWN:
                clear(); drawing = true;
                // The page scrolls on small screens; drawing must not.
                getParent().requestDisallowInterceptTouchEvent(true);
                follow(event); break;
            case MotionEvent.ACTION_MOVE:
                if (drawing) follow(event); break;
            case MotionEvent.ACTION_UP:
                if (!drawing) break;
                follow(event); drawing = false; invalidate();
                if (!pattern.isEmpty()) drawn.accept(pattern);
                break;
            case MotionEvent.ACTION_CANCEL: clear(); break;
            default: break;
        }
        return true;
    }

    private void follow(MotionEvent event) {
        // Quick strokes skip positions between events; the history keeps every dot they crossed.
        for (int i = 0; i < event.getHistorySize(); i++) reach(event.getHistoricalX(i), event.getHistoricalY(i));
        reach(event.getX(), event.getY());
        invalidate();
    }

    private void reach(float toX, float toY) {
        x = toX; y = toY;
        float reach = getWidth() / 9f;
        for (int dot = 0; dot < 9; dot++) {
            if (Math.hypot(toX - center(dot % 3), toY - center(dot / 3)) > reach) continue;
            String next = AppLockRules.connect(pattern, dot);
            if (!next.equals(pattern)) { pattern = next; performHapticFeedback(HapticFeedbackConstants.VIRTUAL_KEY); }
        }
    }

    @Override protected void onDraw(Canvas canvas) {
        int tint = error ? wrong : active;
        if (!pattern.isEmpty()) {
            path.rewind();
            for (int i = 0; i < pattern.length(); i++) {
                int dot = pattern.charAt(i) - '0';
                if (i == 0) path.moveTo(center(dot % 3), center(dot / 3)); else path.lineTo(center(dot % 3), center(dot / 3));
            }
            if (drawing) path.lineTo(x, y);
            line.setColor(Ui.alpha(tint, .55f));
            canvas.drawPath(path, line);
        }
        for (int dot = 0; dot < 9; dot++) {
            boolean used = pattern.indexOf('0' + dot) >= 0;
            if (used) {
                dots.setColor(Ui.alpha(tint, .16f));
                canvas.drawCircle(center(dot % 3), center(dot / 3), Ui.dp(getContext(), 24), dots);
            }
            dots.setColor(used ? tint : Ui.alpha(idle, isEnabled() ? 1f : .4f));
            canvas.drawCircle(center(dot % 3), center(dot / 3), Ui.dp(getContext(), used ? 9 : 7), dots);
        }
    }

    @Override public void setEnabled(boolean enabled) { super.setEnabled(enabled); invalidate(); }
}

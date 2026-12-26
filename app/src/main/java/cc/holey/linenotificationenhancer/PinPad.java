package cc.holey.linenotificationenhancer;

import android.content.Context;
import android.view.Gravity;
import android.view.HapticFeedbackConstants;
import android.view.KeyEvent;
import android.view.View;
import android.widget.Button;
import android.widget.ImageButton;
import android.widget.LinearLayout;

/** A number pad with a dot for each entered digit. The last digit hands over the PIN. */
@android.annotation.SuppressLint("ViewConstructor") // Created in code with the keypad layout and input callback.
final class PinPad extends LinearLayout {
    private final java.util.function.Consumer<String> entered;
    private final LinearLayout dots, keys;
    private String digits = "";
    private final int keySize;
    private boolean error;

    /** {@code compact} makes the keys smaller, for short screens. */
    PinPad(Context context, boolean compact, java.util.function.Consumer<String> entered) {
        super(context);
        keySize = compact ? 58 : 72;
        this.entered = entered;
        setOrientation(VERTICAL);
        setGravity(Gravity.CENTER_HORIZONTAL);
        dots = Ui.horizontal(context);
        dots.setId(R.id.app_lock_digits);
        dots.setGravity(Gravity.CENTER);
        dots.setAccessibilityLiveRegion(ACCESSIBILITY_LIVE_REGION_POLITE);
        addView(dots, new LayoutParams(-1, Ui.dp(context, 24)));
        keys = Ui.vertical(context);
        // A number pad reads left to right in every language.
        keys.setLayoutDirection(LAYOUT_DIRECTION_LTR);
        keys.setPadding(0, Ui.dp(context, compact ? 10 : 20), 0, 0);
        for (String row : new String[] {"123", "456", "789", "<0 "}) {
            LinearLayout line = Ui.horizontal(context);
            for (char key : row.toCharArray()) {
                LayoutParams layout = Ui.size(context, keySize, keySize);
                layout.setMargins(Ui.dp(context, 11), Ui.dp(context, compact ? 4 : 6), Ui.dp(context, 11), Ui.dp(context, compact ? 4 : 6));
                line.addView(key(key), layout);
            }
            keys.addView(line, new LayoutParams(-2, -2));
        }
        addView(keys, new LayoutParams(-2, -2));
        showDots();
    }

    private View key(char key) {
        Context context = getContext();
        if (key == ' ') return new View(context);
        if (key == '<') {
            ImageButton button = Ui.iconButton(context, R.drawable.ic_backspace, context.getText(R.string.app_lock_delete_digit),
                Ui.color(context, R.color.ink), this::delete);
            button.setId(R.id.app_lock_delete_digit);
            int space = Ui.dp(context, (keySize - 26) / 2f);
            button.setPadding(space, space, space, space);
            button.setOnLongClickListener(view -> { clear(); return true; });
            return button;
        }
        Button button = new Button(context);
        button.setText(String.valueOf(key));
        Ui.style(button, Ui.Type.TITLE, Ui.color(context, R.color.ink));
        button.setTextSize(26);
        button.setPadding(0, 0, 0, 0);
        button.setMinWidth(0); button.setMinimumWidth(0); button.setMinHeight(0); button.setMinimumHeight(0);
        button.setStateListAnimator(null);
        Ui.surface(button, Ui.color(context, R.color.surface), 36);
        button.setOnClickListener(view -> { view.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP); add(key); });
        return button;
    }

    private void add(char digit) {
        if (!isEnabled()) return;
        if (error) digits = "";
        error = false;
        if (digits.length() == AppLockRules.PIN_LENGTH) return;
        digits += digit;
        showDots();
        // Hand it over after the last dot has been drawn.
        if (digits.length() == AppLockRules.PIN_LENGTH) post(() -> {
            if (isEnabled() && digits.length() == AppLockRules.PIN_LENGTH) entered.accept(digits);
        });
    }

    private void delete() {
        if (!isEnabled()) return;
        digits = error || digits.isEmpty() ? "" : digits.substring(0, digits.length() - 1);
        error = false;
        showDots();
    }

    void clear() { digits = ""; error = false; showDots(); }

    /** Shows the entered digits as wrong; the next digit starts over. */
    void showError() { error = true; showDots(); }

    /** Digits and Delete on a hardware keyboard, before the focused key sees them. */
    boolean key(KeyEvent event) {
        char digit = event.getNumber();
        boolean down = event.getAction() == KeyEvent.ACTION_DOWN;
        if (event.getKeyCode() == KeyEvent.KEYCODE_DEL) { if (down) delete(); }
        else if (digit >= '0' && digit <= '9') { if (down) add(digit); }
        else return false;
        return true;
    }

    private void showDots() {
        Context context = getContext();
        dots.removeAllViews();
        int tint = Ui.color(context, error ? R.color.danger_text : R.color.accent);
        for (int i = 0; i < AppLockRules.PIN_LENGTH; i++) {
            View dot = new View(context);
            dot.setBackground(i < digits.length() ? Ui.oval(tint)
                : Ui.outlined(context, 0, Ui.color(context, R.color.muted), 1.5f, 8));
            LayoutParams layout = Ui.size(context, 13, 13);
            layout.setMarginStart(Ui.dp(context, 5)); layout.setMarginEnd(Ui.dp(context, 5));
            dots.addView(dot, layout);
        }
        dots.setContentDescription(context.getResources().getQuantityString(R.plurals.app_lock_digits_entered, digits.length(), digits.length()));
    }

    @Override public void setEnabled(boolean enabled) {
        super.setEnabled(enabled);
        keys.setAlpha(enabled ? 1f : .4f);
        for (int row = 0; row < keys.getChildCount(); row++) {
            LinearLayout line = (LinearLayout) keys.getChildAt(row);
            for (int key = 0; key < line.getChildCount(); key++) line.getChildAt(key).setEnabled(enabled);
        }
    }
}

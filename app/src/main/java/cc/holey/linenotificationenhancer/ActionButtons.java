package cc.holey.linenotificationenhancer;

import android.widget.Button;
import android.widget.LinearLayout;

/** Full-width page actions in the app's pill style. */
final class ActionButtons {
    private ActionButtons() { }

    static Button add(LinearLayout parent, CharSequence label, Runnable action) {
        return add(parent, label, 0, action);
    }

    static Button add(LinearLayout parent, CharSequence label, int icon, Runnable action) {
        return add(parent, label, icon, Ui.Kind.TONAL, action);
    }

    static Button add(LinearLayout parent, CharSequence label, int icon, Ui.Kind kind, Runnable action) {
        Button button = Ui.button(parent.getContext(), label, icon, kind, action);
        LinearLayout.LayoutParams layout = Ui.fill();
        layout.topMargin = Ui.dp(parent.getContext(), 6); layout.bottomMargin = Ui.dp(parent.getContext(), 6);
        parent.addView(button, layout);
        return button;
    }
}

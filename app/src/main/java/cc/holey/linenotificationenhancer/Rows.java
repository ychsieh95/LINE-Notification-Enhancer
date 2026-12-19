package cc.holey.linenotificationenhancer;

import android.content.Context;
import android.view.Gravity;
import android.view.View;
import android.view.accessibility.AccessibilityNodeInfo;
import android.widget.Button;
import android.widget.ImageButton;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.Switch;
import android.widget.TextView;

/**
 * Rows for grouped surfaces ({@link Ui#group}). Consecutive rows in the same group are separated by a
 * hairline that starts where the row text starts.
 */
final class Rows {
    private Rows() { }
    private static final Object ROW = new Object();

    /** The common row frame: optional leading badge, a title, an optional second line, and a trailing view. */
    static LinearLayout row(LinearLayout group, int id, int icon, CharSequence title, CharSequence detail, int detailColor, View trailing) {
        Context c = group.getContext();
        LinearLayout row = Ui.horizontal(c);
        row.setId(id);
        row.setTag(ROW);
        row.setMinimumHeight(Ui.dp(c, 64));
        row.setPadding(Ui.dp(c, 18), Ui.dp(c, 12), Ui.dp(c, 14), Ui.dp(c, 12));
        boolean hasIcon = icon != 0;
        if (hasIcon) {
            ImageView badge = Ui.badge(c, icon, Ui.color(c, R.color.accent), Ui.color(c, R.color.accent_surface), 40);
            LinearLayout.LayoutParams layout = Ui.size(c, 40, 40); layout.setMarginEnd(Ui.dp(c, 14));
            row.addView(badge, layout);
        }
        LinearLayout texts = Ui.vertical(c);
        TextView name = Ui.text(c, title, Ui.Type.BODY, Ui.color(c, R.color.ink));
        name.setId(R.id.row_title);
        texts.addView(name);
        TextView second = Ui.text(c, detail == null ? "" : detail, Ui.Type.BODY_SMALL, detailColor);
        second.setId(R.id.row_detail);
        second.setPadding(0, Ui.dp(c, 2), 0, 0);
        second.setVisibility(detail == null || detail.length() == 0 ? View.GONE : View.VISIBLE);
        texts.addView(second);
        row.addView(texts, Ui.weight(1));
        if (trailing != null) {
            LinearLayout.LayoutParams layout = trailing.getLayoutParams() instanceof LinearLayout.LayoutParams
                ? (LinearLayout.LayoutParams) trailing.getLayoutParams() : new LinearLayout.LayoutParams(-2, -2);
            layout.setMarginStart(Ui.dp(c, 12)); layout.gravity = Gravity.CENTER_VERTICAL;
            row.addView(trailing, layout);
        }
        add(group, row, hasIcon ? 72 : 18);
        return row;
    }

    /** Adds {@code view} to a group, with a divider when it follows another row. */
    static void add(LinearLayout group, View view, float dividerInset) {
        int count = group.getChildCount();
        if (count > 0 && group.getChildAt(count - 1).getTag() == ROW && view.getTag() == ROW)
            group.addView(Ui.divider(group.getContext(), dividerInset));
        group.addView(view, Ui.fill());
    }

    private static ImageView chevron(Context c, int icon) {
        ImageView arrow = Ui.icon(c, icon, Ui.color(c, R.color.muted));
        arrow.setLayoutParams(Ui.size(c, 20, 20));
        return arrow;
    }

    private static void clickable(View row, Runnable action, Class<?> role) {
        row.setFocusable(true);
        Ui.pressable(row, 0);
        row.setOnClickListener(view -> action.run());
        Ui.announceAs(row, role);
    }

    /** A setting that opens its choices: name, current value in the accent color, and a chevron. */
    static TextView value(LinearLayout group, int id, int icon, CharSequence title, CharSequence value, Runnable action) {
        Context c = group.getContext();
        LinearLayout row = row(group, id, icon, title, value, Ui.color(c, R.color.accent), chevron(c, R.drawable.ic_arrow_forward));
        clickable(row, action, Button.class);
        TextView current = row.findViewById(R.id.row_detail);
        current.setVisibility(View.VISIBLE);
        current.setTypeface(Ui.MEDIUM);
        return current;
    }

    /** A row that opens another page; {@code detail} is an optional muted summary. */
    static LinearLayout link(LinearLayout group, int id, int icon, CharSequence title, CharSequence detail, Runnable action) {
        Context c = group.getContext();
        LinearLayout row = row(group, id, icon, title, detail, Ui.color(c, R.color.muted), chevron(c, R.drawable.ic_arrow_forward));
        clickable(row, action, Button.class);
        return row;
    }

    /** A row that leaves the app (a website, e-mail, or Android settings), marked with an open-outside icon. */
    static LinearLayout external(LinearLayout group, int id, int icon, CharSequence title, CharSequence detail, Runnable action) {
        Context c = group.getContext();
        LinearLayout row = row(group, id, icon, title, detail, Ui.color(c, R.color.muted), chevron(c, R.drawable.ic_open_external));
        clickable(row, action, Button.class);
        return row;
    }

    /**
     * An on/off setting. The whole row toggles the switch and is read as one switch by accessibility
     * services; the switch keeps {@code id}.
     */
    static Switch toggle(LinearLayout group, int id, int icon, CharSequence title, CharSequence detail, boolean checked,
            java.util.function.Consumer<Boolean> change) {
        Context c = group.getContext();
        Switch control = Ui.toggle(c);
        control.setId(id);
        control.setChecked(checked);
        control.setContentDescription(title);
        control.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
        LinearLayout row = row(group, View.NO_ID, icon, title, detail, Ui.color(c, R.color.muted), control);
        row.setFocusable(true);
        Ui.pressable(row, 0);
        row.setOnClickListener(view -> control.toggle());
        row.setAccessibilityDelegate(new View.AccessibilityDelegate() {
            @Override public void onInitializeAccessibilityNodeInfo(View host, AccessibilityNodeInfo info) {
                super.onInitializeAccessibilityNodeInfo(host, info);
                info.setClassName(Switch.class.getName());
                info.setCheckable(true); info.setChecked(control.isChecked());
            }
        });
        control.setOnCheckedChangeListener((button, on) -> change.accept(on));
        return control;
    }

    /** Adds a "?" button before a {@link #toggle} row's switch that runs {@code action}, such as opening an explanation. */
    static ImageButton help(Switch control, int id, Runnable action) {
        Context c = control.getContext();
        LinearLayout row = (LinearLayout) control.getParent();
        ImageButton help = Ui.iconButton(c, R.drawable.ic_help,
            c.getString(R.string.learn_more_about, control.getContentDescription()), Ui.color(c, R.color.muted), action);
        help.setId(id);
        LinearLayout.LayoutParams layout = Ui.size(c, 48, 48);
        layout.gravity = Gravity.CENTER_VERTICAL;
        row.addView(help, row.indexOfChild(control), layout);
        ((LinearLayout.LayoutParams) control.getLayoutParams()).setMarginStart(Ui.dp(c, 4));
        return help;
    }

    /** An action that erases data: red icon and title, a muted line saying what is removed and what stays. */
    static LinearLayout danger(LinearLayout group, int id, int icon, CharSequence title, CharSequence detail, Runnable action) {
        Context c = group.getContext();
        int red = Ui.color(c, R.color.danger_text);
        LinearLayout row = row(group, id, 0, title, detail, Ui.color(c, R.color.muted), chevron(c, R.drawable.ic_arrow_forward));
        ImageView badge = Ui.badge(c, icon, red, Ui.color(c, R.color.danger_surface), 40);
        LinearLayout.LayoutParams layout = Ui.size(c, 40, 40); layout.setMarginEnd(Ui.dp(c, 14));
        row.addView(badge, 0, layout);
        ((TextView) row.findViewById(R.id.row_title)).setTextColor(red);
        clickable(row, action, Button.class);
        // Re-add the divider inset for an icon row.
        int index = group.indexOfChild(row);
        if (index > 0 && !(group.getChildAt(index - 1).getTag() == ROW)) {
            View divider = group.getChildAt(index - 1);
            if (divider.getLayoutParams() instanceof LinearLayout.LayoutParams)
                ((LinearLayout.LayoutParams) divider.getLayoutParams()).setMarginStart(Ui.dp(c, 72));
        }
        return row;
    }

    /** Explanatory text inside a group, padded like a row. */
    static TextView note(LinearLayout group, CharSequence text) {
        Context c = group.getContext();
        TextView note = Ui.text(c, text, Ui.Type.BODY_SMALL, Ui.color(c, R.color.muted));
        note.setPadding(Ui.dp(c, 18), Ui.dp(c, 14), Ui.dp(c, 18), Ui.dp(c, 4));
        group.addView(note, Ui.fill());
        return note;
    }

    /** Arbitrary content inside a group, padded like a row. */
    static <T extends View> T block(LinearLayout group, T view, float top, float bottom) {
        Context c = group.getContext();
        LinearLayout.LayoutParams layout = Ui.fill();
        layout.setMarginStart(Ui.dp(c, 18)); layout.setMarginEnd(Ui.dp(c, 18));
        layout.topMargin = Ui.dp(c, top); layout.bottomMargin = Ui.dp(c, bottom);
        group.addView(view, layout);
        return view;
    }
}

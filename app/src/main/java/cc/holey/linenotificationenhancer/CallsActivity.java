package cc.holey.linenotificationenhancer;

import android.app.AlertDialog;
import android.content.SharedPreferences;
import android.os.Build;
import android.view.Gravity;
import android.view.View;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;
import java.util.function.Consumer;

/** Call pop-ups for LINE calls that LINE itself cannot pop up, with the lock screen style, answer gesture, and button order. */
public final class CallsActivity extends InformationActivity {
    private boolean shown;

    @Override protected int titleResource() { return R.string.home_line_calls; }
    @Override protected int introductionResource() { return R.string.calls_intro; }

    @Override protected void onResume() {
        super.onResume();
        // The full-screen permission can change in Android settings while this page is away.
        if (shown) rebuild();
        shown = true;
    }

    @Override protected void addSections(LinearLayout parent) {
        boolean enabled = !ScreenshotDemo.active() && CallAlerts.enabled(this);
        LinearLayout main = group(parent, 0);
        Rows.toggle(main, R.id.call_popups_switch, R.drawable.ic_line_call_answer, getText(R.string.call_popups_switch),
            getString(R.string.call_popups_notice, "").trim(), enabled, on -> {
                AppState.prefs(this).edit().putBoolean(CallAlerts.PREF, on).apply();
                if (on) CallAlerts.createChannel(AppState.localized(this));
                rebuild();
            });
        Rows.link(main, R.id.call_popups_learn_more, R.drawable.ic_info, getText(R.string.call_popups_how),
            null, () -> StyledDialogs.info(this, R.drawable.ic_notifications, R.string.call_popups, R.string.call_popups_details));
        if (!enabled) return;

        // The lock screen choice comes first: Full screen decides where the button order applies.
        LinearLayout lock = group(parent, R.string.call_lock_screen);
        lock.setPadding(dp(12), dp(12), dp(12), dp(12));
        boolean full = CallAlerts.fullScreenChosen(this);
        Ui.SelectableTile notification = choice(R.id.call_lock_notification_option, R.drawable.ic_notifications,
            R.string.call_lock_notification, !full,
            edit -> edit.putString(CallAlerts.LOCK_SCREEN_PREF, CallAlerts.LOCK_NOTIFICATION));
        Ui.SelectableTile screen = choice(R.id.call_lock_full_screen_option, R.drawable.ic_line_call_answer,
            R.string.call_lock_full_screen, full,
            edit -> edit.putString(CallAlerts.LOCK_SCREEN_PREF, CallAlerts.LOCK_FULL_SCREEN));
        lock.addView(tiles(screen, notification), Ui.fill());
        android.content.Intent permission = CallAlerts.fullScreenSettings(this);
        if (permission != null) {
            LinearLayout hint = Banners.warning(this, R.string.call_full_screen_title);
            Banners.text(hint, getString(R.string.call_full_screen_permission));
            Banners.action(hint, R.string.call_full_screen_link, () -> startActivity(permission));
            LinearLayout.LayoutParams layout = Ui.fill(); layout.topMargin = dp(12);
            lock.addView(hint, layout);
        }

        // Android draws the pop-up's buttons, which can only be tapped, so this needs the call screen.
        if (full) {
            LinearLayout gesture = group(parent, R.string.call_answer_gesture);
            gesture.setPadding(dp(12), dp(12), dp(12), dp(12));
            String chosen = CallAlerts.gesture(this);
            gesture.addView(tiles(
                gesture(R.id.call_answer_swipe_option, R.drawable.ic_arrow_up, R.string.call_answer_swipe, CallRules.GESTURE_UP, chosen),
                gesture(R.id.call_answer_center_option, R.drawable.ic_swipe_center, R.string.call_answer_center, CallRules.GESTURE_CENTER, chosen),
                gesture(R.id.call_answer_tap_option, R.drawable.ic_touch_hold, R.string.call_answer_tap, CallRules.GESTURE_TAP, chosen)), Ui.fill());
            TextView note = Ui.text(this, getText(R.string.call_answer_gesture_note), Ui.Type.BODY_SMALL, MUTED);
            note.setPadding(dp(6), dp(12), dp(6), dp(4));
            gesture.addView(note, Ui.fill());
        }

        LinearLayout order = group(parent, R.string.call_button_order);
        LinearLayout row = Ui.horizontal(this);
        row.setId(R.id.call_button_order);
        row.setPadding(dp(14), dp(8), dp(16), dp(4));
        String current = CallAlerts.buttonOrder(this);
        LinearLayout buttons = preview(current);
        buttons.setMotionEventSplittingEnabled(false); // One button at a time.
        buttons.setClipChildren(false); row.setClipChildren(false); row.setClipToPadding(false); // For the lifted button's shadow.
        row.addView(buttons, Ui.weight(1));
        row.addView(Ui.icon(this, R.drawable.ic_arrow_forward, MUTED), Ui.size(this, 20, 20));
        Ui.pressable(row, 0);
        row.setFocusable(true);
        row.setContentDescription(getString(R.string.call_button_order) + ": " + orderText(current));
        Ui.announceAs(row, android.widget.Button.class);
        row.setOnClickListener(view -> chooseOrder());
        order.addView(row, Ui.fill());
        // Screen readers and keyboards use the row, whose list offers every order without dragging.
        java.util.List<View> cells = new java.util.ArrayList<>();
        for (int i = 0; i < buttons.getChildCount(); i++) {
            buttons.getChildAt(i).setPadding(0, dp(8), 0, dp(8));
            cells.add(buttons.getChildAt(i));
        }
        ReorderableList.attachSideways(this, cells, row::performClick, (from, to) -> {
            AppState.prefs(this).edit().putString(CallAlerts.BUTTON_ORDER_PREF, CallRules.move(current, from, to)).apply();
            rebuild();
        });
        TextView hint = Ui.text(this, getText(R.string.call_button_order_drag), Ui.Type.BODY_SMALL, MUTED);
        hint.setPadding(dp(18), 0, dp(18), dp(16));
        order.addView(hint, Ui.fill());
    }

    /** Choices side by side, equally wide and tall. */
    private LinearLayout tiles(View... options) {
        LinearLayout choices = Ui.horizontal(this);
        choices.setGravity(Gravity.TOP);
        for (int i = 0; i < options.length; i++) {
            LinearLayout.LayoutParams layout = new LinearLayout.LayoutParams(0, -1, 1);
            if (i > 0) layout.setMarginStart(dp(options.length > 2 ? 8 : 12));
            choices.addView(options[i], layout);
        }
        return choices;
    }

    private Ui.SelectableTile gesture(int id, int icon, int label, String gesture, String chosen) {
        return choice(id, icon, label, gesture.equals(chosen), edit -> edit.putString(CallAlerts.GESTURE_PREF, gesture));
    }

    private Ui.SelectableTile choice(int id, int icon, int label, boolean checked, Consumer<SharedPreferences.Editor> save) {
        LinearLayout content = Ui.vertical(this);
        content.setGravity(Gravity.CENTER_HORIZONTAL);
        content.setPadding(dp(12), dp(18), dp(12), dp(16));
        content.addView(Ui.badge(this, icon, ACCENT, color(R.color.accent_surface), 52));
        TextView name = Ui.text(this, getText(label), Ui.Type.LABEL, INK);
        name.setGravity(Gravity.CENTER);
        name.setPadding(0, dp(12), 0, 0);
        content.addView(name, Ui.fill());
        Ui.SelectableTile tile = new Ui.SelectableTile(this, content, 20);
        tile.setId(id);
        tile.setChecked(checked);
        tile.setContentDescription(getText(label));
        tile.setOnClickListener(view -> {
            SharedPreferences.Editor edit = AppState.prefs(this).edit();
            save.accept(edit); edit.apply();
            rebuild();
        });
        return tile;
    }

    /** Lists the six left-to-right orders of Decline, Ignore, and Answer as small call buttons. */
    private void chooseOrder() {
        AlertDialog[] shown = new AlertDialog[1];
        LinearLayout content = StyledDialogs.content(this, R.drawable.ic_line_call_answer, R.string.call_button_order,
            R.string.call_button_order_message, false, null);
        String current = CallAlerts.buttonOrder(this);
        for (String order : CallRules.ORDERS) {
            String label = orderText(order) + (order.equals(CallRules.DEFAULT_ORDER) ? " " + getString(R.string.call_button_order_default) : "");
            Ui.ChoiceRow option = new Ui.ChoiceRow(this, "", null, 0);
            option.title.setVisibility(View.GONE);
            ((LinearLayout) option.getChildAt(0)).addView(preview(order), 0);
            option.setContentDescription(label);
            option.setChecked(order.equals(current));
            option.setOnClickListener(view -> {
                AppState.prefs(this).edit().putString(CallAlerts.BUTTON_ORDER_PREF, order).apply();
                shown[0].dismiss(); rebuild();
            });
            LinearLayout.LayoutParams layout = Ui.fill(); layout.bottomMargin = dp(4);
            content.addView(option, layout);
        }
        // Android's own call style fixes Decline on the left and Answer on the right.
        if (CallAlerts.fullScreenChosen(this) && Build.VERSION.SDK_INT >= 31) {
            TextView note = Ui.text(this, getText(R.string.call_button_order_call_style), Ui.Type.BODY_SMALL, MUTED);
            note.setPadding(dp(4), dp(10), dp(4), dp(4));
            content.addView(note, Ui.fill());
        }
        LinearLayout actions = StyledDialogs.actions(this);
        StyledDialogs.action(this, actions, R.string.cancel, () -> shown[0].dismiss()).setId(android.R.id.button2);
        content.addView(actions, Ui.fill());
        shown[0] = StyledDialogs.present(this, content, null);
    }

    /** Three small round call buttons with captions, left to right in {@code order}. */
    private LinearLayout preview(String order) {
        LinearLayout buttons = Ui.horizontal(this);
        buttons.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO_HIDE_DESCENDANTS);
        for (int role : CallRules.roles(order)) {
            LinearLayout cell = Ui.vertical(this);
            cell.setGravity(Gravity.CENTER_HORIZONTAL);
            boolean colored = role != CallRules.ROLE_IGNORE;
            ImageView circle = Ui.icon(this, role == CallRules.ROLE_ANSWER ? R.drawable.ic_line_call_answer
                : role == CallRules.ROLE_DECLINE ? R.drawable.ic_line_call_decline : R.drawable.ic_close,
                colored ? getColor(R.color.on_call_button) : INK);
            circle.setBackground(Ui.oval(colored ? CallAlerts.roleColor(this, role) : color(R.color.neutral_surface)));
            circle.setPadding(dp(9), dp(9), dp(9), dp(9));
            cell.addView(circle, Ui.size(this, 40, 40));
            TextView caption = Ui.text(this, getText(label(role)), Ui.Type.CAPTION, MUTED);
            caption.setGravity(Gravity.CENTER); caption.setPadding(0, dp(6), 0, 0); caption.setSingleLine(true);
            cell.addView(caption, new LinearLayout.LayoutParams(-2, -2));
            buttons.addView(cell, new LinearLayout.LayoutParams(dp(76), -2));
        }
        return buttons;
    }

    private static int label(int role) {
        return role == CallRules.ROLE_ANSWER ? R.string.call_answer
            : role == CallRules.ROLE_DECLINE ? R.string.call_decline : R.string.call_ignore;
    }

    private String orderText(String order) {
        StringBuilder text = new StringBuilder();
        for (int role : CallRules.roles(order)) {
            if (text.length() > 0) text.append(", ");
            text.append(getString(label(role)));
        }
        return text.toString();
    }
}

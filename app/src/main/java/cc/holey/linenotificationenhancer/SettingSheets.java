package cc.holey.linenotificationenhancer;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.Context;
import android.content.Intent;
import android.text.InputType;
import android.view.View;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.Switch;
import android.widget.TextView;
import java.text.NumberFormat;

/** Sheets and labels shared by the settings pages. */
final class SettingSheets {
    private SettingSheets() { }

    static final int[] AUTO_CLEAR_LABELS = {R.string.auto_clear_never, R.string.auto_clear_1_day,
        R.string.auto_clear_3_days, R.string.auto_clear_7_days, R.string.auto_clear_30_days};

    static int autoClearIndex(long value) {
        for (int i = 0; i < AutoClear.VALUES.length; i++) if (AutoClear.VALUES[i] == value) return i;
        return 0;
    }

    /** The message limit as shown to people: a message count, or Unlimited. */
    static String limitLabel(Context context) {
        int limit = MessageLimitSettings.value(context);
        return limit == MessageBuffer.UNLIMITED_MESSAGES ? context.getString(R.string.message_limit_unlimited)
            : context.getResources().getQuantityString(R.plurals.conversation_message_count, limit, limit);
    }

    static String number(Context context, int value) {
        NumberFormat format = NumberFormat.getIntegerInstance(context.getResources().getConfiguration().getLocales().get(0));
        format.setGroupingUsed(false);
        return format.format(value);
    }

    /** Chooses when previews ({@code preview}) or enhanced notifications are cleared automatically. */
    static void autoClear(Activity activity, boolean preview, Runnable changed) {
        CharSequence[] labels = new CharSequence[AUTO_CLEAR_LABELS.length];
        for (int i = 0; i < labels.length; i++) labels[i] = activity.getString(AUTO_CLEAR_LABELS[i]);
        long current = preview ? RetentionSettings.previewValue(activity) : RetentionSettings.notificationValue(activity);
        StyledDialogs.choice(activity, preview ? R.drawable.ic_clear_all : R.drawable.ic_notifications,
            preview ? R.string.preview_auto_clear : R.string.notification_auto_clear,
            preview ? R.string.preview_auto_clear_notice : R.string.notification_auto_clear_notice,
            labels, autoClearIndex(current), index -> {
                AppState.prefs(activity).edit().putLong(preview ? RetentionSettings.PREVIEW_KEY
                    : RetentionSettings.NOTIFICATION_KEY, AutoClear.VALUES[index]).apply();
                if (LineNotificationService.instance != null) LineNotificationService.instance.applyRetentionSetting();
                activity.sendBroadcast(new Intent(activity.getPackageName() + ".UPDATED").setPackage(activity.getPackageName()));
                changed.run();
            });
    }

    /** Warning shown while the message limit is unlimited. */
    static LinearLayout unlimitedWarning(Context context) {
        LinearLayout banner = Banners.warning(context, R.string.message_limit_unlimited_warning_title);
        Banners.text(banner, context.getString(R.string.message_limit_unlimited_warning));
        return banner;
    }

    /**
     * A sheet for a whole number from {@code min} to {@code max}. With {@code allowUnlimited}, a switch
     * above the field chooses {@link MessageBuffer#UNLIMITED_MESSAGES} instead. Saving checks the range.
     */
    static AlertDialog number(Activity activity, int icon, int title, int notice, int fieldLabel, int fieldId, int value,
            int min, int max, boolean allowUnlimited, java.util.function.IntConsumer save) {
        AlertDialog[] shown = new AlertDialog[1];
        LinearLayout content = StyledDialogs.content(activity, icon, title, notice, false, null);
        int ink = Ui.color(activity, R.color.ink);
        Switch unlimited = Ui.toggle(activity);
        LinearLayout warning = unlimitedWarning(activity);
        boolean isUnlimited = allowUnlimited && value == MessageBuffer.UNLIMITED_MESSAGES;
        if (allowUnlimited) {
            LinearLayout row = Ui.horizontal(activity);
            row.setMinimumHeight(Ui.dp(activity, 52));
            row.addView(Ui.text(activity, activity.getText(R.string.message_limit_unlimited), Ui.Type.BODY, ink), Ui.weight(1));
            unlimited.setId(R.id.message_limit_unlimited);
            unlimited.setContentDescription(activity.getText(R.string.message_limit_unlimited));
            unlimited.setChecked(isUnlimited);
            row.addView(unlimited);
            row.setOnClickListener(view -> unlimited.toggle());
            content.addView(row, Ui.fill());
            warning.setVisibility(isUnlimited ? View.VISIBLE : View.GONE);
            LinearLayout.LayoutParams warningLayout = Ui.fill(); warningLayout.bottomMargin = Ui.dp(activity, 8);
            content.addView(warning, warningLayout);
        }
        TextView label = Ui.text(activity, activity.getText(fieldLabel), Ui.Type.LABEL, Ui.color(activity, R.color.muted));
        label.setPadding(Ui.dp(activity, 4), Ui.dp(activity, 6), 0, Ui.dp(activity, 6));
        EditText field = new EditText(activity); field.setId(fieldId);
        label.setLabelFor(fieldId);
        Ui.style(field, Ui.Type.TITLE, ink);
        field.setBackground(Ui.outlined(activity, Ui.color(activity, R.color.neutral_surface), Ui.color(activity, R.color.divider), 1, 16));
        field.setPadding(Ui.dp(activity, 16), Ui.dp(activity, 12), Ui.dp(activity, 16), Ui.dp(activity, 12));
        field.setInputType(InputType.TYPE_CLASS_NUMBER); field.setSingleLine(true);
        field.setImeOptions(android.view.inputmethod.EditorInfo.IME_ACTION_DONE);
        field.setText(number(activity, isUnlimited ? MessageBuffer.DEFAULT_MESSAGE_LIMIT : value)); field.setSelectAllOnFocus(true);
        content.addView(label, Ui.fill());
        content.addView(field, Ui.fill());
        Runnable enable = () -> {
            boolean on = allowUnlimited && unlimited.isChecked();
            field.setEnabled(!on); label.setEnabled(!on);
            field.setAlpha(on ? .4f : 1f); label.setAlpha(on ? .4f : 1f);
            warning.setVisibility(on ? View.VISIBLE : View.GONE);
            if (on) field.setError(null);
        };
        enable.run();
        unlimited.setOnCheckedChangeListener((button, checked) -> {
            enable.run();
            if (checked) warning.announceForAccessibility(activity.getString(R.string.message_limit_unlimited_warning_title)
                + ". " + activity.getString(R.string.message_limit_unlimited_warning));
        });
        Runnable accept = () -> {
            if (allowUnlimited && unlimited.isChecked()) { shown[0].dismiss(); save.accept(MessageBuffer.UNLIMITED_MESSAGES); return; }
            int entered = -1;
            try { entered = Integer.parseInt(field.getText().toString().trim()); } catch (NumberFormatException ignored) { }
            if (entered < min || entered > max) {
                field.setError(activity.getString(R.string.number_range_error, number(activity, min), number(activity, max)));
                field.requestFocus();
                return;
            }
            hideKeyboard(activity, field); shown[0].dismiss();
            if (entered != value) save.accept(entered);
        };
        field.setOnEditorActionListener((view, action, event) -> { accept.run(); return true; });
        LinearLayout actions = StyledDialogs.actions(activity);
        actions.setPadding(0, Ui.dp(activity, 18), 0, 0);
        StyledDialogs.action(activity, actions, R.string.cancel, () -> { hideKeyboard(activity, field); shown[0].dismiss(); }).setId(android.R.id.button2);
        StyledDialogs.primary(activity, actions, R.string.save, false, accept).setId(android.R.id.button1);
        content.addView(actions, Ui.fill());
        shown[0] = StyledDialogs.present(activity, content, null);
        return shown[0];
    }

    private static void hideKeyboard(Activity activity, View view) {
        activity.getSystemService(android.view.inputmethod.InputMethodManager.class).hideSoftInputFromWindow(view.getWindowToken(), 0);
    }
}

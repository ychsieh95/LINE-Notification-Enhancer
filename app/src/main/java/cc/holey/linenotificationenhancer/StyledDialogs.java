package cc.holey.linenotificationenhancer;

import android.app.Activity;
import android.app.AlertDialog;
import android.graphics.drawable.GradientDrawable;
import android.view.Gravity;
import android.view.View;
import android.view.Window;
import android.view.WindowManager;
import android.widget.Button;
import android.widget.FrameLayout;
import android.widget.ImageButton;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

/**
 * The app's dialogs, presented as bottom sheets on phones and as floating cards on wide screens: a handle,
 * an icon badge and title, an explanation, optional controls, and a row of actions.
 */
final class StyledDialogs {
    private StyledDialogs() {}

    static AlertDialog confirm(Activity activity, int icon, int title, int message,
            int positiveLabel, boolean destructive, Runnable positive) {
        return confirm(activity, icon, title, message, R.string.cancel, positiveLabel, destructive, positive);
    }

    /** As above, with a custom label for the button that closes without acting, such as Stay here. */
    static AlertDialog confirm(Activity activity, int icon, int title, int message, int cancelLabel,
            int positiveLabel, boolean destructive, Runnable positive) {
        return confirm(activity, icon, title, activity.getText(message), null, cancelLabel, positiveLabel,
            destructive, positive, null);
    }

    /**
     * The general confirmation: {@code message} may be built at run time or null, {@code extra} adds
     * controls below it, and {@code cancelled} runs when the sheet closes without the positive action,
     * whether by its cancel button, Back, or a tap outside.
     */
    static AlertDialog confirm(Activity activity, int icon, int title, CharSequence message, View extra,
            int cancelLabel, int positiveLabel, boolean destructive, Runnable positive, Runnable cancelled) {
        AlertDialog[] shown = new AlertDialog[1];
        LinearLayout content = content(activity, icon, title, message, destructive, null);
        if (extra != null) content.addView(extra, new LinearLayout.LayoutParams(-1, -2));
        LinearLayout actions = actions(activity);
        Button cancel = action(activity, actions, cancelLabel, () -> shown[0].cancel());
        cancel.setId(android.R.id.button2);
        Button accept = primary(activity, actions, positiveLabel, destructive, () -> {
            shown[0].dismiss();
            positive.run();
        });
        accept.setId(android.R.id.button1);
        content.addView(actions, new LinearLayout.LayoutParams(-1, -2));
        shown[0] = present(activity, content, cancelled);
        return shown[0];
    }

    /** An explanation with a single OK button, for details that do not fit beside a setting. */
    static AlertDialog info(Activity activity, int icon, int title, int message) {
        return info(activity, icon, title, activity.getText(message));
    }

    static AlertDialog info(Activity activity, int icon, int title, CharSequence message) {
        AlertDialog[] shown = new AlertDialog[1];
        LinearLayout content = content(activity, icon, title, message, false, null);
        LinearLayout actions = actions(activity);
        primary(activity, actions, R.string.got_it, false, () -> shown[0].dismiss()).setId(android.R.id.button1);
        content.addView(actions, new LinearLayout.LayoutParams(-1, -2));
        shown[0] = present(activity, content, null);
        return shown[0];
    }

    /**
     * Shows {@code content} as a sheet. Phones get a bottom sheet with rounded top corners that reaches
     * under the navigation bar; wide screens get a centered card no wider than 560dp.
     */
    static AlertDialog present(Activity activity, View content, Runnable cancelled) {
        return present(activity, content, cancelled, false);
    }

    static AlertDialog presentMenu(Activity activity, View content) {
        return present(activity, content, null, true);
    }

    private static AlertDialog present(Activity activity, View content, Runnable cancelled, boolean menu) {
        boolean wide = Ui.wide(activity);
        ScrollView scroll = new ScrollView(activity);
        scroll.setId(R.id.sheet_scroll);
        scroll.setFillViewport(false);
        scroll.addView(content);
        GradientDrawable surface = new GradientDrawable();
        surface.setColor(Ui.color(activity, R.color.surface));
        float corner = Ui.dp(activity, 28);
        surface.setCornerRadii(wide ? new float[] {corner, corner, corner, corner, corner, corner, corner, corner}
            : new float[] {corner, corner, corner, corner, 0, 0, 0, 0});
        scroll.setBackground(surface);
        scroll.setClipToOutline(true);
        int bottom = content.getPaddingBottom();
        if (!wide) Ui.insets(scroll, (left, top, right, inset) ->
            content.setPadding(content.getPaddingLeft(), content.getPaddingTop(), content.getPaddingRight(), bottom + inset));
        AlertDialog dialog = new AlertDialog.Builder(activity).create();
        dialog.setView(menu ? LovebirdsMenu.decorate(scroll) : scroll, 0, 0, 0, 0);
        if (cancelled != null) dialog.setOnCancelListener(ignored -> cancelled.run());
        // Set up the window before showing it, so its first layout already includes the navigation bar
        // inset; a wrap-content dialog window does not grow when its content gets taller afterwards.
        // create() builds the window's views without showing it, which the insets controller needs.
        dialog.create();
        Window window = dialog.getWindow();
        if (window != null) {
            int width = wide ? Math.min(Ui.dp(activity, 560), activity.getResources().getDisplayMetrics().widthPixels - Ui.dp(activity, 48))
                : WindowManager.LayoutParams.MATCH_PARENT;
            window.setLayout(width, WindowManager.LayoutParams.WRAP_CONTENT);
            window.setGravity(wide ? Gravity.CENTER : Gravity.BOTTOM);
            window.setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE);
            if (!wide && android.os.Build.VERSION.SDK_INT >= 30) {
                // A floating window normally stops above the navigation bar, leaving a strip of the dimmed
                // page below the sheet. Let the sheet reach the bottom edge, still moving up for the
                // keyboard, and pad its content by the navigation bar's height instead. Without
                // FLAG_LAYOUT_IN_SCREEN, the DecorView of a window whose height wraps its content keeps
                // the system bar insets to itself, so the sheet would see a bottom inset of 0 and its
                // buttons would sit under a 3-button navigation bar. Fitting the status bars instead
                // still keeps a tall sheet below the status bar.
                window.setDecorFitsSystemWindows(false);
                window.addFlags(WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN);
                window.setNavigationBarColor(android.graphics.Color.TRANSPARENT);
                window.setNavigationBarContrastEnforced(false);
                WindowManager.LayoutParams attributes = window.getAttributes();
                attributes.setFitInsetsTypes(android.view.WindowInsets.Type.ime() | android.view.WindowInsets.Type.statusBars());
                window.setAttributes(attributes);
                android.view.WindowInsetsController controller = window.getInsetsController();
                int lightBars = android.view.WindowInsetsController.APPEARANCE_LIGHT_NAVIGATION_BARS;
                if (controller != null) controller.setSystemBarsAppearance(ColorSettings.dark(activity) ? 0 : lightBars, lightBars);
            }
        }
        dialog.show();
        if (activity instanceof NavigationActivity) ((NavigationActivity) activity).sheetShown(dialog);
        return dialog;
    }

    /** Builds the sheet body; pass a null {@code close} to omit the top-right close control. */
    static LinearLayout content(Activity activity, int iconResource, int titleResource, int message, boolean destructive, Runnable close) {
        return content(activity, iconResource, titleResource, message == 0 ? null : activity.getText(message), destructive, close);
    }

    /** As above, with text built at run time; a null {@code message} leaves out the explanation. */
    static LinearLayout content(Activity activity, int iconResource, int titleResource, CharSequence message, boolean destructive, Runnable close) {
        int accent = Ui.color(activity, destructive ? R.color.danger_text : R.color.accent);
        int container = Ui.color(activity, destructive ? R.color.danger_surface : R.color.accent_surface);
        LinearLayout content = Ui.vertical(activity);
        boolean wide = Ui.wide(activity);
        content.setPadding(Ui.dp(activity, 24), Ui.dp(activity, wide ? 24 : 10), Ui.dp(activity, 24), Ui.dp(activity, 16));
        // Option lists reach 8dp into the side padding so a selected row's highlight surrounds its text;
        // without this the padding would clip the highlight's rounded ends.
        content.setClipToPadding(false);

        if (!wide) {
            View handle = new View(activity);
            handle.setBackground(Ui.rounded(activity, Ui.alpha(Ui.color(activity, R.color.muted), .4f), 2));
            handle.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
            LinearLayout.LayoutParams handleLayout = Ui.size(activity, 36, 4);
            handleLayout.gravity = Gravity.CENTER_HORIZONTAL; handleLayout.bottomMargin = Ui.dp(activity, 18);
            content.addView(handle, handleLayout);
        }

        FrameLayout header = new FrameLayout(activity);
        ImageView icon = Ui.badge(activity, iconResource, accent, container, 48);
        header.addView(icon, new FrameLayout.LayoutParams(Ui.dp(activity, 48), Ui.dp(activity, 48), Gravity.START | Gravity.CENTER_VERTICAL));
        if (close != null) {
            ImageButton closeButton = Ui.iconButton(activity, R.drawable.ic_close, activity.getString(R.string.screenshot_hint_close),
                Ui.color(activity, R.color.muted), close);
            header.addView(closeButton, new FrameLayout.LayoutParams(Ui.dp(activity, 48), Ui.dp(activity, 48), Gravity.END | Gravity.CENTER_VERTICAL));
        }
        content.addView(header, new LinearLayout.LayoutParams(-1, -2));

        TextView title = Ui.heading(activity, activity.getText(titleResource), Ui.Type.TITLE, Ui.color(activity, R.color.ink));
        title.setId(android.R.id.title);
        title.setPadding(0, Ui.dp(activity, 16), 0, message == null ? Ui.dp(activity, 12) : 0);
        content.addView(title, new LinearLayout.LayoutParams(-1, -2));

        if (message == null) return content;
        TextView body = Ui.text(activity, "", Ui.Type.BODY, Ui.color(activity, R.color.muted));
        body.setId(android.R.id.message);
        body.setText(hangingIndents(message, body.getPaint()));
        body.setTextAlignment(View.TEXT_ALIGNMENT_VIEW_START);
        // The SDK requires LineBreaker's inlined int, identical to Layout's value since API 23.
        //noinspection InlinedApi
        body.setBreakStrategy(android.graphics.text.LineBreaker.BREAK_STRATEGY_HIGH_QUALITY);
        body.setPadding(0, Ui.dp(activity, 10), 0, Ui.dp(activity, 14));
        content.addView(body, new LinearLayout.LayoutParams(-1, -2));
        return content;
    }

    /**
     * A sheet with one option per label; choosing an option applies it and closes. Pass 0 as
     * {@code notice} for no explanation.
     */
    static AlertDialog choice(Activity activity, int icon, int title, int notice, CharSequence[] labels, int selected,
            java.util.function.IntConsumer choose) {
        return choice(activity, icon, title, notice == 0 ? null : activity.getText(notice), labels, null, null, selected, choose);
    }

    /** As above, with an optional secondary line and icon for each option. */
    static AlertDialog choice(Activity activity, int icon, int title, CharSequence notice, CharSequence[] labels,
            CharSequence[] details, int[] icons, int selected, java.util.function.IntConsumer choose) {
        AlertDialog[] shown = new AlertDialog[1];
        LinearLayout content = content(activity, icon, title, notice, false, null);
        if (notice == null) content.getChildAt(content.getChildCount() - 1).setPadding(0, Ui.dp(activity, 16), 0, Ui.dp(activity, 8));
        LinearLayout options = Ui.vertical(activity);
        options.setId(R.id.sheet_options);
        for (int i = 0; i < labels.length; i++) {
            Ui.ChoiceRow option = new Ui.ChoiceRow(activity, labels[i], details == null ? null : details[i], icons == null ? 0 : icons[i]);
            option.setChecked(i == selected);
            final int index = i;
            option.setOnClickListener(view -> { shown[0].dismiss(); if (index != selected) choose.accept(index); });
            LinearLayout.LayoutParams layout = Ui.fill(); layout.bottomMargin = Ui.dp(activity, 2);
            options.addView(option, layout);
        }
        LinearLayout.LayoutParams optionsLayout = Ui.fill();
        optionsLayout.setMarginStart(-Ui.dp(activity, 8)); optionsLayout.setMarginEnd(-Ui.dp(activity, 8));
        // Choosing an option applies it and closes the sheet; swiping down, tapping outside, or Back
        // closes it unchanged, so the sheet needs no Cancel button.
        optionsLayout.bottomMargin = Ui.dp(activity, 8);
        content.addView(options, optionsLayout);
        shown[0] = presentMenu(activity, content);
        return shown[0];
    }

    private static final java.util.regex.Pattern LIST_MARKER = java.util.regex.Pattern.compile("^(?:\\d+[.)]|[•\\-])\\s+");

    /** Indents wrapped lines of numbered or bulleted paragraphs so they align after the marker. */
    static CharSequence hangingIndents(CharSequence text, android.text.TextPaint paint) {
        android.text.SpannableStringBuilder styled = new android.text.SpannableStringBuilder(text);
        int start = 0;
        while (start < styled.length()) {
            int end = android.text.TextUtils.indexOf(styled, '\n', start);
            int paragraphEnd = end < 0 ? styled.length() : end + 1;
            java.util.regex.Matcher marker = LIST_MARKER.matcher(styled.subSequence(start, end < 0 ? styled.length() : end));
            if (marker.find()) {
                int indent = Math.round(paint.measureText(styled, start, start + marker.end()));
                styled.setSpan(new android.text.style.LeadingMarginSpan.Standard(0, indent), start, paragraphEnd,
                        android.text.Spanned.SPAN_PARAGRAPH);
            }
            start = paragraphEnd;
        }
        return styled;
    }

    /** A row for sheet actions; buttons share its width equally. */
    static LinearLayout actions(Activity activity) {
        LinearLayout actions = Ui.horizontal(activity);
        actions.setPadding(0, Ui.dp(activity, 12), 0, 0);
        return actions;
    }

    /** A secondary sheet action, such as Cancel. */
    static Button action(Activity activity, LinearLayout actions, int label, Runnable action) {
        return add(actions, Ui.button(activity, activity.getText(label), 0, Ui.Kind.TONAL, action));
    }

    /** The main sheet action; red when it erases something. */
    static Button primary(Activity activity, LinearLayout actions, int label, boolean destructive, Runnable action) {
        return add(actions, Ui.button(activity, activity.getText(label), 0, destructive ? Ui.Kind.DANGER : Ui.Kind.FILLED, action));
    }

    private static Button add(LinearLayout actions, Button button) {
        button.setSingleLine(true);
        button.setAutoSizeTextTypeUniformWithConfiguration(11, 15, 1, android.util.TypedValue.COMPLEX_UNIT_SP);
        button.setPadding(Ui.dp(actions.getContext(), 8), 0, Ui.dp(actions.getContext(), 8), 0);
        LinearLayout.LayoutParams layout = new LinearLayout.LayoutParams(0, -2, 1);
        if (actions.getChildCount() > 0) layout.setMarginStart(Ui.dp(actions.getContext(), 10));
        actions.addView(button, layout);
        return button;
    }
}

package cc.holey.linenotificationenhancer;

import android.app.Activity;
import android.app.ActivityOptions;
import android.app.KeyguardManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.graphics.Typeface;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.Icon;
import android.os.Build;
import android.os.Bundle;
import android.os.Parcelable;
import android.util.Log;
import android.view.Gravity;
import android.view.View;
import android.view.WindowManager;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

/**
 * The full-screen incoming LINE call screen that Android opens on the lock screen when the user chooses
 * Full screen. LINE's buttons send LINE's own pending intents; Ignore only silences this app.
 */
public final class CallScreenActivity extends Activity {
    /** The call screen on display, so the app can close it when LINE's call stops ringing. */
    private static CallScreenActivity current;
    private static final String TAG = "LineCallScreen";
    private final android.os.Handler handler = new android.os.Handler(android.os.Looper.getMainLooper());
    private String key;

    @Override protected void attachBaseContext(Context base) {
        super.attachBaseContext(ThemeSettings.context(AppState.localized(base)));
    }

    @Override public void onCreate(Bundle state) {
        setTheme(R.style.AppTheme); getTheme().applyStyle(ColorSettings.style(this), true);
        super.onCreate(state);
        if (Build.VERSION.SDK_INT >= 27) { setShowWhenLocked(true); setTurnScreenOn(true); }
        else getWindow().addFlags(WindowManager.LayoutParams.FLAG_SHOW_WHEN_LOCKED
            | WindowManager.LayoutParams.FLAG_TURN_SCREEN_ON);
        getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
        ScreenshotSettings.apply(this);
        show(getIntent());
    }

    @Override protected void onNewIntent(Intent intent) {
        super.onNewIntent(intent); setIntent(intent); show(intent);
    }

    @Override protected void onDestroy() {
        handler.removeCallbacksAndMessages(null);
        if (current == this) current = null;
        super.onDestroy();
    }

    /** Closes the call screen for this LINE call, if it is showing. */
    static void close(String lineKey) {
        CallScreenActivity screen = current;
        if (screen != null && lineKey.equals(screen.key)) screen.runOnUiThread(screen::finish);
    }

    private int dp(int value) { return Math.round(value * getResources().getDisplayMetrics().density); }
    private int color(int resource) { return ColorSettings.color(this, resource); }

    private void show(Intent intent) {
        key = intent.getStringExtra(CallAlerts.EXTRA_KEY);
        if (key == null) { finish(); return; }
        current = this;
        String caller = intent.getStringExtra(CallAlerts.EXTRA_CALLER);
        String detail = intent.getStringExtra(CallAlerts.EXTRA_DETAIL);
        Parcelable[] actions = intent.getParcelableArrayExtra(CallAlerts.EXTRA_ACTIONS);
        String[] labels = intent.getStringArrayExtra(CallAlerts.EXTRA_LABELS);
        int[] roles = intent.getIntArrayExtra(CallAlerts.EXTRA_ROLES);
        Icon icon = intent.getParcelableExtra(CallAlerts.EXTRA_ICON);

        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setGravity(Gravity.CENTER_HORIZONTAL);
        // A soft wash of the accent fades into the page, so the caller stands out in every theme.
        root.setBackground(new GradientDrawable(GradientDrawable.Orientation.TOP_BOTTOM,
            new int[] {color(R.color.accent_surface), color(R.color.page_background), color(R.color.page_background)}));
        Ui.edgeToEdge(this);
        Ui.insets(root, (left, top, right, bottom) ->
            root.setPadding(dp(28) + left, dp(48) + top, dp(28) + right, dp(36) + bottom));

        TextView heading = text(getString(R.string.call_incoming), 16, color(R.color.accent), false);
        heading.setTypeface(Ui.MEDIUM);
        heading.setLetterSpacing(0.04f);
        root.addView(heading);
        View space = new View(this);
        root.addView(space, new LinearLayout.LayoutParams(1, dp(36)));

        // The caller's avatar inside a ring that keeps pulsing while the call rings.
        android.widget.FrameLayout portrait = new android.widget.FrameLayout(this);
        portrait.addView(new Ui.Pulse(this, color(R.color.accent), true), new android.widget.FrameLayout.LayoutParams(dp(220), dp(220), Gravity.CENTER));
        ImageView avatar = new ImageView(this);
        avatar.setBackground(Ui.oval(color(R.color.surface))); avatar.setClipToOutline(true);
        avatar.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
        Drawable image = icon == null ? null : icon.loadDrawable(this);
        if (image != null) { avatar.setImageDrawable(image); avatar.setScaleType(ImageView.ScaleType.CENTER_CROP); }
        else avatar.setImageDrawable(new Ui.Monogram(Ui.initial(caller), Ui.avatarFill(this, caller), Ui.nameColor(this, caller)));
        avatar.setElevation(dp(6));
        portrait.addView(avatar, new android.widget.FrameLayout.LayoutParams(dp(124), dp(124), Gravity.CENTER));
        root.addView(portrait, new LinearLayout.LayoutParams(dp(220), dp(220)));

        TextView name = text(caller == null ? "" : caller, 32, color(R.color.ink), true);
        name.setLetterSpacing(-0.01f);
        LinearLayout.LayoutParams nameLayout = new LinearLayout.LayoutParams(-2, -2);
        nameLayout.topMargin = dp(8);
        root.addView(name, nameLayout);
        if (detail != null && !detail.equals(caller)) {
            TextView subtitle = text(detail, 17, color(R.color.muted), false);
            LinearLayout.LayoutParams subtitleLayout = new LinearLayout.LayoutParams(-2, -2);
            subtitleLayout.topMargin = dp(8);
            root.addView(subtitle, subtitleLayout);
        }

        View fill = new View(this);
        root.addView(fill, new LinearLayout.LayoutParams(1, 0, 1));
        // One row of red Decline, gray Ignore, and green Answer, in the order chosen on Home.
        LinearLayout buttons = new LinearLayout(this);
        buttons.setOrientation(LinearLayout.HORIZONTAL);
        buttons.setBaselineAligned(false);
        root.addView(buttons, new LinearLayout.LayoutParams(-1, -2));
        buttons.setPadding(0, 0, 0, dp(8));
        java.util.List<View> cells = new java.util.ArrayList<>();
        java.util.List<Integer> places = new java.util.ArrayList<>();
        String buttonOrder = CallAlerts.buttonOrder(this);
        int count = actions == null || labels == null ? 0 : Math.min(actions.length, labels.length);
        for (int i = 0; i < count; i++) {
            if (!(actions[i] instanceof PendingIntent)) continue;
            PendingIntent action = (PendingIntent) actions[i];
            int role = roles != null && i < roles.length ? roles[i] : CallRules.ROLE_OTHER;
            cells.add(callButton(labels[i], role, () -> sendLineAction(action)));
            places.add(CallRules.position(role, buttonOrder));
        }
        // Ignore only silences this app, so it is a neutral gray, apart from LINE's green and red.
        cells.add(callButton(getString(R.string.call_ignore), CallRules.ROLE_IGNORE, () -> { CallAlerts.ignore(this, key); finish(); }));
        places.add(CallRules.position(CallRules.ROLE_IGNORE, buttonOrder));
        Integer[] order = new Integer[cells.size()];
        for (int i = 0; i < order.length; i++) order[i] = i;
        java.util.Arrays.sort(order, (a, b) -> Integer.compare(places.get(a), places.get(b)));
        for (int index : order) buttons.addView(cells.get(index), new LinearLayout.LayoutParams(0, -2, 1));

        setContentView(root);
        root.requestApplyInsets();
    }

    /** A round call button with its icon, colored by role, and the label underneath. */
    private View callButton(String label, int role, Runnable action) {
        int fill, tint, icon;
        if (role == CallRules.ROLE_ANSWER || role == CallRules.ROLE_DECLINE) {
            fill = CallAlerts.roleColor(this, role); tint = getColor(R.color.on_call_button);
            icon = role == CallRules.ROLE_ANSWER ? R.drawable.ic_line_call_answer : R.drawable.ic_line_call_decline;
        } else {
            fill = color(R.color.neutral_surface); tint = color(R.color.ink);
            icon = role == CallRules.ROLE_IGNORE ? R.drawable.ic_close : R.drawable.ic_open_external;
        }
        LinearLayout cell = new LinearLayout(this);
        cell.setOrientation(LinearLayout.VERTICAL);
        cell.setGravity(Gravity.CENTER_HORIZONTAL);
        android.widget.ImageButton circle = new android.widget.ImageButton(this);
        GradientDrawable background = new GradientDrawable();
        background.setShape(GradientDrawable.OVAL); background.setColor(fill);
        circle.setBackground(new android.graphics.drawable.RippleDrawable(
            android.content.res.ColorStateList.valueOf(0x33ffffff), background, null));
        circle.setImageResource(icon); circle.setColorFilter(tint);
        circle.setScaleType(ImageView.ScaleType.CENTER_INSIDE);
        circle.setPadding(dp(22), dp(22), dp(22), dp(22));
        circle.setContentDescription(label);
        circle.setElevation(role == CallRules.ROLE_ANSWER || role == CallRules.ROLE_DECLINE ? dp(4) : 0);
        circle.setOnClickListener(view -> action.run());
        cell.addView(circle, new LinearLayout.LayoutParams(dp(76), dp(76)));
        TextView caption = text(label, 15, color(R.color.ink), false);
        caption.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
        caption.setMaxLines(2);
        LinearLayout.LayoutParams captionLayout = new LinearLayout.LayoutParams(-2, -2);
        captionLayout.topMargin = dp(10);
        cell.addView(caption, captionLayout);
        return cell;
    }

    private TextView text(String value, int size, int color, boolean bold) {
        TextView view = new TextView(this);
        view.setText(value); view.setTextSize(size); view.setTextColor(color);
        view.setGravity(Gravity.CENTER);
        if (bold) view.setTypeface(Typeface.create(Typeface.DEFAULT, Typeface.BOLD));
        return view;
    }

    /**
     * Sends LINE's own Answer or Decline. An action that opens LINE's call screen needs the device
     * unlocked, so it first asks Android to dismiss the lock screen and waits until it is gone; some
     * devices report success while the lock screen is still showing, and Android then drops the launch.
     */
    private void sendLineAction(PendingIntent action) {
        KeyguardManager keyguard = getSystemService(KeyguardManager.class);
        boolean opensScreen = Build.VERSION.SDK_INT < 31 || action.isActivity();
        // While this screen covers the lock screen, Android can report the keyguard as not locked even
        // though a PIN, pattern, or fingerprint is still needed, so also check whether the device is locked.
        boolean locked = locked(keyguard);
        Log.i(TAG, "LINE call button: opensScreen=" + opensScreen + " keyguard=" + keyguard.isKeyguardLocked()
            + " device=" + keyguard.isDeviceLocked());
        if (!opensScreen || !locked) { send(action); return; }
        keyguard.requestDismissKeyguard(this, new KeyguardManager.KeyguardDismissCallback() {
            @Override public void onDismissSucceeded() {
                Log.i(TAG, "lock screen dismissed; still locked=" + locked(keyguard));
                whenUnlocked(keyguard, action, 0);
            }
            // The user backed out of unlocking: keep the call screen so they can try again.
            @Override public void onDismissCancelled() { Log.i(TAG, "unlock cancelled"); }
            @Override public void onDismissError() { Log.w(TAG, "unlock request failed"); send(action); }
        });
    }

    private static boolean locked(KeyguardManager keyguard) {
        return keyguard.isKeyguardLocked() || keyguard.isDeviceLocked();
    }

    /** Sends the action once the lock screen is really gone, checking for up to three seconds. */
    private void whenUnlocked(KeyguardManager keyguard, PendingIntent action, int attempt) {
        if (!locked(keyguard) || attempt >= 30) {
            if (attempt >= 30) Log.w(TAG, "lock screen still showing; sending anyway");
            send(action);
        } else handler.postDelayed(() -> whenUnlocked(keyguard, action, attempt + 1), 100);
    }

    @SuppressWarnings("deprecation")
    private void send(PendingIntent action) {
        Bundle options = null;
        if (Build.VERSION.SDK_INT >= 36) {
            // Android 16 limits the older "allowed" mode to visible apps; the user tapped this button,
            // so let LINE's pending intent open LINE's call screen even as this screen closes.
            options = ActivityOptions.makeBasic().setPendingIntentBackgroundActivityStartMode(
                ActivityOptions.MODE_BACKGROUND_ACTIVITY_START_ALLOW_ALWAYS).toBundle();
        } else if (Build.VERSION.SDK_INT >= 34) {
            options = ActivityOptions.makeBasic().setPendingIntentBackgroundActivityStartMode(
                ActivityOptions.MODE_BACKGROUND_ACTIVITY_START_ALLOWED).toBundle();
        }
        try {
            action.send(this, 0, null, null, null, null, options);
            Log.i(TAG, "sent LINE call button; opensScreen=" + (Build.VERSION.SDK_INT < 31 || action.isActivity()));
        } catch (PendingIntent.CanceledException canceled) {
            Log.w(TAG, "LINE call button no longer available");
        }
        // The user has handled the call, so stop this app's ringtone either way.
        CallAlerts.ignore(this, key);
        finish();
    }
}

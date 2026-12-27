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
        // Sideways there is no room to stack them, so the caller goes beside the buttons.
        boolean wide = getResources().getConfiguration().orientation == android.content.res.Configuration.ORIENTATION_LANDSCAPE;
        root.setOrientation(wide ? LinearLayout.HORIZONTAL : LinearLayout.VERTICAL);
        root.setGravity(Gravity.CENTER);
        // A soft wash of the accent fades into the page, so the caller stands out in every theme.
        root.setBackground(new GradientDrawable(GradientDrawable.Orientation.TOP_BOTTOM,
            new int[] {color(R.color.accent_surface), color(R.color.page_background), color(R.color.page_background)}));
        Ui.edgeToEdge(this);
        Ui.insets(root, (left, top, right, bottom) ->
            root.setPadding(dp(28) + left, dp(wide ? 16 : 48) + top, dp(28) + right, dp(wide ? 12 : 36) + bottom));

        // The caller takes the space the buttons leave, so the buttons stay on screen however short it is.
        CallerPanel top = new CallerPanel(this);
        if (wide) top.setGravity(Gravity.CENTER);
        root.addView(top, wide ? new LinearLayout.LayoutParams(0, -1, 1) : new LinearLayout.LayoutParams(-1, 0, 1));
        LinearLayout controls = new LinearLayout(this);
        controls.setOrientation(LinearLayout.VERTICAL);
        controls.setGravity(Gravity.CENTER_HORIZONTAL);
        root.addView(controls, wide ? new LinearLayout.LayoutParams(0, -2, 1) : new LinearLayout.LayoutParams(-1, -2));

        TextView heading = text(getString(R.string.call_incoming), 16, color(R.color.accent), false);
        heading.setTypeface(Ui.MEDIUM);
        heading.setLetterSpacing(0.04f);
        top.addView(heading);
        View space = new View(this);
        top.addView(space, new LinearLayout.LayoutParams(1, dp(36)));

        // The caller's avatar inside a ring that keeps pulsing while the call rings.
        android.widget.FrameLayout portrait = new android.widget.FrameLayout(this);
        portrait.addView(new Ui.Pulse(this, color(R.color.accent), true), new android.widget.FrameLayout.LayoutParams(-1, -1));
        ImageView avatar = new ImageView(this);
        avatar.setBackground(Ui.oval(color(R.color.surface))); avatar.setClipToOutline(true);
        avatar.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
        Drawable image = icon == null ? null : icon.loadDrawable(this);
        if (image != null) { avatar.setImageDrawable(image); avatar.setScaleType(ImageView.ScaleType.CENTER_CROP); }
        else avatar.setImageDrawable(new Ui.Monogram(Ui.initial(caller), Ui.avatarFill(this, caller), Ui.nameColor(this, caller)));
        avatar.setElevation(dp(6));
        portrait.addView(avatar, new android.widget.FrameLayout.LayoutParams(-1, -1, Gravity.CENTER));
        top.addPortrait(portrait, avatar);

        TextView name = text(caller == null ? "" : caller, 32, color(R.color.ink), true);
        name.setLetterSpacing(-0.01f);
        LinearLayout.LayoutParams nameLayout = new LinearLayout.LayoutParams(-2, -2);
        nameLayout.topMargin = dp(8);
        top.addView(name, nameLayout);
        if (detail != null && !detail.equals(caller)) {
            TextView subtitle = text(detail, 17, color(R.color.muted), false);
            LinearLayout.LayoutParams subtitleLayout = new LinearLayout.LayoutParams(-2, -2);
            subtitleLayout.topMargin = dp(8);
            top.addView(subtitle, subtitleLayout);
        }

        java.util.List<View> cells = new java.util.ArrayList<>();
        java.util.List<Integer> cellRoles = new java.util.ArrayList<>();
        int count = actions == null || labels == null ? 0 : Math.min(actions.length, labels.length);
        for (int i = 0; i < count; i++) {
            if (!(actions[i] instanceof PendingIntent)) continue;
            PendingIntent action = (PendingIntent) actions[i];
            int role = roles != null && i < roles.length ? roles[i] : CallRules.ROLE_OTHER;
            cells.add(callButton(labels[i], role, () -> sendLineAction(action)));
            cellRoles.add(role);
        }
        // Ignore only silences this app, so it is a neutral gray, apart from LINE's green and red.
        View ignore = callButton(getString(R.string.call_ignore), CallRules.ROLE_IGNORE, () -> { CallAlerts.ignore(this, key); finish(); });
        String gesture = CallAlerts.gesture(this);
        boolean center = CallRules.GESTURE_CENTER.equals(gesture), up = CallRules.GESTURE_UP.equals(gesture);
        if (center || up) {
            root.setClipChildren(false); controls.setClipChildren(false); // Buttons rise out of their row.
            TextView hint = text(getString(center ? R.string.call_swipe_center_hint : R.string.call_swipe_hint), 15, color(R.color.muted), false);
            // Screen readers activate the buttons without a swipe, so the hint would mislead there.
            hint.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
            LinearLayout.LayoutParams hintLayout = new LinearLayout.LayoutParams(-2, -2);
            hintLayout.bottomMargin = dp(center ? 20 : 12);
            controls.addView(hint, hintLayout);
        }
        if (center) addCenterButtons(controls, cells, cellRoles, ignore);
        else {
            cells.add(ignore); cellRoles.add(CallRules.ROLE_IGNORE);
            addRow(controls, cells, cellRoles, up);
        }

        setContentView(root);
        root.requestApplyInsets();
    }

    /** The caller above the buttons. On a short screen the portrait shrinks, or goes, so the name still fits. */
    @android.annotation.SuppressLint("ViewConstructor") // Created in code.
    private static final class CallerPanel extends LinearLayout {
        private View portrait, avatar;
        CallerPanel(Context c) {
            super(c); setOrientation(VERTICAL); setGravity(Gravity.CENTER_HORIZONTAL);
            setPadding(0, 0, 0, Ui.dp(c, 12)); // Keeps the caller off the buttons on a short screen.
        }
        void addPortrait(View portrait, View avatar) {
            this.portrait = portrait; this.avatar = avatar;
            addView(portrait, new LayoutParams(0, 0));
        }
        @Override protected void onMeasure(int width, int height) {
            int full = Ui.dp(getContext(), 220);
            size(full);
            super.onMeasure(width, MeasureSpec.makeMeasureSpec(0, MeasureSpec.UNSPECIFIED));
            int left = full - Math.max(0, getMeasuredHeight() - MeasureSpec.getSize(height));
            size(left < Ui.dp(getContext(), 64) ? 0 : left);
            super.onMeasure(width, height);
        }
        private void size(int pixels) {
            android.view.ViewGroup.LayoutParams outer = portrait.getLayoutParams(), inner = avatar.getLayoutParams();
            outer.width = outer.height = pixels;
            inner.width = inner.height = pixels * 124 / 220;
            portrait.forceLayout(); avatar.forceLayout();
        }
    }

    /**
     * One row of red Decline, gray Ignore, and green Answer, in the order chosen on LINE calls. With
     * {@code up}, every button is dragged up instead of tapped, and arrows above it show the way.
     */
    private void addRow(LinearLayout controls, java.util.List<View> cells, java.util.List<Integer> roles, boolean up) {
        LinearLayout buttons = new LinearLayout(this);
        buttons.setBaselineAligned(false);
        buttons.setPadding(0, 0, 0, dp(8));
        controls.addView(buttons, new LinearLayout.LayoutParams(-1, -2));
        String chosen = CallAlerts.buttonOrder(this);
        Integer[] order = new Integer[cells.size()];
        for (int i = 0; i < order.length; i++) order[i] = i;
        java.util.Arrays.sort(order, (a, b) -> Integer.compare(
            CallRules.position(roles.get(a), chosen), CallRules.position(roles.get(b), chosen)));
        for (int index : order) buttons.addView(cells.get(index), new LinearLayout.LayoutParams(0, -2, 1));
        if (!up) return;
        letButtonsOut(buttons);
        for (int i = 0; i < cells.size(); i++) {
            LinearLayout cell = (LinearLayout) cells.get(i);
            View circle = cell.getChildAt(0), arrows = new SwipeArrows(this, color(R.color.muted), 0);
            LinearLayout.LayoutParams layout = new LinearLayout.LayoutParams(dp(28), dp(28));
            layout.bottomMargin = dp(8);
            cell.addView(arrows, 0, layout);
            makeSwiped(cell, circle, roles.get(i), cells, null, buttons, arrows);
        }
    }

    /**
     * Answer and Decline on either side of a target, and Ignore below it, each dragged straight to the
     * target. A LINE button whose purpose is unknown takes a free side.
     */
    private void addCenterButtons(LinearLayout controls, java.util.List<View> cells, java.util.List<Integer> roles, View ignore) {
        LinearLayout area = new LinearLayout(this);
        area.setBaselineAligned(false);
        area.setPadding(0, 0, 0, dp(8));
        controls.addView(area, new LinearLayout.LayoutParams(-1, -2));

        int left = -1, right = -1;
        String order = CallAlerts.buttonOrder(this);
        for (int i = 0; i < cells.size(); i++) if (roles.get(i) != CallRules.ROLE_OTHER) {
            if (CallRules.leftOfCenter(roles.get(i), order)) left = i; else right = i;
        }
        for (int i = 0; i < cells.size(); i++) if (roles.get(i) == CallRules.ROLE_OTHER) {
            if (left < 0) left = i; else if (right < 0) right = i;
        }

        LinearLayout center = new LinearLayout(this);
        center.setOrientation(LinearLayout.VERTICAL);
        center.setGravity(Gravity.CENTER_HORIZONTAL);
        SwipeTarget target = new SwipeTarget(this, color(R.color.muted));
        target.setId(R.id.call_swipe_target);
        center.addView(target, new LinearLayout.LayoutParams(dp(76), dp(76)));
        View fromBelow = new SwipeArrows(this, color(R.color.muted), 0);
        LinearLayout.LayoutParams belowLayout = new LinearLayout.LayoutParams(dp(28), dp(28));
        belowLayout.topMargin = belowLayout.bottomMargin = dp(8);
        center.addView(fromBelow, belowLayout);
        center.addView(ignore);

        View fromLeft = new SwipeArrows(this, color(R.color.muted), 90), fromRight = new SwipeArrows(this, color(R.color.muted), -90);
        fromLeft.setVisibility(left < 0 ? View.INVISIBLE : View.VISIBLE);
        fromRight.setVisibility(right < 0 ? View.INVISIBLE : View.VISIBLE);
        LinearLayout.LayoutParams besideLayout = new LinearLayout.LayoutParams(dp(28), dp(28));
        besideLayout.topMargin = dp(24); // Level with the middle of the 76 dp buttons.
        area.addView(left < 0 ? new View(this) : cells.get(left), new LinearLayout.LayoutParams(0, -2, 1));
        area.addView(fromLeft, besideLayout);
        area.addView(center, new LinearLayout.LayoutParams(-2, -2));
        area.addView(fromRight, new LinearLayout.LayoutParams(besideLayout));
        area.addView(right < 0 ? new View(this) : cells.get(right), new LinearLayout.LayoutParams(0, -2, 1));

        letButtonsOut(area); letButtonsOut(center);
        java.util.List<View> all = new java.util.ArrayList<>(cells);
        all.add(ignore);
        for (int i = 0; i < all.size(); i++) {
            LinearLayout cell = (LinearLayout) all.get(i);
            int role = i < cells.size() ? roles.get(i) : CallRules.ROLE_IGNORE;
            makeSwiped(cell, cell.getChildAt(0), role, all, target, area, fromLeft, fromRight, fromBelow);
        }
    }

    /**
     * Lets swiped buttons draw outside {@code group}. A second finger there reaches the button already
     * held, which cancels the swipe, rather than start another one.
     */
    private static void letButtonsOut(android.view.ViewGroup group) {
        group.setClipChildren(false); group.setClipToPadding(false); group.setMotionEventSplittingEnabled(false);
    }

    /** Swipes {@code circle} to {@code target}, or up without one. Meanwhile the other buttons and {@code arrows} fade. */
    // A swiped button keeps its click listener, which screen readers and keyboards use instead.
    @android.annotation.SuppressLint("ClickableViewAccessibility")
    private void makeSwiped(LinearLayout cell, View circle, int role, java.util.List<View> all, SwipeTarget target,
            LinearLayout area, View... arrows) {
        int tint = role == CallRules.ROLE_ANSWER || role == CallRules.ROLE_DECLINE ? CallAlerts.roleColor(this, role) : color(R.color.ink);
        cell.setClipChildren(false);
        circle.setOnTouchListener(new CallButtonSwipe(circle, target, area, new CallButtonSwipe.Listener() {
            @Override public void held(boolean held) {
                cell.setTranslationZ(held ? dp(1) : 0); // Above the target it is dragged onto.
                for (View other : all) if (other != cell) other.animate().alpha(held ? 0.35f : 1).setDuration(150);
                for (View arrow : arrows) arrow.animate().alpha(held ? 0 : 1).setDuration(150);
            }
            // The target lights up, or without one the button grows, while letting go would use the button.
            @Override public void reached(boolean reached) {
                if (target != null) target.light(reached, tint);
                else circle.animate().scaleX(reached ? 1.15f : 1).scaleY(reached ? 1.15f : 1).setDuration(120);
            }
        }));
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

    /** The dashed circle that swiped buttons are dragged to; it grows and takes the button's color once reached. */
    @android.annotation.SuppressLint("ViewConstructor") // Created in code with its color.
    private static final class SwipeTarget extends View {
        private final GradientDrawable ring = new GradientDrawable();
        private final int line;
        SwipeTarget(Context c, int line) {
            super(c);
            this.line = line;
            ring.setShape(GradientDrawable.OVAL);
            setBackground(ring);
            setImportantForAccessibility(IMPORTANT_FOR_ACCESSIBILITY_NO);
            light(false, 0);
        }
        void light(boolean on, int tint) {
            int width = Math.round(Ui.dp(getContext(), on ? 2 : 1.5f)), dash = on ? 0 : Math.round(Ui.dp(getContext(), 5));
            ring.setColor(on ? tint & 0x00ffffff | 0x33000000 : 0);
            ring.setStroke(width, on ? tint : line, dash, dash);
            float scale = on ? 1.22f : 1;
            animate().scaleX(scale).scaleY(scale).setDuration(120);
        }
    }

    /** Two chevrons pointing the way that light up in turn while the call rings, or stay still when animations are off. */
    @android.annotation.SuppressLint("ViewConstructor") // Created in code with its tint and direction.
    private static final class SwipeArrows extends View {
        private final android.graphics.Paint paint = new android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG);
        private final android.graphics.Path chevron = new android.graphics.Path();
        private final int alpha;
        private android.animation.ValueAnimator animator;
        private float phase = 0.5f;
        /** {@code degrees} turns the upward chevrons clockwise. */
        SwipeArrows(Context c, int tint, float degrees) {
            super(c);
            paint.setStyle(android.graphics.Paint.Style.STROKE); paint.setColor(tint);
            paint.setStrokeWidth(Ui.dp(c, 2)); paint.setStrokeCap(android.graphics.Paint.Cap.ROUND);
            paint.setStrokeJoin(android.graphics.Paint.Join.ROUND);
            alpha = paint.getAlpha();
            setRotation(degrees);
            setImportantForAccessibility(IMPORTANT_FOR_ACCESSIBILITY_NO);
        }
        @Override protected void onDraw(android.graphics.Canvas canvas) {
            float unit = getHeight() / 28f, middle = getWidth() / 2f;
            for (int i = 0; i < 2; i++) { // The first is nearer the button and lights up first.
                float tip = (i == 0 ? 15 : 7) * unit;
                chevron.rewind();
                chevron.moveTo(middle - 5 * unit, tip + 5 * unit);
                chevron.lineTo(middle, tip);
                chevron.lineTo(middle + 5 * unit, tip + 5 * unit);
                double wave = 0.5 + 0.5 * Math.cos(2 * Math.PI * (phase - (i == 0 ? 0.2 : 0.5)));
                paint.setAlpha(Math.round(alpha * (0.35f + 0.65f * (float) wave)));
                canvas.drawPath(chevron, paint);
            }
        }
        @Override protected void onAttachedToWindow() {
            super.onAttachedToWindow();
            if (!Ui.motion()) return;
            animator = android.animation.ValueAnimator.ofFloat(0, 1);
            animator.setDuration(1400);
            animator.setInterpolator(new android.view.animation.LinearInterpolator());
            animator.setRepeatCount(android.animation.ValueAnimator.INFINITE);
            animator.addUpdateListener(value -> { phase = (float) value.getAnimatedValue(); invalidate(); });
            animator.start();
        }
        @Override protected void onDetachedFromWindow() {
            if (animator != null) { animator.cancel(); animator = null; }
            super.onDetachedFromWindow();
        }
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

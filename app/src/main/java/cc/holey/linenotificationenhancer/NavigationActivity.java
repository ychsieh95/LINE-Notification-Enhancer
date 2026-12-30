package cc.holey.linenotificationenhancer;

import android.app.Activity;
import android.content.Context;
import android.content.Intent;
import android.graphics.Bitmap;
import android.graphics.drawable.ColorDrawable;
import android.graphics.drawable.Drawable;
import android.os.Handler;
import android.os.Looper;
import android.view.PixelCopy;
import android.view.View;
import android.view.ViewGroup;
import android.widget.FrameLayout;
import android.widget.ImageView;

/**
 * Base for every app page: applies the chosen language, appearance, and accent, draws edge to edge, and
 * watches for screenshots. Navigation is hierarchical: Conversations is the root, and the Control center
 * and its pages open on top of it.
 */
public abstract class NavigationActivity extends Activity {
    static final String EXTRA_PAGE = "navigation_page";
    private String appliedLocales;
    private int appliedNight;
    private String appliedColor;
    private ThemePreset appliedPreset;
    private Object screenCaptureCallback;
    /** A picture of the page as it was before {@link #restart}, which the rebuilt page fades out over itself. */
    private static Bitmap handoff;
    private boolean restarting;
    /** Whether the page and its sheets are hidden because the app is locked. */
    private boolean covered;
    private final java.util.List<java.lang.ref.WeakReference<android.app.Dialog>> sheets = new java.util.ArrayList<>();
    protected int ACCENT, INK, MUTED, BG;
    @Override protected void attachBaseContext(Context base) {
        appliedColor = ColorSettings.value(base);
        appliedPreset = ThemePreset.current(base);
        Context localized = ThemeSettings.context(AppState.localized(base));
        appliedNight = localized.getResources().getConfiguration().uiMode & android.content.res.Configuration.UI_MODE_NIGHT_MASK;
        appliedLocales = localized.getResources().getConfiguration().getLocales().toLanguageTags();
        super.attachBaseContext(localized);
    }
    @Override public void onCreate(android.os.Bundle state) {
        setTheme(R.style.AppTheme); getTheme().applyStyle(ColorSettings.style(this), true); super.onCreate(state);
        ScreenshotSettings.apply(this);
        ACCENT = color(R.color.accent); INK = color(R.color.ink);
        MUTED = color(R.color.muted); BG = color(R.color.page_background);
        getWindow().getDecorView().setBackgroundColor(BG);
        Ui.edgeToEdge(this);
        Bitmap picture = handoff;
        handoff = null;
        if (picture != null) fadeFrom(picture);
    }

    private Drawable pageBackground() {
        if (appliedPreset != ThemePreset.TECHNOLOGY) return new ColorDrawable(BG);
        return new CircuitBackground(getResources().getDisplayMetrics().density, BG, ACCENT, ColorSettings.dark(this));
    }

    protected void setPageBackground(FrameLayout root) {
        root.setBackground(pageBackground());
        if (appliedPreset == ThemePreset.LOVEBIRDS) {
            root.addView(new LovebirdsBackground(this), new FrameLayout.LayoutParams(-1, -1));
        }
    }

    /**
     * Rebuilds the page after the language, appearance, or accent changed. The old page is captured first and
     * cross-fades into the new one, so the page does not flash while it is rebuilt.
     */
    protected void restart() {
        if (restarting) return;
        restarting = true;
        View decor = getWindow().getDecorView();
        if (!Ui.motion() || !decor.isAttachedToWindow() || decor.getWidth() == 0 || decor.getHeight() == 0) { recreate(); return; }
        Bitmap picture = Bitmap.createBitmap(decor.getWidth(), decor.getHeight(), Bitmap.Config.ARGB_8888);
        try {
            PixelCopy.request(getWindow(), picture, result -> {
                if (isFinishing() || isDestroyed()) return;
                handoff = result == PixelCopy.SUCCESS ? picture : null;
                recreate();
            }, new Handler(Looper.getMainLooper()));
        } catch (IllegalArgumentException noSurface) {
            recreate();
        }
    }

    private void fadeFrom(Bitmap picture) {
        ImageView cover = new ImageView(this);
        cover.setImageBitmap(picture);
        cover.setScaleType(ImageView.ScaleType.MATRIX);
        cover.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO_HIDE_DESCENDANTS);
        cover.setElevation(Ui.dp(this, 64));
        ViewGroup decor = (ViewGroup) getWindow().getDecorView();
        decor.addView(cover, new ViewGroup.LayoutParams(-1, -1));
        cover.animate().alpha(0f).setStartDelay(60).setDuration(220).withEndAction(() -> {
            decor.removeView(cover);
            picture.recycle();
        }).start();
    }
    /** Whether the app lock covers this page; the lock screen itself is the exception. */
    protected boolean lockable() { return true; }

    /** Hides the page and its open sheets while the app is locked, so nothing shows before the lock screen does. */
    private boolean cover() {
        boolean locked = lockable() && AppLock.locked(this);
        if (locked != covered) {
            covered = locked;
            findViewById(android.R.id.content).setVisibility(locked ? View.INVISIBLE : View.VISIBLE);
            sheets.forEach(this::cover);
        }
        return locked;
    }

    private void cover(java.lang.ref.WeakReference<android.app.Dialog> sheet) {
        android.app.Dialog dialog = sheet.get();
        if (dialog != null && dialog.isShowing() && dialog.getWindow() != null)
            dialog.getWindow().getDecorView().setVisibility(covered ? View.INVISIBLE : View.VISIBLE);
    }

    /** Every sheet is reported here as it opens, since sheets are windows of their own above the page. */
    void sheetShown(android.app.Dialog dialog) {
        sheets.removeIf(sheet -> sheet.get() == null || !sheet.get().isShowing());
        java.lang.ref.WeakReference<android.app.Dialog> sheet = new java.lang.ref.WeakReference<>(dialog);
        sheets.add(sheet);
        if (covered) cover(sheet);
    }

    @Override protected void onUserLeaveHint() {
        super.onUserLeaveHint();
        AppLock.pageLeaving(this);
    }

    @Override protected void onResume() {
        super.onResume();
        AppLock.pageResumed(this);
        ScreenshotSettings.apply(this);
        if (cover()) {
            startActivity(new Intent(this, LockActivity.class).addFlags(Intent.FLAG_ACTIVITY_NO_ANIMATION));
            overridePendingTransition(0, 0);
            return;
        }
        // Finishes a Support development contribution left pending or unconsumed; nothing happens otherwise.
        ContributionBilling.resumed(this);
        String current = AppState.localized(this).getResources().getConfiguration().getLocales().toLanguageTags();
        if (!current.equals(appliedLocales) || ThemeSettings.nightMode(this) != appliedNight
                || ThemePreset.current(this) != appliedPreset || !ColorSettings.value(this).equals(appliedColor)) restart();
    }
    @Override protected void onStart() {
        super.onStart();
        AppLock.pageStarted(this);
        cover();
        // The lock screen shows no previews, and the hint leads to settings behind the lock.
        if (lockable()) screenCaptureCallback = ScreenshotSettings.startDetection(this, this instanceof StorageActivity);
    }
    @Override protected void onStop() {
        ScreenshotSettings.stopDetection(this, screenCaptureCallback); screenCaptureCallback = null;
        AppLock.pageStopped(isChangingConfigurations());
        super.onStop();
    }
    protected int color(int resource) { return ColorSettings.color(this, resource); }
    protected int dp(float value) { return Ui.dp(this, value); }

    /** Returns to Conversations, closing any pages opened on top of it. */
    protected void openConversations() {
        startActivity(new Intent(this, MainActivity.class)
            .addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_SINGLE_TOP));
    }
}

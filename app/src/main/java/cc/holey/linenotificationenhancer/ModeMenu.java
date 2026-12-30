package cc.holey.linenotificationenhancer;

import android.app.Activity;
import android.graphics.drawable.GradientDrawable;
import android.os.Build;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.view.WindowInsets;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

/**
 * The quick notification mode menu: a sheet from the bottom of the screen with Pop-up, No pop-up, and Mute,
 * while the tapped conversation card lifts and, by Conversation list → Card while changing mode, floats
 * above the menu, has the list scroll it into view, or stays in place with the menu naming the conversation.
 * Conversations uses it for real changes; the Try it page uses it with fictional conversations.
 */
final class ModeMenu {
    private final View overlay;
    private final Runnable remove;
    private final java.util.function.IntConsumer close;
    private boolean open = true;

    private ModeMenu(View overlay, Runnable remove, java.util.function.IntConsumer close) {
        this.overlay = overlay; this.remove = remove; this.close = close;
    }

    boolean isOpen() { return open; }
    /** The full-screen layer holding the scrim, the lifted card, and the sheet. */
    View view() { return overlay; }
    /** Closes with an animation; {@code choice} is a mode, or -1 to change nothing. */
    void close(int choice) { if (open) close.accept(choice); }
    /** Removes the menu at once, for when the page is rebuilt underneath it. */
    void remove() { if (open) remove.run(); }

    /**
     * Opens the menu for {@code card}, a row in a list that {@code list} scrolls. {@code page} is hidden from
     * accessibility services while the menu is open. {@code chosen} runs after the menu has closed, only
     * when a different mode was chosen. {@code closed} runs whenever the menu goes away. Returns null when
     * the card is not laid out.
     */
    static ModeMenu show(Activity activity, View page, ScrollView list, View card, CharSequence title, int current, String motion,
            java.util.function.IntConsumer chosen, Runnable closed) {
        ViewGroup host = activity.findViewById(android.R.id.content);
        if (host == null || card.getWidth() == 0) return null;
        int ink = Ui.color(activity, R.color.ink), muted = Ui.color(activity, R.color.muted);
        FrameLayout overlay = new FrameLayout(activity);
        View scrim = new View(activity);
        scrim.setBackgroundColor(Ui.color(activity, R.color.scrim)); scrim.setAlpha(0f);
        scrim.setContentDescription(activity.getString(R.string.close_notification_mode_menu));
        overlay.addView(scrim, new FrameLayout.LayoutParams(-1, -1));
        // A picture of the row stands in for it while it floats, so the list underneath never reflows.
        android.graphics.Bitmap picture = android.graphics.Bitmap.createBitmap(card.getWidth(), card.getHeight(),
            android.graphics.Bitmap.Config.ARGB_8888);
        card.draw(new android.graphics.Canvas(picture));
        ImageView lifted = new ImageView(activity);
        lifted.setId(R.id.mode_menu_card); lifted.setImageBitmap(picture);
        lifted.setBackground(Ui.rounded(activity, Ui.color(activity, R.color.surface), 20));
        lifted.setClipToOutline(true);
        lifted.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
        int[] cardAt = new int[2], hostAt = new int[2];
        card.getLocationInWindow(cardAt); host.getLocationInWindow(hostAt);
        int cardTop = cardAt[1] - hostAt[1];
        FrameLayout.LayoutParams liftedLayout = new FrameLayout.LayoutParams(card.getWidth(), card.getHeight());
        liftedLayout.leftMargin = cardAt[0] - hostAt[0]; liftedLayout.topMargin = cardTop;
        overlay.addView(lifted, liftedLayout);

        LinearLayout sheet = Ui.vertical(activity);
        sheet.setId(R.id.mode_menu_sheet); sheet.setClickable(true);
        // Let the screen reader choose focus, with the dismissal action after the menu.
        scrim.setAccessibilityTraversalAfter(sheet.getId());
        GradientDrawable sheetShape = new GradientDrawable(); sheetShape.setColor(Ui.color(activity, R.color.surface));
        float corner = Ui.dp(activity, 28);
        sheetShape.setCornerRadii(new float[] {corner, corner, corner, corner, 0, 0, 0, 0});
        sheet.setBackground(sheetShape); sheet.setElevation(Ui.dp(activity, 16));
        WindowInsets windowInsets = host.getRootWindowInsets();
        @SuppressWarnings("deprecation") int topInset = windowInsets == null ? 0 : windowInsets.getSystemWindowInsetTop();
        @SuppressWarnings("deprecation") int bottomInset = windowInsets == null ? 0 : windowInsets.getSystemWindowInsetBottom();
        // The same insets as the other sheets: rows 16dp from the edge, the heading's text at 24dp.
        sheet.setPadding(Ui.dp(activity, 16), Ui.dp(activity, 10), Ui.dp(activity, 16), Ui.dp(activity, 14) + bottomInset);
        View handle = new View(activity); handle.setBackground(Ui.rounded(activity, Ui.alpha(muted, .4f), 2));
        handle.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
        LinearLayout.LayoutParams handleLayout = Ui.size(activity, 36, 4);
        handleLayout.gravity = Gravity.CENTER_HORIZONTAL; handleLayout.bottomMargin = Ui.dp(activity, 14);
        sheet.addView(handle, handleLayout);
        boolean stay = ModeMenuMotions.STAY.equals(motion);
        TextView heading = Ui.heading(activity, activity.getText(R.string.notification_mode), Ui.Type.HEADLINE, ink);
        heading.setPadding(Ui.dp(activity, 8), 0, Ui.dp(activity, 8), stay ? Ui.dp(activity, 2) : Ui.dp(activity, 10));
        sheet.addView(heading);
        if (stay) {
            // The menu may cover the row, so it names the conversation instead.
            TextView name = Ui.text(activity, title, Ui.Type.BODY_SMALL, muted);
            Ui.ellipsize(name, 2);
            name.setPadding(Ui.dp(activity, 8), 0, Ui.dp(activity, 8), Ui.dp(activity, 10));
            sheet.addView(name);
        }
        if (Build.VERSION.SDK_INT >= 28) sheet.setAccessibilityPaneTitle(activity.getString(R.string.notification_mode) + ", " + title);

        int[] labels = {R.string.mode_popup, R.string.mode_no_popup, R.string.mode_mute};
        java.util.function.IntConsumer[] close = new java.util.function.IntConsumer[1];
        for (int mode = 0; mode < labels.length; mode++) {
            int choice = mode;
            Ui.ChoiceRow row = new Ui.ChoiceRow(activity, activity.getText(labels[mode]), null, ModeIcons.icon(activity, mode));
            row.setChecked(mode == current);
            row.setOnClickListener(view -> close[0].accept(choice));
            LinearLayout.LayoutParams rowLayout = Ui.fill(); rowLayout.bottomMargin = Ui.dp(activity, 2);
            sheet.addView(row, rowLayout);
        }
        int sheetWidth = Math.min(host.getWidth(), Ui.dp(activity, 560));
        View menuSurface = LovebirdsMenu.decorate(sheet);
        overlay.addView(menuSurface, new FrameLayout.LayoutParams(sheetWidth, -2, Gravity.BOTTOM | Gravity.CENTER_HORIZONTAL));
        host.addView(overlay, new ViewGroup.LayoutParams(-1, -1));

        menuSurface.measure(View.MeasureSpec.makeMeasureSpec(sheetWidth, View.MeasureSpec.EXACTLY),
            View.MeasureSpec.makeMeasureSpec(0, View.MeasureSpec.UNSPECIFIED));
        int sheetHeight = sheet.getMeasuredHeight(), sheetTop = host.getHeight() - sheetHeight;
        int slide = menuSurface.getMeasuredHeight();
        int shelf = slide - sheetHeight;
        int gap = Math.max(Ui.dp(activity, 16), shelf + Ui.dp(activity, 4));
        int minTop = topInset + Ui.dp(activity, 8), scrollFrom = list.getScrollY(), scrollDistance = 0;
        int targetTop = cardTop;
        if (ModeMenuMotions.SCROLL.equals(motion)) {
            View pageContent = list.getChildAt(0);
            int remaining = pageContent == null ? 0 : Math.max(0, pageContent.getHeight() + list.getPaddingBottom() - list.getHeight() - scrollFrom);
            scrollDistance = ModeMenuMotions.scrollBy(cardTop, card.getHeight(), sheetTop, gap, remaining);
            // Near the end of the list it may not scroll far enough; the row floats the rest of the way.
            targetTop = ModeMenuMotions.floatTop(cardTop - scrollDistance, card.getHeight(), sheetTop, gap, minTop);
        } else if (ModeMenuMotions.FLOAT.equals(motion)) {
            targetTop = ModeMenuMotions.floatTop(cardTop, card.getHeight(), sheetTop, gap, minTop);
        }
        View bird = menuSurface.findViewById(R.id.theme_menu_bird);
        if (bird != null && targetTop < sheetTop && targetTop + card.getHeight() * 1.03f > sheetTop - shelf)
            bird.setVisibility(View.INVISIBLE);
        int scrolled = scrollDistance;

        card.setAlpha(0f);
        int previousImportance = page.getImportantForAccessibility();
        page.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO_HIDE_DESCENDANTS);
        android.view.animation.Interpolator ease = new android.view.animation.PathInterpolator(.2f, .8f, .2f, 1f);
        scrim.animate().alpha(1f).setDuration(220).start();
        lifted.animate().translationY(targetTop - cardTop).scaleX(1.03f).scaleY(1.03f).translationZ(Ui.dp(activity, 12))
            .setDuration(320).setInterpolator(ease).start();
        if (scrolled > 0) {
            android.animation.ObjectAnimator move = android.animation.ObjectAnimator.ofInt(list, "scrollY", scrollFrom, scrollFrom + scrolled);
            move.setDuration(320); move.setInterpolator(ease); move.start();
        }
        menuSurface.setTranslationY(slide);
        menuSurface.animate().translationY(0f).setStartDelay(60).setDuration(320).setInterpolator(ease).start();

        ModeMenu[] menu = new ModeMenu[1];
        Runnable remove = () -> {
            overlay.animate().cancel();
            if (overlay.getParent() == host) host.removeView(overlay);
            card.setAlpha(1f);
            page.setImportantForAccessibility(previousImportance);
            if (menu[0].open) { menu[0].open = false; if (closed != null) closed.run(); }
        };
        close[0] = choice -> {
            if (!menu[0].open) return;
            menu[0].open = false;
            if (closed != null) closed.run();
            scrim.animate().alpha(0f).setDuration(220).start();
            menuSurface.animate().translationY(slide).setStartDelay(0).setDuration(240).setInterpolator(ease).start();
            if (scrolled > 0) {
                // Put the list back where it was while the row settles into it.
                android.animation.ObjectAnimator back = android.animation.ObjectAnimator.ofInt(list, "scrollY", list.getScrollY(), scrollFrom);
                back.setDuration(280); back.setInterpolator(ease); back.start();
            }
            lifted.animate().translationY(0f).scaleX(1f).scaleY(1f).translationZ(0f).setDuration(280).setInterpolator(ease)
                .withEndAction(() -> {
                    remove.run();
                    if (choice >= 0 && choice != current) chosen.accept(choice);
                }).start();
        };
        scrim.setOnClickListener(view -> close[0].accept(-1));
        menu[0] = new ModeMenu(overlay, remove, close[0]);
        return menu[0];
    }
}

package cc.holey.linenotificationenhancer;

import android.annotation.SuppressLint;
import android.content.Context;
import android.view.Gravity;
import android.view.View;
import android.widget.FrameLayout;
import android.widget.ImageView;
import java.util.concurrent.ThreadLocalRandom;

/** An occasional perch or peek on a sheet, outside its interactive content. */
final class LovebirdsMenu {
    private LovebirdsMenu() { }

    // The bird's side is a screen edge, shared by its margin, motion and mirroring, not a reading direction.
    @SuppressLint("RtlHardcoded")
    static View decorate(View sheet) {
        Context context = sheet.getContext();
        if (ThemePreset.current(context) != ThemePreset.LOVEBIRDS) return sheet;
        ThreadLocalRandom random = ThreadLocalRandom.current();
        String preview = ScreenshotDemo.active() ? ScreenshotDemo.menuBird() : null;
        int choice = preview == null ? random.nextInt(4)
            : "perch".equals(preview) ? 2 : "peek".equals(preview) ? 3 : 0;
        if (choice < 2) return sheet;
        boolean peek = choice == 3;
        boolean left = preview == null ? random.nextBoolean() : peek;
        boolean caibi = preview == null ? random.nextBoolean() : !peek;
        int size = Ui.dp(context, peek ? 48 : 38);
        int shelf = Ui.dp(context, peek ? 28 : 38);
        FrameLayout wrapper = new FrameLayout(context);
        wrapper.setElevation(sheet.getElevation());
        sheet.setElevation(0);

        ImageView bird = new ImageView(context);
        bird.setId(R.id.theme_menu_bird);
        bird.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
        bird.setScaleType(ImageView.ScaleType.FIT_CENTER);
        bird.setImageResource(peek ? (caibi ? R.drawable.theme_caibi : R.drawable.theme_doubi)
            : (caibi ? R.drawable.theme_caibi_front : R.drawable.theme_doubi_front));
        if (peek && caibi != left) bird.setScaleX(-1);

        // The sheet draws over the bird's body for a peek. A perch rests just above its top edge.
        int edge = Gravity.TOP | (left ? Gravity.LEFT : Gravity.RIGHT);
        FrameLayout.LayoutParams birdLayout = new FrameLayout.LayoutParams(size, size, edge);
        int horizontal = Ui.dp(context, peek ? -9 : 32);
        if (left) birdLayout.leftMargin = horizontal; else birdLayout.rightMargin = horizontal;
        birdLayout.topMargin = peek ? Ui.dp(context, 3) : shelf - size;
        wrapper.addView(bird, birdLayout);
        FrameLayout.LayoutParams content = new FrameLayout.LayoutParams(-1, -2);
        content.topMargin = shelf;
        wrapper.addView(sheet, content);

        if (Ui.motion()) {
            if (peek) bird.setTranslationX(Ui.dp(context, left ? -20 : 20));
            else bird.setTranslationY(-Ui.dp(context, 8));
            bird.setAlpha(0f);
            bird.animate().alpha(1f).translationX(0).translationY(0).setStartDelay(200).setDuration(280).start();
        }
        return wrapper;
    }
}

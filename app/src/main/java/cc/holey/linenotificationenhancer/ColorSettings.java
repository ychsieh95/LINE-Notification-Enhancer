package cc.holey.linenotificationenhancer;

import android.content.Context;
import android.content.res.Configuration;

/**
 * Accent colors are independent of White/Dark/System appearance. Each accent tints the whole palette:
 * the page, surfaces, text, dividers, and the accent containers, so every color choice reads as one theme.
 */
final class ColorSettings {
    private ColorSettings() { }

    static String value(Context context) {
        return ScreenshotDemo.active() ? ScreenshotDemo.color() : AppState.prefs(context).getString("color", "green");
    }
    /** 0 blue, 1 green, 2 yellow, 3 gray. */
    static int index(Context context) {
        String value = value(context);
        return "blue".equals(value) ? 0 : "yellow".equals(value) ? 2 : "gray".equals(value) ? 3 : 1;
    }
    static int style(Context context) {
        ThemePreset preset = ThemePreset.current(context);
        if (preset != ThemePreset.CLASSIC) return preset.style;
        return new int[] {R.style.AccentBlue, R.style.AccentGreen, R.style.AccentYellow, R.style.AccentGray}[index(context)];
    }
    static String name(Context context) {
        return context.getString(new int[] {R.string.color_blue, R.string.color_green, R.string.color_yellow, R.string.color_gray}[index(context)]);
    }

    // Light and dark palettes, indexed blue, green, yellow, gray.
    private static final int[] LIGHT_PAGE = {0xfff4f6fb, 0xfff3f6f3, 0xfff8f6ef, 0xfff4f5f6};
    private static final int[] LIGHT_INK = {0xff141a26, 0xff12211b, 0xff211d12, 0xff191b1d};
    private static final int[] LIGHT_MUTED = {0xff5b6374, 0xff5a6a62, 0xff6b6453, 0xff62666b};
    private static final int[] LIGHT_DIVIDER = {0xffe1e5ee, 0xffdfe7e2, 0xffece6d6, 0xffe2e4e7};
    private static final int[] LIGHT_NEUTRAL = {0xffeceff6, 0xffebf0ec, 0xfff1ede2, 0xffeceef0};
    private static final int[] LIGHT_CONTAINER = {0xffe3eafd, 0xffdbf1e5, 0xfffbedc4, 0xffe6e8ea};
    private static final int[] LIGHT_SELECTED = {0xffd2defc, 0xffc8ead7, 0xfff7e3a6, 0xffd9dcdf};

    private static final int[] DARK_PAGE = {0xff0b0d12, 0xff0a0e0c, 0xff0f0e0a, 0xff0d0d0e};
    private static final int[] DARK_SURFACE = {0xff161a22, 0xff141a17, 0xff1b1912, 0xff18191b};
    private static final int[] DARK_NEUTRAL = {0xff1f2430, 0xff1d2420, 0xff25221a, 0xff222326};
    private static final int[] DARK_INK = {0xffe7eaf2, 0xffe5ece8, 0xffeeebe2, 0xffebeced};
    private static final int[] DARK_MUTED = {0xffa3aab8, 0xffa2b0a9, 0xffb4ad9c, 0xffa9adb2};
    private static final int[] DARK_DIVIDER = {0xff262c38, 0xff24302a, 0xff2f2b21, 0xff2b2d30};
    private static final int[] DARK_ON_ACCENT = {0xff0e2a66, 0xff00382a, 0xff3a2d00, 0xff1f2124};
    private static final int[] DARK_CONTAINER = {0xff1e2d4d, 0xff153a2b, 0xff3a3115, 0xff2d3034};
    private static final int[] DARK_SELECTED = {0xff263a63, 0xff1b4a37, 0xff4a3f1a, 0xff383b40};

    static boolean dark(Context context) {
        return (context.getResources().getConfiguration().uiMode & Configuration.UI_MODE_NIGHT_MASK) == Configuration.UI_MODE_NIGHT_YES;
    }

    static int color(Context context, int resource) {
        return ThemePreset.current(context).color(context, resource, dark(context));
    }

    static int classicColor(Context context, int resource, boolean dark) {
        int index = index(context);
        if (resource == R.color.accent)
            return context.getColor(new int[] {R.color.accent_blue, R.color.accent, R.color.accent_yellow, R.color.accent_gray}[index]);
        if (dark) {
            if (resource == R.color.page_background) return DARK_PAGE[index];
            if (resource == R.color.surface) return DARK_SURFACE[index];
            if (resource == R.color.neutral_surface) return DARK_NEUTRAL[index];
            if (resource == R.color.ink) return DARK_INK[index];
            if (resource == R.color.muted) return DARK_MUTED[index];
            if (resource == R.color.divider) return DARK_DIVIDER[index];
            if (resource == R.color.on_accent) return DARK_ON_ACCENT[index];
            if (resource == R.color.accent_surface) return DARK_CONTAINER[index];
            if (resource == R.color.selected_surface) return DARK_SELECTED[index];
        } else {
            if (resource == R.color.page_background) return LIGHT_PAGE[index];
            if (resource == R.color.ink) return LIGHT_INK[index];
            if (resource == R.color.muted) return LIGHT_MUTED[index];
            if (resource == R.color.divider) return LIGHT_DIVIDER[index];
            if (resource == R.color.neutral_surface) return LIGHT_NEUTRAL[index];
            if (resource == R.color.accent_surface) return LIGHT_CONTAINER[index];
            if (resource == R.color.selected_surface) return LIGHT_SELECTED[index];
            if (resource == R.color.on_accent) return 0xffffffff;
        }
        return context.getColor(resource);
    }
}

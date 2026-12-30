package cc.holey.linenotificationenhancer;

import android.content.Context;
import android.widget.ImageView;

/** A visual preset independent of the saved light/dark mode and Classic accent. */
enum ThemePreset {
    CLASSIC("classic", R.string.theme_classic, R.id.theme_preset_classic, 0),
    TECHNOLOGY("technology", R.string.theme_technology, R.id.theme_preset_technology, R.style.AccentTechnology),
    LOVEBIRDS("lovebirds", R.string.theme_lovebirds, R.id.theme_preset_lovebirds, R.style.AccentLovebirds);

    static final String KEY = "theme_preset";

    final String value;
    final int label;
    final int id;
    final int style;

    ThemePreset(String value, int label, int id, int style) {
        this.value = value;
        this.label = label;
        this.id = id;
        this.style = style;
    }

    static ThemePreset current(Context context) {
        return ScreenshotDemo.active() ? ScreenshotDemo.preset() : fromValue(AppState.prefs(context).getString(KEY, CLASSIC.value));
    }

    static ThemePreset fromValue(String value) {
        if (TECHNOLOGY.value.equals(value)) return TECHNOLOGY;
        if (LOVEBIRDS.value.equals(value)) return LOVEBIRDS;
        return CLASSIC;
    }

    int color(Context context, int resource, boolean dark) {
        if (this == CLASSIC) return ColorSettings.classicColor(context, resource, dark);
        return this == TECHNOLOGY ? technologyColor(context, resource, dark) : lovebirdsColor(context, resource, dark);
    }

    private static int technologyColor(Context context, int resource, boolean dark) {
        if (resource == R.color.accent) return context.getColor(R.color.accent_technology);
        if (resource == R.color.on_accent) return dark ? 0xff062e36 : 0xffffffff;
        if (resource == R.color.page_background) return dark ? 0xff10161e : 0xffedf4f7;
        if (resource == R.color.surface) return dark ? 0xff19232e : 0xfffafdff;
        if (resource == R.color.neutral_surface) return dark ? 0xff22303e : 0xffe3edf3;
        if (resource == R.color.ink) return dark ? 0xffedf6fc : 0xff132431;
        if (resource == R.color.muted) return dark ? 0xffaabdc9 : 0xff455e6e;
        if (resource == R.color.divider) return dark ? 0xff35495a : 0xffcee0e9;
        if (resource == R.color.accent_surface) return dark ? 0xff15343f : 0xffd4eef4;
        if (resource == R.color.selected_surface) return dark ? 0xff1e4552 : 0xffc0e6ee;
        return context.getColor(resource);
    }

    private static int lovebirdsColor(Context context, int resource, boolean dark) {
        if (resource == R.color.accent) return context.getColor(R.color.accent_lovebirds);
        if (resource == R.color.on_accent) return dark ? 0xff213516 : 0xffffffff;
        if (resource == R.color.page_background) return dark ? 0xff1d1e17 : 0xfffff7e6;
        if (resource == R.color.surface) return dark ? 0xff282a20 : 0xfffffcf5;
        if (resource == R.color.neutral_surface) return dark ? 0xff373225 : 0xfff5ecd6;
        if (resource == R.color.ink) return dark ? 0xfff6efdf : 0xff2e2c21;
        if (resource == R.color.muted) return dark ? 0xffc2baa7 : 0xff645c4d;
        if (resource == R.color.divider) return dark ? 0xff444334 : 0xffe9dec6;
        if (resource == R.color.accent_surface) return dark ? 0xff343e29 : 0xffebf0d9;
        if (resource == R.color.selected_surface) return dark ? 0xff493629 : 0xfff9e1cb;
        return context.getColor(resource);
    }

    static ImageView birds(Context context) {
        ImageView image = new ImageView(context);
        image.setId(R.id.theme_lovebirds_artwork);
        image.setImageResource(R.drawable.theme_lovebirds);
        image.setScaleType(ImageView.ScaleType.FIT_CENTER);
        image.setImportantForAccessibility(ImageView.IMPORTANT_FOR_ACCESSIBILITY_NO);
        return image;
    }

}

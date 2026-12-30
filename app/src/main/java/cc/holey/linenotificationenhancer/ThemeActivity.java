package cc.holey.linenotificationenhancer;

import android.content.Context;
import android.content.res.Configuration;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;
import android.view.Gravity;
import android.view.View;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

/** Appearance: visual preset, light/dark mode, Classic accent, app icon, and language. */
public final class ThemeActivity extends InformationActivity {
    private boolean shown;

    @Override protected int titleResource() { return R.string.appearance; }
    @Override protected int introductionResource() { return R.string.theme_intro; }

    @Override protected void onResume() {
        super.onResume();
        // The app icon is chosen on its own page; show it on return.
        if (shown) rebuild();
        shown = true;
    }

    @Override protected void addSections(LinearLayout parent) {
        ThemePreset current = ThemePreset.current(this);
        addPresets(parent, current);
        LinearLayout mode = group(parent, R.string.theme_mode);
        mode.setPadding(dp(12), dp(12), dp(12), dp(12));
        LinearLayout modes = Ui.horizontal(this);
        modes.setGravity(Gravity.TOP);
        String theme = ScreenshotDemo.active() ? ScreenshotDemo.theme() : AppState.prefs(this).getString("theme", "system");
        // The default comes first and says so, as on the app's other pages.
        int[] ids = {R.id.theme_system, R.id.theme_white, R.id.theme_dark};
        int[] labels = {R.string.theme_system_default, R.string.theme_white, R.string.theme_dark};
        String[] values = {"system", "white", "dark"};
        for (int i = 0; i < ids.length; i++) {
            String value = values[i];
            LinearLayout content = Ui.vertical(this);
            content.setGravity(Gravity.CENTER_HORIZONTAL);
            content.setPadding(dp(10), dp(12), dp(10), dp(12));
            content.addView(new Sketch(this, i, current), new LinearLayout.LayoutParams(dp(64), dp(104)));
            TextView name = Ui.text(this, getText(labels[i]), Ui.Type.LABEL, INK);
            name.setGravity(Gravity.CENTER); name.setPadding(0, dp(10), 0, 0);
            content.addView(name, Ui.fill());
            Ui.SelectableTile tile = new Ui.SelectableTile(this, content, 20);
            tile.setId(ids[i]);
            tile.setChecked(value.equals(theme));
            tile.setContentDescription(getText(labels[i]));
            tile.setOnClickListener(view -> choose("theme", value, theme));
            LinearLayout.LayoutParams layout = new LinearLayout.LayoutParams(0, -1, 1);
            if (i > 0) layout.setMarginStart(dp(10));
            modes.addView(tile, layout);
        }
        mode.addView(modes, Ui.fill());

        if (current == ThemePreset.CLASSIC) addAccents(parent);

        LinearLayout icon = group(parent, R.string.app_icon);
        LinearLayout row = Rows.link(icon, R.id.settings_app_icon, 0, getText(R.string.app_icon), getText(R.string.app_icon_intro),
            () -> open(AppIconActivity.class));
        ImageView appliedIcon = new ImageView(this);
        appliedIcon.setImageResource(AppIconSettings.resource(AppIconSettings.appliedIcon(this), AppIconSettings.appliedColor(this)));
        appliedIcon.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
        LinearLayout.LayoutParams iconLayout = Ui.size(this, 48, 48); iconLayout.setMarginEnd(dp(14));
        row.addView(appliedIcon, 0, iconLayout);

        LinearLayout language = group(parent, R.string.language);
        Rows.value(language, R.id.settings_language, R.drawable.ic_settings, getText(R.string.language),
            LanguageSettings.labels(this)[LanguageSettings.selectedIndex(this)], () ->
                choiceDialog(R.drawable.ic_settings, R.string.language, R.string.language_notice,
                    LanguageSettings.labels(this), LanguageSettings.selectedIndex(this),
                    index -> LanguageSettings.choose(this, index)));
    }

    private void addPresets(LinearLayout parent, ThemePreset current) {
        LinearLayout presets = group(parent, R.string.theme_preset);
        presets.setPadding(dp(12), dp(12), dp(12), dp(12));
        LinearLayout tiles = Ui.horizontal(this);
        tiles.setGravity(Gravity.TOP);
        for (ThemePreset preset : ThemePreset.values()) {
            LinearLayout content = Ui.vertical(this);
            content.setGravity(Gravity.CENTER_HORIZONTAL);
            content.setPadding(dp(5), dp(12), dp(5), dp(12));
            View preview = preset == ThemePreset.LOVEBIRDS ? ThemePreset.birds(this)
                : new Sketch(this, ColorSettings.dark(this) ? 2 : 1, preset);
            content.addView(preview, Ui.size(this, preset == ThemePreset.LOVEBIRDS ? 68 : 40, 64));
            TextView name = Ui.text(this, getText(preset.label), Ui.Type.CAPTION, INK);
            name.setGravity(Gravity.CENTER);
            name.setPadding(0, dp(8), 0, 0);
            content.addView(name, Ui.fill());
            Ui.SelectableTile tile = new Ui.SelectableTile(this, content, 18);
            tile.setId(preset.id);
            tile.setChecked(preset == current);
            tile.setContentDescription(getText(preset.label));
            tile.setOnClickListener(view -> {
                if (preset == current) return;
                if (ScreenshotDemo.active()) {
                    ScreenshotDemo.setPreset(preset);
                    restart();
                } else {
                    choose(ThemePreset.KEY, preset.value, current.value);
                }
            });
            LinearLayout.LayoutParams layout = new LinearLayout.LayoutParams(0, -1, 1);
            if (tiles.getChildCount() > 0) layout.setMarginStart(dp(8));
            tiles.addView(tile, layout);
        }
        presets.addView(tiles, Ui.fill());
    }

    private void addAccents(LinearLayout parent) {
        LinearLayout accent = group(parent, R.string.accent_color);
        accent.setPadding(dp(12), dp(12), dp(12), dp(12));
        LinearLayout swatches = Ui.horizontal(this);
        swatches.setGravity(Gravity.TOP);
        int[] colorIds = {R.id.color_green, R.id.color_blue, R.id.color_yellow, R.id.color_gray};
        int[] colorLabels = {R.string.color_green_default, R.string.color_blue, R.string.color_yellow, R.string.color_gray};
        int[] colorValues = {R.color.accent, R.color.accent_blue, R.color.accent_yellow, R.color.accent_gray};
        String[] names = {"green", "blue", "yellow", "gray"};
        String chosen = ColorSettings.value(this);
        for (int i = 0; i < colorIds.length; i++) {
            String value = names[i];
            LinearLayout content = Ui.vertical(this);
            content.setGravity(Gravity.CENTER_HORIZONTAL);
            content.setPadding(dp(6), dp(14), dp(6), dp(12));
            View dot = new View(this);
            dot.setBackground(Ui.oval(getColor(colorValues[i])));
            content.addView(dot, Ui.size(this, 40, 40));
            TextView name = Ui.text(this, getText(colorLabels[i]), Ui.Type.CAPTION, INK);
            name.setGravity(Gravity.CENTER); name.setPadding(0, dp(8), 0, 0); name.setMaxLines(2);
            content.addView(name, Ui.fill());
            Ui.SelectableTile tile = new Ui.SelectableTile(this, content, 18);
            tile.setId(colorIds[i]);
            tile.setChecked(value.equals(chosen));
            tile.setContentDescription(getText(colorLabels[i]));
            tile.setOnClickListener(view -> choose("color", value, chosen));
            LinearLayout.LayoutParams layout = new LinearLayout.LayoutParams(0, -1, 1);
            if (i > 0) layout.setMarginStart(dp(8));
            swatches.addView(tile, layout);
        }
        accent.addView(swatches, Ui.fill());
    }

    private void choose(String preference, String value, String current) {
        if (value.equals(current)) return;
        AppState.prefs(this).edit().putString(preference, value).apply();
        restart();
    }

    /** A tiny phone showing the theme: light, dark, or split for following the system. */
    @android.annotation.SuppressLint("ViewConstructor") // Created in code with the theme to preview.
    static final class Sketch extends View {
        private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final RectF frame = new RectF(), bar = new RectF();
        private final Path clip = new Path(), half = new Path();
        private final int kind;
        private final ThemePreset preset;
        private final PreviewColors light, dark;

        Sketch(Context c, int kind, ThemePreset preset) {
            super(c);
            this.kind = kind;
            this.preset = preset;
            light = new PreviewColors(c, preset, false);
            dark = new PreviewColors(c, preset, true);
            setImportantForAccessibility(IMPORTANT_FOR_ACCESSIBILITY_NO);
        }
        @Override protected void onDraw(Canvas canvas) {
            float w = getWidth(), h = getHeight(), r = w * 0.18f;
            frame.set(1, 1, w - 1, h - 1);
            clip.reset(); clip.addRoundRect(frame, r, r, Path.Direction.CW);
            canvas.save(); canvas.clipPath(clip);
            if (kind == 0) {
                phone(canvas, w, h, false);
                half.reset(); half.moveTo(w, 0); half.lineTo(w, h); half.lineTo(0, h); half.close();
                canvas.save(); canvas.clipPath(half); phone(canvas, w, h, true); canvas.restore();
            } else phone(canvas, w, h, kind == 2);
            canvas.restore();
            paint.setStyle(Paint.Style.STROKE); paint.setStrokeWidth(Ui.dp(getContext(), 1));
            paint.setColor(Ui.alpha(0xff808080, .35f));
            canvas.drawRoundRect(frame, r, r, paint);
            paint.setStyle(Paint.Style.FILL);
        }
        private void phone(Canvas canvas, float w, float h, boolean dark) {
            PreviewColors colors = dark ? this.dark : light;
            if (colors.circuits != null) {
                colors.circuits.setBounds(0, 0, (int) w, (int) h);
                colors.circuits.draw(canvas);
            } else {
                paint.setColor(colors.page);
                canvas.drawRect(0, 0, w, h, paint);
            }
            float pad = w * 0.12f, line = h * 0.07f;
            paint.setColor(colors.ink);
            bar.set(pad, h * 0.12f, w * 0.62f, h * 0.12f + line);
            canvas.drawRoundRect(bar, line / 2, line / 2, paint);
            float corner = w * (preset == ThemePreset.TECHNOLOGY ? 0.04f : 0.08f);
            for (int i = 0; i < 3; i++) {
                float top = h * 0.3f + i * h * 0.19f;
                paint.setColor(colors.surface);
                bar.set(pad, top, w - pad, top + h * 0.15f);
                canvas.drawRoundRect(bar, corner, corner, paint);
                paint.setColor(Ui.alpha(colors.accent, dark ? .75f : .55f));
                canvas.drawCircle(pad + h * 0.075f, top + h * 0.075f, h * 0.045f, paint);
            }
        }

        private static final class PreviewColors {
            final int page, surface, ink, accent;
            final CircuitBackground circuits;

            PreviewColors(Context base, ThemePreset preset, boolean dark) {
                Configuration config = new Configuration(base.getResources().getConfiguration());
                config.uiMode = (config.uiMode & ~Configuration.UI_MODE_NIGHT_MASK)
                    | (dark ? Configuration.UI_MODE_NIGHT_YES : Configuration.UI_MODE_NIGHT_NO);
                Context context = base.createConfigurationContext(config);
                page = preset.color(context, R.color.page_background, dark);
                surface = preset.color(context, R.color.surface, dark);
                ink = preset.color(context, R.color.ink, dark);
                accent = preset.color(context, R.color.accent, dark);
                circuits = preset == ThemePreset.TECHNOLOGY
                    ? new CircuitBackground(context.getResources().getDisplayMetrics().density * .24f, page, accent, dark)
                    : null;
            }
        }
    }
}

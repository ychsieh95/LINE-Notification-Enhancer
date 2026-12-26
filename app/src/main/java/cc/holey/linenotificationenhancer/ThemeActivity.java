package cc.holey.linenotificationenhancer;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;
import android.view.Gravity;
import android.view.View;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

/** Appearance: theme mode, accent color, app icon, and language. */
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
            content.addView(new Sketch(this, i), new LinearLayout.LayoutParams(dp(64), dp(104)));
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

        LinearLayout icon = group(parent, R.string.app_icon);
        LinearLayout row = Rows.link(icon, R.id.settings_app_icon, 0, getText(R.string.app_icon), getText(R.string.app_icon_intro),
            () -> open(AppIconActivity.class));
        ImageView current = new ImageView(this);
        current.setImageResource(AppIconSettings.resource(AppIconSettings.appliedIcon(this), AppIconSettings.appliedColor(this)));
        current.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
        LinearLayout.LayoutParams iconLayout = Ui.size(this, 48, 48); iconLayout.setMarginEnd(dp(14));
        row.addView(current, 0, iconLayout);

        LinearLayout language = group(parent, R.string.language);
        Rows.value(language, R.id.settings_language, R.drawable.ic_settings, getText(R.string.language),
            LanguageSettings.labels(this)[LanguageSettings.selectedIndex(this)], () ->
                choiceDialog(R.drawable.ic_settings, R.string.language, R.string.language_notice,
                    LanguageSettings.labels(this), LanguageSettings.selectedIndex(this),
                    index -> LanguageSettings.choose(this, index)));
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
        private final int kind, accent;
        Sketch(Context c, int kind) {
            super(c); this.kind = kind; this.accent = Ui.color(c, R.color.accent);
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
            paint.setColor(dark ? 0xff121514 : 0xfff3f6f3);
            canvas.drawRect(0, 0, w, h, paint);
            float pad = w * 0.12f, line = h * 0.07f;
            paint.setColor(dark ? 0xffe5ece8 : 0xff12211b);
            bar.set(pad, h * 0.12f, w * 0.62f, h * 0.12f + line);
            canvas.drawRoundRect(bar, line / 2, line / 2, paint);
            int surface = dark ? 0xff202723 : 0xffffffff;
            for (int i = 0; i < 3; i++) {
                float top = h * 0.3f + i * h * 0.19f;
                paint.setColor(surface);
                bar.set(pad, top, w - pad, top + h * 0.15f);
                canvas.drawRoundRect(bar, w * 0.08f, w * 0.08f, paint);
                paint.setColor(Ui.alpha(accent, dark ? .55f : .35f));
                canvas.drawCircle(pad + h * 0.075f, top + h * 0.075f, h * 0.045f, paint);
            }
        }
    }
}

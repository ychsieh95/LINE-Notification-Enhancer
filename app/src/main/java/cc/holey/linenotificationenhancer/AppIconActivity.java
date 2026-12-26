package cc.holey.linenotificationenhancer;

import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.widget.*;

/** The launcher icon: a layout grid, then every color of the chosen layout. Each tap applies right away. */
public final class AppIconActivity extends InformationActivity {
    // Keep saved identities stable; picker IDs and artwork are numbered 1 through 9.
    private static final int[] ICON_VALUES = {1, 2, 8, 6, 7, 3, 9, 10, 11};
    private static final String[] COLOR_VALUES = {"green", "blue", "yellow", "orange", "brown", "gray", "black", "white"};
    private final Ui.SelectableTile[] layoutTiles = new Ui.SelectableTile[ICON_VALUES.length];
    private final ImageView[] layoutImages = new ImageView[ICON_VALUES.length];
    private final Ui.SelectableTile[] colorTiles = new Ui.SelectableTile[COLOR_VALUES.length];
    private final ImageView[] colorImages = new ImageView[COLOR_VALUES.length];
    private int selectedIcon;
    private String selectedColor;

    @Override public void onCreate(Bundle state) {
        // The page always shows the icon currently on the launcher.
        selectedIcon = AppIconSettings.appliedIcon(this);
        selectedColor = AppIconSettings.appliedColor(this);
        super.onCreate(state);
    }

    private void select(int icon, String color) {
        if (icon == selectedIcon && color.equals(selectedColor)) return;
        selectedIcon = icon; selectedColor = color;
        AppIconSettings.set(this, icon, color);
        boolean changed = AppIconSettings.apply(this);
        refresh();
        if (changed) Toast.makeText(this, R.string.app_icon_applied, Toast.LENGTH_SHORT).show();
    }

    @Override protected int titleResource() { return R.string.app_icon; }
    @Override protected int introductionResource() { return R.string.app_icon_intro; }

    @Override protected void addSections(LinearLayout parent) {
        int[] ids = {R.id.app_icon_1, R.id.app_icon_2, R.id.app_icon_3, R.id.app_icon_4, R.id.app_icon_5, R.id.app_icon_6,
            R.id.app_icon_7, R.id.app_icon_8, R.id.app_icon_9};
        int[] labels = {R.string.app_icon_dots, R.string.app_icon_line, R.string.app_icon_message_plus,
            R.string.app_icon_dots_sparkle, R.string.app_icon_line_sparkle, R.string.app_icon_message,
            R.string.app_icon_stack, R.string.app_icon_bell_inbox, R.string.app_icon_organizer};
        LinearLayout layouts = group(parent, R.string.app_icon_layout);
        layouts.setPadding(dp(12), dp(12), dp(12), dp(12));
        int columns = getResources().getConfiguration().screenWidthDp >= 600 ? 5 : 3;
        grid(layouts, ids.length, columns, slot -> {
            int value = ICON_VALUES[slot];
            ImageView image = new ImageView(this);
            image.setAdjustViewBounds(true);
            layoutImages[slot] = image;
            Ui.SelectableTile tile = tile(image, getText(labels[slot]), 76);
            tile.setId(ids[slot]);
            tile.setOnClickListener(view -> select(value, selectedColor));
            layoutTiles[slot] = tile;
            return tile;
        });

        int[] colorIds = {R.id.app_icon_color_green, R.id.app_icon_color_blue, R.id.app_icon_color_yellow, R.id.app_icon_color_orange,
            R.id.app_icon_color_brown, R.id.app_icon_color_gray, R.id.app_icon_color_black, R.id.app_icon_color_white};
        int[] colorLabels = {R.string.color_green_default, R.string.color_blue, R.string.color_yellow, R.string.color_orange,
            R.string.color_brown, R.string.color_gray, R.string.color_black, R.string.color_white};
        LinearLayout colors = group(parent, R.string.app_icon_color_base);
        colors.setPadding(dp(12), dp(12), dp(12), dp(12));
        grid(colors, colorIds.length, columns == 5 ? 8 : 4, slot -> {
            String value = COLOR_VALUES[slot];
            ImageView image = new ImageView(this);
            colorImages[slot] = image;
            Ui.SelectableTile tile = tile(image, getText(colorLabels[slot]), 48);
            tile.setId(colorIds[slot]);
            tile.setOnClickListener(view -> select(selectedIcon, value));
            colorTiles[slot] = tile;
            return tile;
        });
        refresh();
    }

    private Ui.SelectableTile tile(ImageView image, CharSequence label, float size) {
        LinearLayout content = Ui.vertical(this);
        content.setGravity(Gravity.CENTER_HORIZONTAL);
        content.setPadding(dp(6), dp(12), dp(6), dp(10));
        image.setScaleType(ImageView.ScaleType.FIT_CENTER);
        image.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
        content.addView(image, Ui.size(this, size, size));
        TextView name = Ui.text(this, label, Ui.Type.CAPTION, INK);
        name.setGravity(Gravity.CENTER); name.setMaxLines(2); name.setPadding(0, dp(8), 0, 0);
        // The SDK requires LineBreaker's inlined int, identical to Layout's value since API 23.
        //noinspection InlinedApi
        name.setBreakStrategy(android.graphics.text.LineBreaker.BREAK_STRATEGY_SIMPLE);
        content.addView(name, Ui.fill());
        Ui.SelectableTile tile = new Ui.SelectableTile(this, content, 18);
        tile.setContentDescription(label);
        return tile;
    }

    private void grid(LinearLayout parent, int count, int columns, java.util.function.IntFunction<View> cell) {
        LinearLayout row = null;
        for (int i = 0; i < count; i++) {
            if (i % columns == 0) {
                row = Ui.horizontal(this);
                row.setGravity(Gravity.TOP);
                LinearLayout.LayoutParams rowLayout = Ui.fill();
                if (i > 0) rowLayout.topMargin = dp(10);
                parent.addView(row, rowLayout);
            }
            LinearLayout.LayoutParams layout = new LinearLayout.LayoutParams(0, -1, 1);
            if (i % columns > 0) layout.setMarginStart(dp(10));
            row.addView(cell.apply(i), layout);
        }
        // Keep the last row's cells the same width as the others.
        for (int i = count % columns == 0 ? columns : count % columns; i < columns; i++) {
            LinearLayout.LayoutParams layout = new LinearLayout.LayoutParams(0, 1, 1);
            layout.setMarginStart(dp(10));
            row.addView(new View(this), layout);
        }
    }

    private void refresh() {
        for (int i = 0; i < COLOR_VALUES.length; i++) {
            colorImages[i].setImageResource(AppIconSettings.resource(selectedIcon, COLOR_VALUES[i]));
            backing(colorImages[i], "white".equals(COLOR_VALUES[i]), 8);
            colorTiles[i].setChecked(COLOR_VALUES[i].equals(selectedColor));
        }
        for (int i = 0; i < ICON_VALUES.length; i++) {
            layoutImages[i].setImageResource(AppIconSettings.resource(ICON_VALUES[i], selectedColor));
            backing(layoutImages[i], "white".equals(selectedColor), 16);
            layoutTiles[i].setChecked(selectedIcon == ICON_VALUES[i]);
        }
    }

    /** White icons need a soft backing to stand out from the white surface. */
    private void backing(ImageView image, boolean white, float radius) {
        if (white) {
            image.setBackground(Ui.rounded(this, color(R.color.neutral_surface), radius));
            int pad = dp(4); image.setPadding(pad, pad, pad, pad);
        } else { image.setBackground(null); image.setPadding(0, 0, 0, 0); }
    }
}

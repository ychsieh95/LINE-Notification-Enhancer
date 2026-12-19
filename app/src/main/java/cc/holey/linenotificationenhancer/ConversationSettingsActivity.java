package cc.holey.linenotificationenhancer;

import android.content.Intent;
import android.view.Gravity;
import android.view.View;
import android.widget.HorizontalScrollView;
import android.widget.ImageButton;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

/**
 * How the conversation list looks: view type and order, the notification mode icons and where they sit,
 * how a row moves while its mode changes (with sketches and Try it), times, and the floating scroll buttons.
 * A live preview with fictional conversations shows every choice as it is made. Once the preview scrolls up to
 * the app bar, a copy stays pinned there, so changes below can be seen on screen. It shows as many rows as fit
 * in half the window's height, and always at least one, until its handle is dragged to choose how many rows it
 * shows (up to 70% of the window). It can collapse to a one-line strip, and the Card while changing mode
 * section pushes it away, since that section has its own sketches.
 */
public final class ConversationSettingsActivity extends InformationActivity {
    private static final String COLLAPSED_STATE = "pinned_preview_collapsed";
    /** How many rows the pinned preview shows, chosen with its handle; absent for the automatic size. */
    static final String PINNED_ROWS_KEY = "pinned_preview_rows";
    private LinearLayout preview, pinnedHeader, pinnedRows, pinnedIcons;
    private View pinnedHandle;
    private ImageButton pinnedToggle;
    private View previewCard, motionHeading;
    private TextView sortValue, positionValue, timeValue, swipeRightValue, swipeLeftValue, longPressValue;
    private GestureSketch swipeRightSketch, swipeLeftSketch;
    private boolean collapsed, previewFilled;
    /** The window size the pinned rows were last fitted to, or 0 when they must be fitted again. */
    private long fittedFor;

    @Override public void onCreate(android.os.Bundle state) {
        collapsed = state != null && state.getBoolean(COLLAPSED_STATE);
        super.onCreate(state);
    }

    @Override protected void onSaveInstanceState(android.os.Bundle state) {
        super.onSaveInstanceState(state);
        state.putBoolean(COLLAPSED_STATE, collapsed);
    }

    @Override protected int titleResource() { return R.string.category_conversation_list; }
    @Override protected int introductionResource() { return R.string.conversation_settings_intro; }

    @Override protected void addSections(LinearLayout parent) {
        LinearLayout sample = group(parent, R.string.mode_icon_live_preview);
        sample.setBackground(Ui.rounded(this, color(R.color.neutral_surface), 24));
        preview = Ui.group(this);
        preview.setId(R.id.mode_icon_preview);
        preview.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO_HIDE_DESCENDANTS);
        LinearLayout.LayoutParams previewLayout = Ui.fill();
        previewLayout.setMargins(dp(10), dp(10), dp(10), dp(10));
        sample.addView(preview, previewLayout);
        previewCard = sample;
        buildPinned();

        LinearLayout list = group(parent, R.string.view_type);
        boolean compact = AppState.prefs(this).getBoolean(MainActivity.VIEW_KEY, true);
        LinearLayout views = Ui.horizontal(this);
        views.setId(R.id.view_type_options);
        views.setGravity(Gravity.TOP);
        int[] viewIds = {R.id.view_type_compact, R.id.view_type_detailed};
        int[] viewLabels = {R.string.view_normal_default, R.string.view_detail};
        for (int i = 0; i < 2; i++) {
            boolean isCompact = i == 0;
            View tile = sketchTile(viewIds[i], new ListSketches.ViewType(this, !isCompact), getText(viewLabels[i]),
                getText(viewLabels[i]), compact == isCompact, views, () -> {
                    AppState.prefs(this).edit().putBoolean(MainActivity.VIEW_KEY, isCompact).apply();
                    changed();
                });
            LinearLayout.LayoutParams layout = new LinearLayout.LayoutParams(0, -1, 1);
            if (i > 0) layout.setMarginStart(dp(10));
            views.addView(tile, layout);
        }
        Rows.block(list, views, 14, 10);
        int[] sorts = {R.string.sort_latest_default, R.string.sort_oldest, R.string.sort_name_ascending, R.string.sort_name_descending};
        sortValue = Rows.value(list, R.id.conversation_sort_row, R.drawable.ic_sort_time_up, getText(R.string.sort_by), "", () -> {
            CharSequence[] labels = new CharSequence[sorts.length];
            for (int i = 0; i < labels.length; i++) labels[i] = getText(sorts[i]);
            choiceDialog(R.drawable.ic_sort_time_up, R.string.sort_by, 0, labels, sort(), which -> {
                AppState.prefs(this).edit().putInt(MainActivity.SORT_KEY, which).apply();
                changed();
            });
        });

        LinearLayout icons = group(parent, R.string.mode_icons);
        note(icons, R.string.mode_icons_notice);
        HorizontalScrollView strip = new HorizontalScrollView(this);
        strip.setHorizontalScrollBarEnabled(false);
        strip.setClipToPadding(false);
        LinearLayout styles = Ui.horizontal(this);
        styles.setId(R.id.mode_icon_section);
        styles.setPadding(dp(18), dp(10), dp(18), dp(14));
        strip.addView(styles);
        icons.addView(strip, Ui.fill());
        String selectedStyle = ModeIcons.style(this);
        for (String style : ModeIconStyles.ALL) {
            LinearLayout pair = Ui.vertical(this);
            pair.setGravity(Gravity.CENTER_HORIZONTAL);
            pair.setPadding(dp(10), dp(14), dp(10), dp(12));
            LinearLayout glyphs = Ui.horizontal(this);
            for (int mode : new int[] {AppState.MODE_POPUP, AppState.MODE_NO_POPUP}) {
                ImageView glyph = Ui.icon(this, ModeIcons.icon(style, mode), INK);
                LinearLayout.LayoutParams glyphLayout = Ui.size(this, 24, 24);
                if (mode == AppState.MODE_NO_POPUP) glyphLayout.setMarginStart(dp(10));
                glyphs.addView(glyph, glyphLayout);
            }
            pair.addView(glyphs);
            TextView name = Ui.text(this, getText(ModeIcons.label(style)), Ui.Type.CAPTION, MUTED);
            name.setGravity(Gravity.CENTER);
            name.setMaxLines(2);
            name.setPadding(0, dp(10), 0, 0);
            pair.addView(name, new LinearLayout.LayoutParams(dp(96), -2));
            Ui.SelectableTile tile = new Ui.SelectableTile(this, pair, 18);
            tile.setChecked(style.equals(selectedStyle));
            tile.setContentDescription(getText(ModeIcons.label(style)));
            tile.setOnClickListener(view -> {
                AppState.prefs(this).edit().putString(ModeIcons.KEY, style).apply();
                for (int i = 0; i < styles.getChildCount(); i++) ((Ui.SelectableTile) styles.getChildAt(i)).setChecked(styles.getChildAt(i) == view);
                changed();
            });
            LinearLayout.LayoutParams tileLayout = new LinearLayout.LayoutParams(-2, -1);
            if (styles.getChildCount() > 0) tileLayout.setMarginStart(dp(10));
            styles.addView(tile, tileLayout);
        }
        positionValue = Rows.value(icons, R.id.mode_icon_position_section, 0, getText(R.string.mode_icon_position), "", () -> {
            CharSequence[] labels = new CharSequence[ModeIconPositions.ALL.length];
            int current = 0;
            for (int i = 0; i < labels.length; i++) {
                labels[i] = getText(ModeIcons.positionLabel(ModeIconPositions.ALL[i]));
                if (ModeIconPositions.ALL[i].equals(ModeIcons.position(this))) current = i;
            }
            choiceDialog(R.drawable.ic_view_compact, R.string.mode_icon_position, R.string.mode_icon_position_notice, labels, current, which -> {
                AppState.prefs(this).edit().putString(ModeIcons.POSITION_KEY, ModeIconPositions.ALL[which]).apply();
                changed();
            });
        });

        // How the card moves while the quick mode menu is open: three looping sketches, and Try it for the real menu.
        LinearLayout motionGroup = group(parent, R.string.mode_menu_motion);
        motionHeading = parent.getChildAt(parent.getChildCount() - 2);
        note(motionGroup, R.string.mode_menu_motion_notice);
        LinearLayout motions = Ui.horizontal(this);
        motions.setId(R.id.mode_menu_motion_section);
        motions.setGravity(Gravity.TOP);
        int[] motionIds = {R.id.mode_menu_motion_float, R.id.mode_menu_motion_scroll, R.id.mode_menu_motion_stay};
        int[] motionShort = {R.string.mode_menu_motion_float_short, R.string.mode_menu_motion_scroll_short, R.string.mode_menu_motion_stay_short};
        String chosenMotion = ModeIcons.menuMotion(this);
        for (int i = 0; i < ModeMenuMotions.ALL.length; i++) {
            String value = ModeMenuMotions.ALL[i];
            View tile = sketchTile(motionIds[i], new ListSketches.Motion(this, value), getText(motionShort[i]),
                getText(ModeIcons.menuMotionLabel(value)), value.equals(chosenMotion), motions, () -> {
                    AppState.prefs(this).edit().putString(ModeMenuMotions.KEY, value).apply();
                    changed();
                });
            LinearLayout.LayoutParams layout = new LinearLayout.LayoutParams(0, -1, 1);
            if (i > 0) layout.setMarginStart(dp(8));
            motions.addView(tile, layout);
        }
        Rows.block(motionGroup, motions, 10, 6);
        Rows.link(motionGroup, R.id.mode_menu_try, R.drawable.ic_try, getText(R.string.try_it), getText(R.string.try_it_detail),
            () -> open(ModeMenuTryActivity.class));

        // What swiping a row sideways or holding it does in Conversations.
        LinearLayout gestures = group(parent, R.string.row_gestures);
        gestures.setId(R.id.row_gesture_section);
        note(gestures, R.string.row_gestures_notice);
        // Each swipe row leads with a small sketch of the row moved aside, in the chosen action's colour and icon.
        swipeRightValue = Rows.value(gestures, R.id.swipe_right_row, 0, getText(R.string.swipe_right), "",
            () -> chooseGesture(R.drawable.ic_arrow_forward, R.string.swipe_right, RowGestures.SWIPE_RIGHT_KEY,
                RowGestures.SWIPES, RowGestures.SWIPE_RIGHT_DEFAULT));
        swipeRightSketch = sketch(swipeRightValue, true);
        swipeLeftValue = Rows.value(gestures, R.id.swipe_left_row, 0, getText(R.string.swipe_left), "",
            () -> chooseGesture(R.drawable.ic_arrow_back, R.string.swipe_left, RowGestures.SWIPE_LEFT_KEY,
                RowGestures.SWIPES, RowGestures.SWIPE_LEFT_DEFAULT));
        swipeLeftSketch = sketch(swipeLeftValue, false);
        longPressValue = Rows.value(gestures, R.id.long_press_row, R.drawable.ic_touch_hold, getText(R.string.long_press), "",
            () -> chooseGesture(R.drawable.ic_touch_hold, R.string.long_press, RowGestures.LONG_PRESS_KEY,
                RowGestures.LONG_PRESSES, RowGestures.LONG_PRESS_DEFAULT));
        android.content.SharedPreferences gesturePrefs = AppState.prefs(this);
        Rows.toggle(gestures, R.id.swipe_short_buttons_switch, R.drawable.ic_view_compact, getText(R.string.swipe_short_buttons),
            getText(R.string.swipe_short_buttons_detail), gesturePrefs.getBoolean(RowGestures.SHORT_BUTTONS_KEY, false),
            on -> { gesturePrefs.edit().putBoolean(RowGestures.SHORT_BUTTONS_KEY, on).apply(); changed(); });
        Rows.toggle(gestures, R.id.swipe_delete_undo_switch, R.drawable.ic_reset, getText(R.string.swipe_delete_undo),
            getText(R.string.swipe_delete_undo_detail), gesturePrefs.getBoolean(RowGestures.DELETE_UNDO_KEY, RowGestures.DELETE_UNDO_DEFAULT),
            on -> { gesturePrefs.edit().putBoolean(RowGestures.DELETE_UNDO_KEY, on).apply(); changed(); });
        Rows.link(gestures, R.id.gesture_try, R.drawable.ic_try, getText(R.string.try_it), getText(R.string.gesture_try_detail),
            () -> open(GestureTryActivity.class));

        LinearLayout time = group(parent, R.string.date_time_format);
        String[] timeStyles = TimestampStyles.ALL;
        int[] timeLabels = {R.string.date_time_format_smart, R.string.date_time_format_time,
            R.string.date_time_format_date_time, R.string.date_time_format_iso};
        timeValue = Rows.value(time, R.id.date_time_format_row, R.drawable.ic_hourglass, getText(R.string.date_time_format), "", () -> {
            long now = System.currentTimeMillis();
            CharSequence[] labels = new CharSequence[timeStyles.length], examples = new CharSequence[timeStyles.length];
            int current = 0;
            for (int i = 0; i < timeStyles.length; i++) {
                labels[i] = getText(timeLabels[i]);
                examples[i] = TimestampStyles.SMART.equals(timeStyles[i]) ? null : TimestampFormatter.format(this, timeStyles[i], now, now);
                if (timeStyles[i].equals(TimestampFormatter.style(this))) current = i;
            }
            StyledDialogs.choice(this, R.drawable.ic_hourglass, R.string.date_time_format, getText(R.string.date_time_format_notice),
                labels, examples, null, current, which -> {
                    AppState.prefs(this).edit().putString(TimestampFormatter.KEY, timeStyles[which]).apply();
                    changed();
                });
        });

        LinearLayout scrolling = group(parent, R.string.scroll_buttons);
        Rows.toggle(scrolling, R.id.scroll_buttons_switch, R.drawable.ic_arrow_down, getText(R.string.show_scroll_buttons),
            getText(R.string.show_scroll_buttons_notice), AppState.prefs(this).getBoolean(MainActivity.SCROLL_BUTTONS_KEY, true),
            checked -> AppState.prefs(this).edit().putBoolean(MainActivity.SCROLL_BUTTONS_KEY, checked).apply());
        changed();
    }

    /**
     * A selectable tile with a sketch above a short label; {@code description} is what accessibility services
     * read. Selecting it checks it alone among {@code siblings} and runs {@code chosen}.
     */
    private View sketchTile(int id, View sketch, CharSequence label, CharSequence description, boolean checked,
            LinearLayout siblings, Runnable chosen) {
        LinearLayout content = Ui.vertical(this);
        content.setGravity(Gravity.CENTER_HORIZONTAL);
        content.setPadding(dp(8), dp(12), dp(8), dp(10));
        content.addView(sketch, new LinearLayout.LayoutParams(dp(68), dp(112)));
        TextView name = Ui.text(this, label, Ui.Type.CAPTION, INK);
        name.setGravity(Gravity.CENTER); name.setMaxLines(2); name.setPadding(0, dp(8), 0, 0);
        content.addView(name, Ui.fill());
        Ui.SelectableTile tile = new Ui.SelectableTile(this, content, 18);
        tile.setId(id);
        tile.setChecked(checked);
        tile.setContentDescription(description);
        tile.setOnClickListener(view -> {
            if (((Ui.SelectableTile) view).isChecked()) return;
            for (int i = 0; i < siblings.getChildCount(); i++)
                if (siblings.getChildAt(i) instanceof Ui.SelectableTile)
                    ((Ui.SelectableTile) siblings.getChildAt(i)).setChecked(siblings.getChildAt(i) == view);
            chosen.run();
        });
        return tile;
    }

    /** The pinned copy of the preview: a heading with the collapse button, then the first rows. */
    private void buildPinned() {
        pinned.removeAllViews();
        LinearLayout card = Ui.vertical(this);
        card.setId(R.id.pinned_preview);
        card.setBackground(Ui.rounded(this, color(R.color.neutral_surface), 24));
        LinearLayout header = Ui.horizontal(this);
        pinnedHeader = header;
        header.setGravity(Gravity.CENTER_VERTICAL);
        header.setPadding(dp(16), 0, dp(4), 0);
        header.setMinimumHeight(dp(44));
        // The preview is read once where it sits in the page; while pinned only the button is offered.
        TextView label = Ui.heading(this, getText(R.string.mode_icon_live_preview), Ui.Type.OVERLINE, ACCENT);
        label.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
        Ui.ellipsize(label, 1);
        header.addView(label, Ui.weight(1));
        pinnedIcons = Ui.horizontal(this);
        pinnedIcons.setId(R.id.pinned_preview_icons);
        pinnedIcons.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO_HIDE_DESCENDANTS);
        header.addView(pinnedIcons);
        pinnedToggle = Ui.iconButton(this, R.drawable.ic_expand_more, getString(R.string.collapse_preview), MUTED, () -> {
            collapsed = !collapsed;
            applyCollapsed();
            refreshScrolled();
        });
        pinnedToggle.setId(R.id.pinned_preview_toggle);
        header.addView(pinnedToggle);
        card.addView(header, Ui.fill());
        pinnedRows = Ui.group(this);
        pinnedRows.setId(R.id.pinned_preview_rows);
        pinnedRows.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO_HIDE_DESCENDANTS);
        LinearLayout.LayoutParams rowsLayout = Ui.fill();
        rowsLayout.setMargins(dp(10), 0, dp(10), 0);
        card.addView(pinnedRows, rowsLayout);
        pinnedHandle = resizeHandle();
        card.addView(pinnedHandle, new LinearLayout.LayoutParams(-1, dp(24)));
        LinearLayout.LayoutParams cardLayout = Ui.fill();
        cardLayout.setMargins(0, dp(6), 0, dp(10));
        pinned.addView(card, cardLayout);
        applyCollapsed();
    }

    /** Collapsed, the pinned preview is a strip with the mode icons in the chosen style. */
    private void applyCollapsed() {
        boolean strip = collapsed;
        pinnedRows.setVisibility(strip ? View.GONE : View.VISIBLE);
        pinnedHandle.setVisibility(strip ? View.GONE : View.VISIBLE);
        pinnedIcons.setVisibility(strip ? View.VISIBLE : View.GONE);
        pinnedToggle.setRotation(strip ? 0 : 180);
        CharSequence action = getString(strip ? R.string.expand_preview : R.string.collapse_preview);
        pinnedToggle.setContentDescription(action);
        pinnedToggle.setTooltipText(action);
    }

    @Override protected void onPageScrolled(int y) {
        if (previewCard == null || motionHeading == null || pinnedRows == null) return;
        int top = barBottom(), available = scroll.getHeight() - scroll.getPaddingBottom() - top;
        if (available <= 0 || pinned.getWidth() == 0) return;
        long size = ((long) pinned.getWidth() << 32) | scroll.getHeight();
        if (fittedFor != size) {
            fittedFor = size;
            if (fitPinnedRows()) { refreshScrolled(); return; }
        }
        // Pinned once the preview reaches the app bar; pushed up and away by the Card while changing mode heading.
        int height = pinnedHeight();
        boolean reached = offsetInPage(previewCard) - y <= top + dp(6);
        boolean fits = height > 0;
        // The push starts when the heading meets the pinned preview, or early enough to finish before the
        // page can scroll no further, so the preview never stays half pushed at the end of the page.
        View content = scroll.getChildAt(0);
        int end = content == null ? Integer.MAX_VALUE : content.getHeight() + scroll.getPaddingBottom() - scroll.getHeight();
        int push = Math.min(offsetInPage(motionHeading) - top - height, end - height);
        float offset = Math.min(0, push - y);
        showPinned(reached && fits && offset > -height, offset);
    }

    /**
     * Shows the rows chosen with the handle, or by default as many as keep the whole pinned preview within half
     * the window's height; always at least one. Returns whether that changed which rows show.
     */
    private boolean fitPinnedRows() {
        int[] heights = pinnedHeights();
        int chosen = AppState.prefs(this).getInt(PINNED_ROWS_KEY, 0);
        int rows = chosen > 0 ? Math.min(chosen, rowsWithin(heights, 0.7f)) : rowsWithin(heights, 0.5f);
        return showRows(rows);
    }

    /** The pinned preview's height with 1, 2, … rows: the card around them, then each row and its divider. */
    private int[] pinnedHeights() {
        int width = pinned.getWidth() - pinned.getPaddingLeft() - pinned.getPaddingRight();
        int any = View.MeasureSpec.makeMeasureSpec(0, View.MeasureSpec.UNSPECIFIED);
        int full = View.MeasureSpec.makeMeasureSpec(Math.max(0, width), View.MeasureSpec.EXACTLY);
        int rowsWidth = View.MeasureSpec.makeMeasureSpec(Math.max(0, width - dp(20)), View.MeasureSpec.EXACTLY);
        pinnedHeader.measure(full, any);
        // The header, the handle, the card's margins, and the line under the pinned area.
        int used = pinnedHeader.getMeasuredHeight() + dp(24) + dp(16) + dp(1);
        int[] heights = new int[(pinnedRows.getChildCount() + 1) / 2];
        // Rows sit at even positions, each after the divider that separates it from the row above.
        for (int k = 0; k < heights.length; k++) {
            used += measured(k * 2, rowsWidth, any) + (k > 0 ? measured(k * 2 - 1, rowsWidth, any) : 0);
            heights[k] = used;
        }
        return heights;
    }

    /** The most rows that fit in {@code share} of the window's height, and at least one. */
    private int rowsWithin(int[] heights, float share) {
        int rows = 1;
        while (rows < heights.length && heights[rows] <= scroll.getHeight() * share) rows++;
        return Math.min(rows, Math.max(1, heights.length));
    }

    private String rowsShown(int rows) {
        int total = (pinnedRows.getChildCount() + 1) / 2;
        return getResources().getQuantityString(R.plurals.preview_rows_shown, total, rows, total);
    }

    private int shownRows() {
        int rows = 0;
        for (int i = 0; i < pinnedRows.getChildCount(); i += 2) if (pinnedRows.getChildAt(i).getVisibility() == View.VISIBLE) rows++;
        return rows;
    }

    private boolean showRows(int rows) {
        boolean changed = false;
        for (int i = 0; i < pinnedRows.getChildCount(); i++) {
            View child = pinnedRows.getChildAt(i);
            int visibility = i <= rows * 2 - 2 ? View.VISIBLE : View.GONE;
            if (child.getVisibility() != visibility) { child.setVisibility(visibility); changed = true; }
        }
        return changed;
    }

    /** Saves a size chosen with the handle and shows it. */
    private void chooseRows(int rows) {
        AppState.prefs(this).edit().putInt(PINNED_ROWS_KEY, rows).apply();
        if (showRows(rows)) refreshScrolled();
    }

    /**
     * The handle along the pinned preview's bottom edge: dragging it shows more or fewer rows, snapping to whole
     * rows between one and as many as fit in 70% of the window. Accessibility services offer Show more and Show
     * fewer conversations instead.
     */
    // The handle has no tap action; accessibility services resize it with its own actions instead.
    @android.annotation.SuppressLint("ClickableViewAccessibility")
    private View resizeHandle() {
        android.widget.FrameLayout handle = new android.widget.FrameLayout(this);
        handle.setId(R.id.pinned_preview_handle);
        handle.setFocusable(true);
        handle.setContentDescription(getString(R.string.resize_preview));
        View bar = new View(this);
        bar.setBackground(Ui.rounded(this, Ui.alpha(MUTED, .45f), 2));
        handle.addView(bar, new android.widget.FrameLayout.LayoutParams(dp(36), dp(4), Gravity.CENTER));
        int[][] drag = new int[1][];
        float[] start = new float[2];
        handle.setOnTouchListener((view, event) -> {
            switch (event.getActionMasked()) {
                case android.view.MotionEvent.ACTION_DOWN:
                    drag[0] = pinnedHeights();
                    start[0] = event.getRawY(); start[1] = shownRows();
                    // Keep the page from scrolling while the handle follows the finger.
                    view.getParent().requestDisallowInterceptTouchEvent(true);
                    bar.setBackground(Ui.rounded(this, ACCENT, 2));
                    return true;
                case android.view.MotionEvent.ACTION_MOVE: {
                    int[] heights = drag[0];
                    if (heights == null || heights.length == 0) return true;
                    float target = heights[(int) start[1] - 1] + event.getRawY() - start[0];
                    int best = 1, most = rowsWithin(heights, 0.7f);
                    for (int rows = 2; rows <= most; rows++)
                        if (Math.abs(heights[rows - 1] - target) < Math.abs(heights[best - 1] - target)) best = rows;
                    if (best != shownRows()) {
                        showRows(best);
                        view.performHapticFeedback(android.view.HapticFeedbackConstants.CLOCK_TICK);
                        refreshScrolled();
                    }
                    return true;
                }
                case android.view.MotionEvent.ACTION_UP:
                case android.view.MotionEvent.ACTION_CANCEL:
                    view.getParent().requestDisallowInterceptTouchEvent(false);
                    bar.setBackground(Ui.rounded(this, Ui.alpha(MUTED, .45f), 2));
                    if (drag[0] != null && shownRows() != (int) start[1]) chooseRows(shownRows());
                    drag[0] = null;
                    return true;
                default:
                    return false;
            }
        });
        handle.setAccessibilityDelegate(new View.AccessibilityDelegate() {
            @Override public void onInitializeAccessibilityNodeInfo(View host, android.view.accessibility.AccessibilityNodeInfo info) {
                super.onInitializeAccessibilityNodeInfo(host, info);
                int shown = shownRows(), most = rowsWithin(pinnedHeights(), 0.7f);
                info.setText(rowsShown(shown));
                if (shown < most) info.addAction(new android.view.accessibility.AccessibilityNodeInfo.AccessibilityAction(
                    R.id.action_show_more, getString(R.string.show_more_conversations)));
                if (shown > 1) info.addAction(new android.view.accessibility.AccessibilityNodeInfo.AccessibilityAction(
                    R.id.action_show_fewer, getString(R.string.show_fewer_conversations)));
            }
            @Override public boolean performAccessibilityAction(View host, int action, android.os.Bundle arguments) {
                int shown = shownRows(), most = rowsWithin(pinnedHeights(), 0.7f);
                int rows = action == R.id.action_show_more ? Math.min(most, shown + 1)
                    : action == R.id.action_show_fewer ? Math.max(1, shown - 1) : -1;
                if (rows < 0) return super.performAccessibilityAction(host, action, arguments);
                chooseRows(rows);
                host.announceForAccessibility(rowsShown(rows));
                return true;
            }
        });
        return handle;
    }

    private int measured(int index, int width, int height) {
        View view = pinnedRows.getChildAt(index);
        view.measure(width, height);
        return view.getMeasuredHeight();
    }

    /** Puts a swipe sketch at the start of the row whose value is {@code value}. */
    private GestureSketch sketch(TextView value, boolean right) {
        LinearLayout row = (LinearLayout) value.getParent().getParent();
        GestureSketch sketch = new GestureSketch(this, right);
        // Wider than an icon badge, with a smaller gap, so the text lines up with the rows below.
        LinearLayout.LayoutParams layout = new LinearLayout.LayoutParams(dp(50), dp(40));
        layout.setMarginEnd(dp(4));
        layout.gravity = Gravity.CENTER_VERTICAL;
        row.addView(sketch, 0, layout);
        // The divider above was inset for a row without an icon; inset it like the icon rows.
        LinearLayout group = (LinearLayout) row.getParent();
        int index = group.indexOfChild(row);
        if (index > 0 && group.getChildAt(index - 1).getLayoutParams() instanceof LinearLayout.LayoutParams
                && group.getChildAt(index - 1).getClass() == View.class)
            ((LinearLayout.LayoutParams) group.getChildAt(index - 1).getLayoutParams()).setMarginStart(dp(72));
        return sketch;
    }

    /** Lists {@code values} with the default marked, and saves the choice under {@code key}. */
    private void chooseGesture(int icon, int title, String key, String[] values, String fallback) {
        String current = gesture(key, values, fallback);
        CharSequence[] labels = new CharSequence[values.length];
        int selected = 0;
        for (int i = 0; i < values.length; i++) {
            labels[i] = getString(gestureLabel(values[i]))
                + (values[i].equals(fallback) ? " " + getString(R.string.call_button_order_default) : "");
            if (values[i].equals(current)) selected = i;
        }
        choiceDialog(icon, title, 0, labels, selected, which -> {
            AppState.prefs(this).edit().putString(key, values[which]).apply();
            changed();
        });
    }

    private String gesture(String key, String[] values, String fallback) {
        String saved = AppState.prefs(this).getString(key, fallback);
        for (String value : values) if (value.equals(saved)) return value;
        return fallback;
    }

    static int gestureLabel(String action) {
        switch (action) {
            case RowGestures.HIDE: return R.string.gesture_hide;
            case RowGestures.MUTE: return R.string.gesture_mute;
            case RowGestures.MODE: return R.string.gesture_mode;
            case RowGestures.OPEN_LINE: return R.string.open_line;
            case RowGestures.ENHANCE: return R.string.gesture_enhance;
            case RowGestures.DISMISS: return R.string.dismiss_notification;
            case RowGestures.CLEAR: return R.string.clear_previews;
            case RowGestures.DELETE: return R.string.delete_conversation;
            case RowGestures.ACTIONS: return R.string.gesture_actions;
            case RowGestures.NONE: return R.string.state_off;
            default: return R.string.gesture_pin;
        }
    }

    private int sort() {
        int sort = AppState.prefs(this).getInt(MainActivity.SORT_KEY, 0);
        return sort < 0 || sort > 3 ? 0 : sort;
    }

    /** Saves are already done; refresh the values, the preview, and any open conversation list. */
    private void changed() {
        int[] sorts = {R.string.sort_latest, R.string.sort_oldest, R.string.sort_name_ascending, R.string.sort_name_descending};
        sortValue.setText(sorts[sort()]);
        positionValue.setText(ModeIcons.positionLabel(ModeIcons.position(this)));
        int[] timeLabels = {R.string.date_time_format_smart, R.string.date_time_format_time,
            R.string.date_time_format_date_time, R.string.date_time_format_iso};
        String style = TimestampFormatter.style(this);
        for (int i = 0; i < TimestampStyles.ALL.length; i++) if (TimestampStyles.ALL[i].equals(style)) timeValue.setText(timeLabels[i]);
        String right = gesture(RowGestures.SWIPE_RIGHT_KEY, RowGestures.SWIPES, RowGestures.SWIPE_RIGHT_DEFAULT);
        String left = gesture(RowGestures.SWIPE_LEFT_KEY, RowGestures.SWIPES, RowGestures.SWIPE_LEFT_DEFAULT);
        swipeRightValue.setText(gestureLabel(right));
        swipeLeftValue.setText(gestureLabel(left));
        swipeRightSketch.show(right);
        swipeLeftSketch.show(left);
        longPressValue.setText(gestureLabel(gesture(RowGestures.LONG_PRESS_KEY, RowGestures.LONG_PRESSES, RowGestures.LONG_PRESS_DEFAULT)));
        int before = previewFilled ? preview.getHeight() : -1;
        fillPreview();
        if (before >= 0) keepPosition(before);
        sendBroadcast(new Intent(getPackageName() + ".UPDATED").setPackage(getPackageName()));
    }

    /**
     * Every option sits below the preview, so when a change makes the preview taller or shorter (Compact and
     * Detailed rows differ most), the page scrolls by the same amount before it is drawn, and the option just
     * chosen stays where it was under the finger.
     */
    private void keepPosition(int previewHeight) {
        android.view.ViewTreeObserver observer = scroll.getViewTreeObserver();
        observer.addOnPreDrawListener(new android.view.ViewTreeObserver.OnPreDrawListener() {
            @Override public boolean onPreDraw() {
                scroll.getViewTreeObserver().removeOnPreDrawListener(this);
                int change = preview.getHeight() - previewHeight;
                if (change != 0) scroll.scrollBy(0, change);
                return true;
            }
        });
    }

    /** Fictional conversations covering all three modes, plus a long name that shows how each position shortens names. */
    private void fillPreview() {
        String locale = "zh".equals(getResources().getConfiguration().getLocales().get(0).getLanguage()) ? "zh-TW" : "en-US";
        String[] ids = {DemoFixtures.DETAIL_ID, DemoFixtures.LONG_NAME_ID, "demo-books", "demo-garden"};
        java.util.List<MessageBuffer.Chat> samples = new java.util.ArrayList<>();
        for (String id : ids) for (MessageBuffer.Chat chat : DemoFixtures.conversations(locale))
            if (chat.id.equals(id)) samples.add(chat);
        long shift = ScreenshotDemo.now() - DemoFixtures.REFERENCE_TIME;
        java.util.List<Integer> counts = new java.util.ArrayList<>();
        java.util.List<String> times = new java.util.ArrayList<>();
        for (MessageBuffer.Chat chat : samples) {
            counts.add(chat.messages.size()); times.add(TimestampFormatter.format(this, chat.latest() + shift));
        }
        ConversationRows.Columns columns = ConversationRows.measure(this, counts, times);
        boolean compact = AppState.prefs(this).getBoolean(MainActivity.VIEW_KEY, true);
        String style = ModeIcons.style(this);
        addRows(preview, samples, times, columns, compact, samples.size());
        // Pinned, the preview shows as many of these rows as fit; see fitPinnedRows.
        addRows(pinnedRows, samples, times, columns, compact, samples.size());
        fittedFor = 0;
        if (pinned.getWidth() > 0) fitPinnedRows();
        pinnedIcons.removeAllViews();
        for (int mode : new int[] {AppState.MODE_POPUP, AppState.MODE_NO_POPUP, AppState.MODE_MUTE}) {
            LinearLayout.LayoutParams iconLayout = Ui.size(this, 20, 20);
            iconLayout.setMarginStart(dp(10));
            pinnedIcons.addView(Ui.icon(this, ModeIcons.icon(style, mode), INK), iconLayout);
        }
        if (previewFilled && Ui.motion()) {
            // A short fade marks each change.
            for (View changed : new View[] {preview, pinnedRows, pinnedIcons}) {
                changed.setAlpha(.3f);
                changed.animate().alpha(1f).setDuration(180).start();
            }
        }
        previewFilled = true;
        refreshScrolled();
    }

    private void addRows(LinearLayout target, java.util.List<MessageBuffer.Chat> samples, java.util.List<String> times,
            ConversationRows.Columns columns, boolean compact, int limit) {
        target.removeAllViews();
        String style = ModeIcons.style(this), position = ModeIcons.position(this);
        for (int i = 0; i < Math.min(limit, samples.size()); i++) {
            MessageBuffer.Chat chat = samples.get(i);
            DemoFixtures.NotificationState demoState = DemoFixtures.notificationState(chat.id);
            int mode = demoState == DemoFixtures.NotificationState.MUTED ? AppState.MODE_MUTE
                : demoState == DemoFixtures.NotificationState.NO_POPUP ? AppState.MODE_NO_POPUP : AppState.MODE_POPUP;
            ConversationRows.Item item = new ConversationRows.Item();
            item.id = chat.id; item.title = chat.title; item.count = chat.messages.size();
            item.preview = chat.messages.get(chat.messages.size() - 1).text; item.time = times.get(i);
            item.state = getString(mode == AppState.MODE_MUTE ? R.string.muted : mode == AppState.MODE_NO_POPUP ? R.string.mode_no_popup : R.string.mode_popup);
            item.icon = ModeIcons.icon(style, mode);
            if (i > 0) target.addView(Ui.divider(this, compact ? 78 : 82));
            LinearLayout row = new LinearLayout(this);
            if (compact) ConversationRows.compact(this, row, columns, position, item, null, null);
            else ConversationRows.detailed(this, row, item, null, null);
            target.addView(row, Ui.fill());
        }
    }
}

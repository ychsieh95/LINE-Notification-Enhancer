package cc.holey.linenotificationenhancer;

import android.content.Context;
import android.graphics.Rect;
import android.graphics.drawable.GradientDrawable;
import android.text.TextUtils;
import android.view.Gravity;
import android.view.TouchDelegate;
import android.view.View;
import android.view.accessibility.AccessibilityNodeInfo;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;
import java.util.List;

/**
 * Conversation list rows, shared by Conversations and the Conversation list preview. Both views lead
 * with the conversation's avatar. Compact places the notification mode icon where Conversation list →
 * Notification mode icon position says; Detailed shows the mode as a labeled chip.
 */
final class ConversationRows {
    private ConversationRows() { }

    /** Fixed column widths that keep icons, times, and count badges aligned across a list. */
    static final class Columns {
        int count, countHeight, time;
    }

    /** One conversation, as the rows need it. */
    static final class Item {
        String id, title, preview, time, state;
        int count, icon;
        boolean live, pinned;
    }

    static Columns measure(Context context, List<Integer> counts, List<String> times) {
        Columns columns = new Columns();
        android.text.TextPaint countPaint = Ui.text(context, "", Ui.Type.CAPTION, 0).getPaint();
        countPaint.setTypeface(Ui.BOLD);
        android.text.TextPaint timePaint = Ui.text(context, "", Ui.Type.CAPTION, 0).getPaint();
        for (int count : counts)
            columns.count = Math.max(columns.count, (int) Math.ceil(countPaint.measureText(String.valueOf(count))));
        for (String time : times)
            columns.time = Math.max(columns.time, (int) Math.ceil(timePaint.measureText(time)));
        android.graphics.Paint.FontMetrics metrics = countPaint.getFontMetrics();
        columns.countHeight = (int) Math.ceil(metrics.descent - metrics.ascent) + Ui.dp(context, 8);
        columns.count = Math.max(columns.count + Ui.dp(context, 14), columns.countHeight);
        return columns;
    }

    /**
     * Fills {@code row} with a Compact conversation. When {@code onModeTap} is set, tapping the mode icon
     * runs it with the icon as the anchor; the icon stays small but gets a 48dp touch area.
     */
    static void compact(Context context, LinearLayout row, Columns columns, String position, Item item,
            java.util.function.Consumer<View> onModeTap, String modeTapLabel) {
        position = ModeIconPositions.validOrDefault(position);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setPadding(Ui.dp(context, 16), Ui.dp(context, 12), Ui.dp(context, 16), Ui.dp(context, 12));
        row.setMinimumHeight(Ui.dp(context, 76));
        ImageView avatar = Ui.avatar(context, item.id, item.title, 48);
        LinearLayout.LayoutParams avatarLayout = Ui.size(context, 48, 48); avatarLayout.setMarginEnd(Ui.dp(context, 14));
        row.addView(avatar, avatarLayout);
        LinearLayout column = Ui.vertical(context);
        row.addView(column, Ui.weight(1));

        LinearLayout header = Ui.horizontal(context);
        TextView name = Ui.text(context, item.title, Ui.Type.HEADLINE, Ui.color(context, R.color.ink));
        name.setTextSize(16);
        name.setSingleLine(true); name.setEllipsize(TextUtils.TruncateAt.END);
        name.setIncludeFontPadding(false);
        boolean afterName = ModeIconPositions.AFTER_NAME.equals(position);
        int iconSpace = Ui.dp(context, 24);
        // After the name, the name and icon share the flexible space: the name keeps its own width so the
        // icon follows it, and is capped so a long name ellipsizes before the icon.
        LinearLayout nameGroup = !afterName ? header : new LinearLayout(context) {
            @Override protected void onMeasure(int widthSpec, int heightSpec) {
                int limit = Math.max(0, MeasureSpec.getSize(widthSpec) - iconSpace);
                if (name.getMaxWidth() != limit) name.setMaxWidth(limit);
                super.onMeasure(widthSpec, heightSpec);
            }
        };
        if (afterName) {
            nameGroup.setGravity(Gravity.CENTER_VERTICAL);
            header.addView(nameGroup, Ui.weight(1));
            nameGroup.addView(name, new LinearLayout.LayoutParams(-2, -2));
        } else {
            header.addView(name, Ui.weight(1));
        }
        ImageView mode = modeIcon(context, row, item, onModeTap, modeTapLabel);
        LinearLayout.LayoutParams iconLayout = Ui.size(context, 16, 16);
        if (ModeIconPositions.beforeName(position)) {
            iconLayout.setMarginEnd(Ui.dp(context, 8)); header.addView(mode, 0, iconLayout);
        } else {
            iconLayout.setMarginStart(Ui.dp(context, 8)); nameGroup.addView(mode, iconLayout);
        }
        if (item.pinned) header.addView(pin(context), pinLayout(context));
        TextView latest = Ui.text(context, item.time, Ui.Type.CAPTION, Ui.color(context, R.color.muted));
        latest.setSingleLine(true);
        latest.setGravity(ModeIconPositions.TIME_AFTER_ICON.equals(position) ? Gravity.START : Gravity.END);
        latest.setIncludeFontPadding(false);
        // Only the icon-column layouts need a fixed time width to keep icons aligned.
        boolean fixedTime = ModeIconPositions.TIME_COLUMN.equals(position) || ModeIconPositions.TIME_AFTER_ICON.equals(position);
        LinearLayout.LayoutParams timeLayout = new LinearLayout.LayoutParams(fixedTime ? columns.time : -2, -2);
        timeLayout.setMarginStart(Ui.dp(context, 8)); header.addView(latest, timeLayout);
        column.addView(header);
        column.addView(Ui.space(context, 5));

        LinearLayout body = Ui.horizontal(context);
        if (ModeIconPositions.BEFORE_NAME_INDENTED.equals(position)) body.setPaddingRelative(Ui.dp(context, 24), 0, 0, 0);
        TextView preview = Ui.text(context, item.preview, Ui.Type.BODY_SMALL, Ui.color(context, R.color.muted));
        preview.setTextSize(15);
        Ui.ellipsize(preview, 2);
        body.addView(preview, Ui.weight(1));
        FrameLayout countColumn = new FrameLayout(context);
        countColumn.addView(countBadge(context, item.count, columns.countHeight), new FrameLayout.LayoutParams(
            Math.max(columns.countHeight, badgeWidth(context, item.count)), columns.countHeight, Gravity.END | Gravity.CENTER_VERTICAL));
        LinearLayout.LayoutParams countLayout = new LinearLayout.LayoutParams(columns.count, -2);
        countLayout.setMarginStart(Ui.dp(context, 12)); body.addView(countColumn, countLayout);
        column.addView(body);
    }

    /** Fills {@code row} with a Detailed conversation: larger avatar, longer preview, and a mode chip. */
    static void detailed(Context context, LinearLayout row, Item item, java.util.function.Consumer<View> onModeTap, String modeTapLabel) {
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.TOP);
        row.setPadding(Ui.dp(context, 16), Ui.dp(context, 16), Ui.dp(context, 16), Ui.dp(context, 16));
        ImageView avatar = Ui.avatar(context, item.id, item.title, 52);
        LinearLayout.LayoutParams avatarLayout = Ui.size(context, 52, 52); avatarLayout.setMarginEnd(Ui.dp(context, 14));
        row.addView(avatar, avatarLayout);
        LinearLayout column = Ui.vertical(context);
        row.addView(column, Ui.weight(1));
        LinearLayout header = Ui.horizontal(context);
        TextView name = Ui.text(context, item.title, Ui.Type.HEADLINE, Ui.color(context, R.color.ink));
        name.setTextSize(18);
        Ui.ellipsize(name, 2);
        header.addView(name, Ui.weight(1));
        if (item.pinned) header.addView(pin(context), pinLayout(context));
        if (item.time != null && !item.time.isEmpty()) {
            TextView latest = Ui.text(context, item.time, Ui.Type.CAPTION, Ui.color(context, R.color.muted));
            latest.setSingleLine(true);
            LinearLayout.LayoutParams timeLayout = new LinearLayout.LayoutParams(-2, -2); timeLayout.setMarginStart(Ui.dp(context, 8));
            header.addView(latest, timeLayout);
        }
        column.addView(header);
        TextView preview = Ui.text(context, item.preview, Ui.Type.BODY, Ui.color(context, R.color.muted));
        Ui.ellipsize(preview, 3);
        preview.setPadding(0, Ui.dp(context, 6), 0, Ui.dp(context, 10));
        column.addView(preview);
        LinearLayout meta = Ui.horizontal(context);
        LinearLayout chip = Ui.horizontal(context);
        chip.setPadding(Ui.dp(context, 10), Ui.dp(context, 5), Ui.dp(context, 12), Ui.dp(context, 5));
        chip.setBackground(Ui.rounded(context, Ui.color(context, R.color.neutral_surface), 14));
        ImageView mode = modeIcon(context, row, item, onModeTap, modeTapLabel);
        chip.addView(mode, Ui.size(context, 16, 16));
        TextView state = Ui.text(context, item.state, Ui.Type.CAPTION, Ui.color(context, R.color.ink));
        state.setSingleLine(true); state.setEllipsize(TextUtils.TruncateAt.END);
        state.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
        LinearLayout.LayoutParams stateLayout = new LinearLayout.LayoutParams(-2, -2); stateLayout.setMarginStart(Ui.dp(context, 6));
        chip.addView(state, stateLayout);
        meta.addView(chip, new LinearLayout.LayoutParams(-2, -2));
        meta.addView(new View(context), Ui.weight(1));
        if (item.count > 0) {
            Columns columns = measure(context, java.util.Collections.singletonList(item.count), java.util.Collections.emptyList());
            meta.addView(countBadge(context, item.count, columns.countHeight),
                new LinearLayout.LayoutParams(Math.max(columns.countHeight, badgeWidth(context, item.count)), columns.countHeight));
        }
        column.addView(meta);
    }

    /** The small mode icon; tappable when {@code onModeTap} is set. Its description names the mode. */
    private static ImageView modeIcon(Context context, View row, Item item, java.util.function.Consumer<View> onModeTap, String label) {
        ImageView mode = new ImageView(context);
        mode.setId(R.id.conversation_mode_icon);
        mode.setImageResource(item.icon);
        mode.setColorFilter(Ui.color(context, R.color.muted));
        mode.setContentDescription(item.state); mode.setTooltipText(item.state);
        if (onModeTap != null) {
            mode.setOnClickListener(onModeTap::accept);
            mode.setAccessibilityDelegate(new View.AccessibilityDelegate() {
                @Override public void onInitializeAccessibilityNodeInfo(View view, AccessibilityNodeInfo info) {
                    super.onInitializeAccessibilityNodeInfo(view, info);
                    info.setClassName(android.widget.Button.class.getName());
                    info.addAction(new AccessibilityNodeInfo.AccessibilityAction(AccessibilityNodeInfo.ACTION_CLICK, label));
                }
            });
            // Route touches near the icon to it; the row keeps handling the rest.
            row.addOnLayoutChangeListener((view, left, top, right, bottom, oldLeft, oldTop, oldRight, oldBottom) -> {
                if (!(row instanceof android.view.ViewGroup) || mode.getParent() == null) return;
                Rect area = new Rect();
                mode.getDrawingRect(area);
                ((android.view.ViewGroup) row).offsetDescendantRectToMyCoords(mode, area);
                int extraX = Math.max(0, (Ui.dp(context, 48) - area.width()) / 2);
                int extraY = Math.max(0, (Ui.dp(context, 48) - area.height()) / 2);
                area.inset(-extraX, -extraY);
                row.setTouchDelegate(new TouchDelegate(area, mode));
            });
        }
        return mode;
    }

    /** The pinned marker beside the time; the row's description already says it is pinned. */
    private static ImageView pin(Context context) {
        ImageView pin = new ImageView(context);
        pin.setId(R.id.conversation_pinned_icon);
        pin.setImageResource(R.drawable.ic_pin);
        pin.setColorFilter(Ui.color(context, R.color.muted));
        pin.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
        return pin;
    }

    private static LinearLayout.LayoutParams pinLayout(Context context) {
        LinearLayout.LayoutParams layout = Ui.size(context, 14, 14);
        layout.gravity = Gravity.CENTER_VERTICAL; layout.setMarginStart(Ui.dp(context, 8));
        return layout;
    }

    private static int badgeWidth(Context context, int count) {
        android.text.TextPaint paint = Ui.text(context, "", Ui.Type.CAPTION, 0).getPaint();
        paint.setTypeface(Ui.BOLD);
        return (int) Math.ceil(paint.measureText(String.valueOf(count))) + Ui.dp(context, 14);
    }

    /** The captured-message count: a tinted pill that is a circle for a single digit. */
    private static TextView countBadge(Context context, int count, int height) {
        TextView badge = Ui.text(context, String.valueOf(count), Ui.Type.CAPTION, ColorSettings.dark(context)
            ? Ui.color(context, R.color.accent) : Ui.color(context, R.color.ink));
        badge.setTypeface(Ui.BOLD);
        badge.setSingleLine(true); badge.setIncludeFontPadding(false); badge.setLineSpacing(0, 1);
        badge.setGravity(Gravity.CENTER);
        GradientDrawable pill = new GradientDrawable();
        pill.setColor(Ui.color(context, R.color.accent_surface));
        pill.setCornerRadius(height / 2f); badge.setBackground(pill);
        badge.setContentDescription(context.getResources().getQuantityString(R.plurals.conversation_message_count, count, count));
        return badge;
    }
}

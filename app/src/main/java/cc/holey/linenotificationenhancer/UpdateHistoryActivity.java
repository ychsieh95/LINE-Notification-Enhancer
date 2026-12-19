package cc.holey.linenotificationenhancer;

import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.view.Gravity;
import android.view.View;
import android.view.accessibility.AccessibilityNodeInfo;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.os.Bundle;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

public final class UpdateHistoryActivity extends InformationActivity {
    private static final String STATE_EXPANDED = "update_history_expanded";
    private static final String CLOSED_TESTING = "closed-testing";
    /** Keys of the versions (and the closed-testing group) currently open; null until defaults are applied. */
    private Set<String> expanded;

    @Override public void onCreate(Bundle state) {
        ArrayList<String> saved = state == null ? null : state.getStringArrayList(STATE_EXPANDED);
        if (saved != null) expanded = new HashSet<>(saved);
        super.onCreate(state);
    }

    @Override protected void onSaveInstanceState(Bundle state) {
        super.onSaveInstanceState(state);
        if (expanded != null) state.putStringArrayList(STATE_EXPANDED, new ArrayList<>(expanded));
    }

    @Override protected int titleResource() { return R.string.update_history; }
    @Override protected int introductionResource() { return R.string.update_history_intro; }
    @Override protected void addSections(LinearLayout parent) {
        section(parent, R.string.version, appVersion());
        List<UpdateHistory.Entry> entries;
        try (java.io.Reader reader = new java.io.InputStreamReader(
                getAssets().open(UpdateHistory.assetName(
                        getResources().getConfiguration().getLocales().get(0).toLanguageTag())),
                java.nio.charset.StandardCharsets.UTF_8)) {
            entries = UpdateHistory.read(reader);
        } catch (java.io.IOException exception) {
            android.util.Log.e("UpdateHistory", "Cannot read bundled update history", exception);
            section(parent, R.string.update_history, R.string.update_history_unavailable);
            return;
        }
        // Gradle debug and SDK demo builds install the .debug package; release and production builds do not.
        boolean debugBuild = getPackageName().endsWith(".debug");
        List<UpdateHistory.Entry> shown = UpdateHistory.shown(entries, debugBuild);
        if (expanded == null) {
            expanded = new HashSet<>();
            for (UpdateHistory.Entry entry : shown)
                if (UpdateHistory.expandedByDefault(shown, entry)) expanded.add(entry.version);
        }
        List<UpdateHistory.Entry> closedTesting = new ArrayList<>();
        List<Object> items = new ArrayList<>();
        for (UpdateHistory.Entry entry : shown) {
            if (!UpdateHistory.closedTesting(entry)) items.add(entry);
            else {
                if (closedTesting.isEmpty()) items.add(closedTesting);
                closedTesting.add(entry);
            }
        }
        for (int i = 0; i < items.size(); i++) {
            LinearLayout content = timelineRow(parent, i == 0, i == items.size() - 1);
            if (items.get(i) instanceof UpdateHistory.Entry) {
                UpdateHistory.Entry entry = (UpdateHistory.Entry) items.get(i);
                changes(collapsible(content, entry.version, entry.heading, 16, ACCENT), entry);
            } else {
                String title = getString(R.string.update_history_closed_testing,
                        closedTesting.get(closedTesting.size() - 1).version, closedTesting.get(0).version);
                LinearLayout group = collapsible(content, CLOSED_TESTING, title, 16, ACCENT);
                TextView detail = text(R.string.update_history_closed_testing_detail, 14, MUTED, false);
                detail.setPadding(0, 0, 0, dp(8));
                group.addView(detail);
                for (UpdateHistory.Entry entry : closedTesting)
                    changes(collapsible(group, entry.version, entry.heading, 15, INK), entry);
            }
        }
    }

    private void changes(LinearLayout body, UpdateHistory.Entry entry) {
        for (UpdateHistory.Change change : entry.changes) section(body, change.title, change.body);
    }

    /** A tappable heading with a chevron that shows or hides the returned body. */
    private LinearLayout collapsible(LinearLayout parent, String key, CharSequence title, int size, int color) {
        LinearLayout header = new LinearLayout(this);
        header.setGravity(Gravity.CENTER_VERTICAL);
        header.setMinimumHeight(dp(48));
        TextView label = text(title, size, color, true);
        header.addView(label, new LinearLayout.LayoutParams(0, -2, 1));
        ImageView chevron = new ImageView(this);
        chevron.setImageResource(R.drawable.ic_expand_more);
        chevron.setColorFilter(color);
        chevron.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
        LinearLayout.LayoutParams chevronLayout = new LinearLayout.LayoutParams(dp(24), dp(24));
        chevronLayout.setMarginStart(dp(12));
        header.addView(chevron, chevronLayout);
        android.util.TypedValue ripple = new android.util.TypedValue();
        getTheme().resolveAttribute(android.R.attr.selectableItemBackground, ripple, true);
        header.setBackgroundResource(ripple.resourceId);
        header.setFocusable(true);
        if (android.os.Build.VERSION.SDK_INT >= 28) header.setAccessibilityHeading(true);
        LinearLayout body = new LinearLayout(this);
        body.setOrientation(LinearLayout.VERTICAL);
        body.setPadding(0, dp(4), 0, dp(4));
        parent.addView(header, new LinearLayout.LayoutParams(-1, -2));
        parent.addView(body, new LinearLayout.LayoutParams(-1, -2));
        Runnable apply = () -> {
            boolean open = expanded.contains(key);
            body.setVisibility(open ? View.VISIBLE : View.GONE);
            chevron.setRotation(open ? 180 : 0);
            if (android.os.Build.VERSION.SDK_INT >= 30)
                header.setStateDescription(getString(open ? R.string.expanded : R.string.collapsed));
        };
        Runnable toggle = () -> {
            if (!expanded.remove(key)) expanded.add(key);
            apply.run();
        };
        header.setOnClickListener(view -> toggle.run());
        header.setAccessibilityDelegate(new View.AccessibilityDelegate() {
            @Override public void onInitializeAccessibilityNodeInfo(View view, AccessibilityNodeInfo info) {
                super.onInitializeAccessibilityNodeInfo(view, info);
                info.setClassName(android.widget.Button.class.getName());
                info.addAction(expanded.contains(key) ? AccessibilityNodeInfo.AccessibilityAction.ACTION_COLLAPSE
                        : AccessibilityNodeInfo.AccessibilityAction.ACTION_EXPAND);
            }
            @Override public boolean performAccessibilityAction(View view, int action, Bundle arguments) {
                if (action == AccessibilityNodeInfo.ACTION_EXPAND || action == AccessibilityNodeInfo.ACTION_COLLAPSE) {
                    if (expanded.contains(key) != (action == AccessibilityNodeInfo.ACTION_EXPAND)) toggle.run();
                    return true;
                }
                return super.performAccessibilityAction(view, action, arguments);
            }
        });
        apply.run();
        return body;
    }

    private LinearLayout timelineRow(LinearLayout parent, boolean first, boolean last) {
        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setBaselineAligned(false);
        View rail = new View(this) {
            private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
            @Override protected void onDraw(Canvas canvas) {
                super.onDraw(canvas);
                float x = getWidth() / 2f;
                float y = dp(24);
                paint.setColor(color(R.color.divider));
                paint.setStrokeWidth(dp(2));
                canvas.drawLine(x, first ? y : 0, x, last ? y : getHeight(), paint);
                paint.setColor(BG);
                canvas.drawCircle(x, y, dp(8), paint);
                paint.setColor(ACCENT);
                canvas.drawCircle(x, y, dp(5), paint);
            }
        };
        rail.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
        LinearLayout.LayoutParams railLayout = new LinearLayout.LayoutParams(dp(24), -1);
        railLayout.setMarginEnd(dp(12));
        row.addView(rail, railLayout);
        LinearLayout content = new LinearLayout(this);
        content.setOrientation(LinearLayout.VERTICAL);
        content.setPadding(0, 0, 0, dp(8));
        row.addView(content, new LinearLayout.LayoutParams(0, -2, 1));
        parent.addView(row, new LinearLayout.LayoutParams(-1, -2));
        return content;
    }
}

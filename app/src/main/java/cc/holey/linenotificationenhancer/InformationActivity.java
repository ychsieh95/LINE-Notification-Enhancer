package cc.holey.linenotificationenhancer;

import android.content.Intent;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.widget.FrameLayout;
import android.widget.ImageButton;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.Switch;
import android.widget.TextView;

/**
 * The page scaffold: a large title and introduction that scroll away under a floating app bar, which then
 * shows a compact title. Content sits in a centered column that stops growing on wide screens.
 */
public abstract class InformationActivity extends NavigationActivity {
    protected ScrollView scroll;
    protected LinearLayout sections;
    /**
     * An area that stays under the app bar while the page scrolls, invisible until a page shows something in
     * it. It sits in the same centered column as the sections and has the page background, so content
     * scrolls out of sight beneath it; it is drawn under the app bar so it can slide up behind it.
     */
    protected Ui.Column pinned;
    private FrameLayout pinnedArea;
    private View bar, barLine, pinnedLine;
    private TextView compactTitle, largeTitle;
    private LinearLayout barActions;
    private int section;

    @Override public void onCreate(Bundle state) {
        super.onCreate(state);
        FrameLayout root = new FrameLayout(this);
        root.setBackgroundColor(BG);

        scroll = new ScrollView(this);
        scroll.setId(R.id.information_scroll);
        scroll.setClipToPadding(false);
        scroll.setVerticalScrollBarEnabled(false);
        root.addView(scroll, new FrameLayout.LayoutParams(-1, -1));
        Ui.Column column = new Ui.Column(this, 760);
        int side = dp(Ui.wide(this) ? 32 : 18);
        column.setPadding(side, 0, side, 0);
        scroll.addView(column, new FrameLayout.LayoutParams(-1, -2));

        View topSpace = new View(this);
        column.addView(topSpace, new LinearLayout.LayoutParams(1, dp(64)));
        largeTitle = Ui.heading(this, getText(titleResource()), Ui.Type.DISPLAY, INK);
        largeTitle.setPadding(dp(4), dp(8), dp(4), 0);
        column.addView(largeTitle, Ui.fill());
        if (introductionResource() != 0) {
            TextView introduction = Ui.text(this, getText(introductionResource()), Ui.Type.BODY, MUTED);
            introduction.setPadding(dp(4), dp(10), dp(4), 0);
            column.addView(introduction, Ui.fill());
        }
        Ui.gap(column, 24);
        sections = Ui.vertical(this);
        column.addView(sections, Ui.fill());
        View bottomSpace = new View(this);
        column.addView(bottomSpace, new LinearLayout.LayoutParams(1, dp(32)));

        // The pinned area: added before the bar, so it slides up under it.
        pinnedArea = new FrameLayout(this) {
            // Always as tall as its content: rows that fill the height they are offered would otherwise
            // stretch it to the bottom of the screen.
            @Override protected void onMeasure(int widthSpec, int heightSpec) {
                super.onMeasure(widthSpec, View.MeasureSpec.makeMeasureSpec(0, View.MeasureSpec.UNSPECIFIED));
            }
        };
        pinnedArea.setId(R.id.information_pinned);
        pinnedArea.setBackgroundColor(BG);
        pinnedArea.setVisibility(View.INVISIBLE);
        pinned = new Ui.Column(this, 760);
        pinned.setPadding(side, 0, side, 0);
        pinnedArea.addView(pinned, new FrameLayout.LayoutParams(-1, -2));
        pinnedLine = new View(this);
        pinnedLine.setBackgroundColor(color(R.color.divider));
        pinnedArea.addView(pinnedLine, new FrameLayout.LayoutParams(-1, Math.max(1, dp(1) * 3 / 4), Gravity.BOTTOM));
        root.addView(pinnedArea, new FrameLayout.LayoutParams(-1, -2, Gravity.TOP));

        // The floating app bar: back, a compact title that appears once the large one scrolls away, and actions.
        FrameLayout appBar = new FrameLayout(this);
        bar = appBar;
        LinearLayout barRow = Ui.horizontal(this);
        barRow.setPadding(dp(10), 0, dp(10), 0);
        ImageButton back = Ui.tonalIconButton(this, R.drawable.ic_arrow_back, getString(R.string.back), this::navigateBack);
        back.setId(R.id.information_back);
        barRow.addView(back);
        compactTitle = Ui.text(this, getText(titleResource()), Ui.Type.HEADLINE, INK);
        compactTitle.setSingleLine(true);
        compactTitle.setEllipsize(android.text.TextUtils.TruncateAt.END);
        compactTitle.setAlpha(0f);
        compactTitle.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
        LinearLayout.LayoutParams titleLayout = Ui.weight(1); titleLayout.setMarginStart(dp(12));
        barRow.addView(compactTitle, titleLayout);
        barActions = Ui.horizontal(this);
        barRow.addView(barActions);
        addToolbarActions(barActions);
        appBar.addView(barRow, new FrameLayout.LayoutParams(-1, dp(64), Gravity.BOTTOM));
        barLine = new View(this);
        barLine.setBackgroundColor(color(R.color.divider));
        barLine.setAlpha(0f);
        appBar.addView(barLine, new FrameLayout.LayoutParams(-1, Math.max(1, dp(1) * 3 / 4), Gravity.BOTTOM));
        appBar.setBackgroundColor(Ui.alpha(BG, 0f));
        root.addView(appBar, new FrameLayout.LayoutParams(-1, dp(64), Gravity.TOP));

        Ui.insets(root, (left, top, right, bottom) -> {
            appBar.getLayoutParams().height = top + dp(64);
            appBar.setPadding(left, top, right, 0);
            appBar.requestLayout();
            topSpace.getLayoutParams().height = top + dp(64);
            topSpace.requestLayout();
            ((FrameLayout.LayoutParams) pinnedArea.getLayoutParams()).topMargin = top + dp(64);
            pinnedArea.setPadding(left, 0, right, 0);
            pinnedArea.requestLayout();
            scroll.setPadding(left, 0, right, bottom);
        });
        scroll.setOnScrollChangeListener((view, x, y, oldX, oldY) -> { onPageScrolled(y); updateBar(y); });
        setContentView(root);
        addSections(sections);
        // Sections rise in on arrival, but not when the page is rebuilt in a new language or appearance.
        if (state == null) for (int i = 0; i < sections.getChildCount(); i++) Ui.enter(sections.getChildAt(i), i);
        // A rebuilt page gets its scroll position back during layout without a scroll event, so set the app bar
        // for that position once the first layout is done.
        scroll.getViewTreeObserver().addOnGlobalLayoutListener(new android.view.ViewTreeObserver.OnGlobalLayoutListener() {
            @Override public void onGlobalLayout() {
                scroll.getViewTreeObserver().removeOnGlobalLayoutListener(this);
                onPageScrolled(scroll.getScrollY()); updateBar(scroll.getScrollY());
            }
        });
        ScreenshotDemo.markReady(root);
    }

    private void updateBar(int y) {
        float titleEnd = largeTitle.getBottom() - dp(64) - (bar.getHeight() - dp(64));
        float progress = Math.max(0f, Math.min(1f, (y - titleEnd + dp(28)) / dp(28)));
        compactTitle.setAlpha(progress);
        // The pinned area draws its own line below it while shown.
        barLine.setAlpha(pinnedShown() ? 0f : Math.min(1f, y / (float) dp(24)));
        bar.setBackgroundColor(Ui.alpha(BG, Math.min(1f, y / (float) dp(24))));
    }

    /** Called as the page scrolls, before the app bar updates, so a page can move its pinned area. */
    protected void onPageScrolled(int y) { }

    /** Runs {@link #onPageScrolled} again for the current position, after the page's layout changed. */
    protected void refreshScrolled() {
        scroll.post(() -> { onPageScrolled(scroll.getScrollY()); updateBar(scroll.getScrollY()); });
    }

    /**
     * Shows or hides the pinned area. {@code offset} (0 or less) slides it up under the app bar, as when the
     * next section pushes it away.
     */
    protected void showPinned(boolean shown, float offset) {
        boolean was = pinnedShown();
        pinnedArea.setTranslationY(shown ? offset : 0);
        if (shown == was) return;
        pinnedArea.setVisibility(shown ? View.VISIBLE : View.INVISIBLE);
        if (shown && Ui.motion()) { pinnedArea.setAlpha(0f); pinnedArea.animate().alpha(1f).setDuration(120).start(); }
        else { pinnedArea.animate().cancel(); pinnedArea.setAlpha(1f); }
    }

    protected boolean pinnedShown() { return pinnedArea.getVisibility() == View.VISIBLE; }

    /** The height of the pinned area, as laid out, whether or not it is shown. */
    protected int pinnedHeight() { return pinnedArea.getHeight(); }

    /** Where the app bar ends, measured from the top of the page. */
    protected int barBottom() { return bar.getHeight(); }

    /** Where {@code view} sits in the scrolling content, from its top. */
    protected int offsetInPage(View view) {
        int top = 0;
        while (view != null && view != scroll) {
            top += view.getTop();
            view = view.getParent() instanceof View ? (View) view.getParent() : null;
        }
        return top;
    }

    /** Rebuilds the sections in place, keeping the scroll position, after state changed elsewhere. */
    protected void rebuild() {
        int position = scroll.getScrollY();
        section = 0;
        sections.removeAllViews();
        addSections(sections);
        scroll.post(() -> scroll.scrollTo(0, position));
    }

    protected abstract int titleResource();
    /** The introduction under the title, or 0 for none. */
    protected abstract int introductionResource();
    protected abstract void addSections(LinearLayout parent);

    protected void addToolbarActions(LinearLayout toolbar) { }
    protected void navigateBack() { finish(); }

    // ---------------------------------------------------------------- groups

    /** A labeled group of rows; pass 0 for no label. */
    protected LinearLayout group(LinearLayout parent, int label) {
        return group(parent, label == 0 ? null : getText(label));
    }

    protected LinearLayout group(LinearLayout parent, CharSequence label) {
        if (label != null) {
            TextView heading = Ui.heading(this, label, Ui.Type.OVERLINE, ACCENT);
            heading.setPadding(dp(6), section == 0 ? 0 : dp(8), dp(6), dp(10));
            parent.addView(heading, Ui.fill());
        }
        LinearLayout group = Ui.group(this);
        LinearLayout.LayoutParams layout = Ui.fill(); layout.bottomMargin = dp(20);
        parent.addView(group, layout);
        section++;
        return group;
    }

    /** A titled card for reading: the heading inside the card, then text. */
    protected LinearLayout sectionCard(LinearLayout parent, int title) { return sectionCard(parent, getText(title)); }

    protected LinearLayout sectionCard(LinearLayout parent, CharSequence title) {
        LinearLayout card = Ui.group(this);
        card.setPadding(dp(20), dp(18), dp(20), dp(18));
        TextView heading = Ui.heading(this, title, Ui.Type.HEADLINE, INK);
        card.addView(heading, Ui.fill());
        LinearLayout.LayoutParams layout = Ui.fill(); layout.bottomMargin = dp(12);
        parent.addView(card, layout);
        section++;
        return card;
    }

    protected void section(LinearLayout parent, int title, int body) { section(parent, getText(title), getText(body)); }
    protected void section(LinearLayout parent, int title, CharSequence body) { section(parent, getText(title), body); }

    protected void section(LinearLayout parent, CharSequence title, CharSequence body) {
        LinearLayout card = sectionCard(parent, title);
        TextView description = Ui.text(this, body, Ui.Type.BODY, MUTED);
        description.setPadding(0, dp(8), 0, 0);
        description.setTextIsSelectable(true);
        card.addView(description, Ui.fill());
    }

    /** A titled card whose body is split into bullet points, one per sentence. */
    protected void bulletSection(LinearLayout parent, int title, int body) {
        LinearLayout card = sectionCard(parent, title);
        java.util.List<String> points = sentences(getString(body));
        for (int i = 0; i < points.size(); i++) {
            LinearLayout row = Ui.horizontal(this);
            row.setGravity(Gravity.TOP);
            View dot = new View(this);
            dot.setBackground(Ui.oval(Ui.alpha(ACCENT, .7f)));
            dot.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
            LinearLayout.LayoutParams dotLayout = Ui.size(this, 6, 6);
            dotLayout.topMargin = dp(9); dotLayout.setMarginEnd(dp(12)); dotLayout.setMarginStart(dp(2));
            row.addView(dot, dotLayout);
            TextView point = Ui.text(this, points.get(i), Ui.Type.BODY_SMALL, MUTED);
            point.setTextSize(15);
            point.setTextIsSelectable(true);
            row.addView(point, Ui.weight(1));
            row.setPadding(0, dp(i == 0 ? 12 : 8), 0, 0);
            card.addView(row, Ui.fill());
        }
    }

    /** Splits prose into sentences: after "." before a capital letter, or after "。". */
    static java.util.List<String> sentences(String text) {
        java.util.List<String> result = new java.util.ArrayList<>();
        for (String part : text.split("(?<=\\.)\\s+(?=[A-Z])|(?<=。)")) {
            String trimmed = part.trim();
            if (!trimmed.isEmpty()) result.add(trimmed);
        }
        return result;
    }

    /** A group with one row that opens {@code url} in the browser; the row shows the site name. */
    protected void linkSection(LinearLayout parent, int title, int label, String url) {
        LinearLayout group = group(parent, title);
        Rows.external(group, View.NO_ID, R.drawable.ic_open_external, getText(label), android.net.Uri.parse(url).getHost(), () -> openLink(url));
    }

    protected void externalRow(LinearLayout group, int id, int title, CharSequence detail, Runnable action) {
        Rows.external(group, id, 0, getText(title), detail, action);
    }

    protected TextView valueRow(LinearLayout group, int id, int title, CharSequence value, Runnable action) {
        return Rows.value(group, id, 0, getText(title), value, action);
    }

    protected Switch switchRow(LinearLayout group, int id, int title, int detail, boolean checked,
            java.util.function.Consumer<Boolean> change) {
        return Rows.toggle(group, id, 0, getText(title), detail == 0 ? null : getText(detail), checked, change);
    }

    protected void destructiveRow(LinearLayout group, int id, int icon, int title, int detail, Runnable action) {
        Rows.danger(group, id, icon, getText(title), getText(detail), action);
    }

    protected TextView note(LinearLayout group, int text) { return Rows.note(group, getText(text)); }

    /** A sheet with an explanation and one option per label; choosing an option applies it and closes. */
    protected android.app.AlertDialog choiceDialog(int icon, int title, int notice, CharSequence[] labels, int selected,
            java.util.function.IntConsumer choose) {
        return StyledDialogs.choice(this, icon, title, notice, labels, selected, choose);
    }

    protected TextView text(int resource, int size, int color, boolean bold) {
        return text(getText(resource), size, color, bold);
    }

    protected TextView text(CharSequence content, int size, int color, boolean bold) {
        TextView view = Ui.text(this, content, bold ? Ui.Type.HEADLINE : Ui.Type.BODY, color);
        view.setTextSize(size);
        return view;
    }

    protected void open(Class<?> page) { startActivity(new Intent(this, page)); }

    protected void openLink(String url) {
        launchExternal(new Intent(Intent.ACTION_VIEW, android.net.Uri.parse(url)));
    }

    protected void composeEmail(String address) {
        launchExternal(new Intent(Intent.ACTION_SENDTO, android.net.Uri.parse("mailto:" + address)));
    }

    protected void launchExternal(Intent intent) {
        try {
            startActivity(intent);
        } catch (android.content.ActivityNotFoundException exception) {
            android.widget.Toast.makeText(this, R.string.no_compatible_app, android.widget.Toast.LENGTH_LONG).show();
        }
    }

    protected String appVersion() {
        try {
            android.content.pm.PackageInfo info = getPackageManager().getPackageInfo(getPackageName(), 0);
            long code = android.os.Build.VERSION.SDK_INT >= 28 ? info.getLongVersionCode() : info.versionCode;
            return getString(R.string.app_version, info.versionName, code);
        } catch (android.content.pm.PackageManager.NameNotFoundException e) {
            return getString(R.string.version_unavailable);
        }
    }

    /** Scrolls so {@code target} sits just under the app bar. */
    protected void scrollTo(View target, View focus) {
        sections.post(() -> {
            int top = offsetInPage(target);
            int covered = bar.getHeight() + (pinnedShown() ? pinnedArea.getHeight() : 0);
            scroll.smoothScrollTo(0, Math.max(0, top - covered - dp(12)));
            if (focus != null) focus.requestFocus();
        });
    }
}

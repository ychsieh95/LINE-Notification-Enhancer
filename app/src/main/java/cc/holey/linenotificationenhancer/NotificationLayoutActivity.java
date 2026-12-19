package cc.holey.linenotificationenhancer;

import android.view.Gravity;
import android.view.View;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

/** Visual picker for how enhanced conversations look when expanded. */
public final class NotificationLayoutActivity extends InformationActivity {
    private Ui.SelectableTile nativeOption, alignedOption;
    private LinearLayout customStyleSection;
    private Ui.ChoiceRow bigTextOption, inboxOption, remoteViewsOption;

    @Override protected int titleResource() { return R.string.notification_layout; }
    @Override protected int introductionResource() { return R.string.notification_layout_intro; }

    @Override protected void addSections(LinearLayout parent) {
        LinearLayout card = group(parent, R.string.notification_layout_examples);
        card.setPadding(dp(12), dp(12), dp(12), dp(12));
        // Side by side when there is room; stacked on phones so each example stays readable.
        boolean sideBySide = getResources().getConfiguration().screenWidthDp >= 600;
        LinearLayout choices = sideBySide ? Ui.horizontal(this) : Ui.vertical(this);
        choices.setGravity(Gravity.TOP);
        card.addView(choices, Ui.fill());
        nativeOption = option(choices, R.drawable.preview_layout_native, R.id.layout_native_preview, R.id.layout_native_option,
            R.string.notification_layout_native, NotificationLayoutSettings.NATIVE, sideBySide);
        alignedOption = option(choices, R.drawable.preview_layout_aligned, R.id.layout_aligned_preview, R.id.layout_aligned_option,
            R.string.notification_layout_aligned, NotificationLayoutSettings.ALIGNED, sideBySide);

        customStyleSection = group(parent, R.string.custom_aligned_renderer);
        customStyleSection.setId(R.id.custom_style_section);
        note(customStyleSection, R.string.custom_aligned_renderer_notice);
        LinearLayout renderers = Ui.vertical(this);
        renderers.setPadding(dp(8), dp(8), dp(8), dp(10));
        bigTextOption = renderer(renderers, R.id.custom_style_big_text, R.string.custom_style_big_text, NotificationLayoutSettings.BIG_TEXT);
        inboxOption = renderer(renderers, R.id.custom_style_inbox, R.string.custom_style_inbox, NotificationLayoutSettings.INBOX);
        remoteViewsOption = renderer(renderers, R.id.custom_style_remote_views, R.string.custom_style_remote_views, NotificationLayoutSettings.REMOTE_VIEWS);
        customStyleSection.addView(renderers, Ui.fill());
        // The heading above the group hides and shows with it.
        updateSelection();
    }

    private Ui.ChoiceRow renderer(LinearLayout group, int id, int label, String value) {
        Ui.ChoiceRow option = new Ui.ChoiceRow(this, getText(label), null, 0);
        option.setId(id);
        option.setOnClickListener(view -> {
            NotificationLayoutSettings.setCustomStyle(this, value);
            updateSelection();
        });
        LinearLayout.LayoutParams layout = Ui.fill(); layout.bottomMargin = dp(2);
        group.addView(option, layout);
        return option;
    }

    private Ui.SelectableTile option(LinearLayout choices, int preview, int previewId, int optionId, int label, String value, boolean sideBySide) {
        LinearLayout column = Ui.vertical(this);
        column.setGravity(Gravity.CENTER_HORIZONTAL);
        column.setPadding(dp(12), dp(14), dp(12), dp(14));
        TextView name = Ui.text(this, getText(label), Ui.Type.HEADLINE, INK);
        name.setPadding(dp(4), 0, dp(36), dp(12));
        column.addView(name, Ui.fill());
        ImageView image = new ImageView(this);
        image.setId(previewId);
        image.setImageResource(preview);
        image.setScaleType(ImageView.ScaleType.FIT_CENTER);
        image.setAdjustViewBounds(true);
        image.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
        column.addView(image, Ui.fill());
        Ui.SelectableTile tile = new Ui.SelectableTile(this, column, 22);
        tile.setId(optionId);
        tile.setContentDescription(getText(label));
        tile.setOnClickListener(view -> { NotificationLayoutSettings.set(this, value); updateSelection(); });
        LinearLayout.LayoutParams layout = sideBySide ? new LinearLayout.LayoutParams(0, -1, 1) : Ui.fill();
        if (choices.getChildCount() > 0) {
            if (sideBySide) layout.setMarginStart(dp(12)); else layout.topMargin = dp(12);
        }
        choices.addView(tile, layout);
        return tile;
    }

    private void updateSelection() {
        boolean aligned = NotificationLayoutSettings.aligned(this);
        nativeOption.setChecked(!aligned);
        alignedOption.setChecked(aligned);
        customStyleSection.setVisibility(aligned ? View.VISIBLE : View.GONE);
        LinearLayout parent = (LinearLayout) customStyleSection.getParent();
        View heading = parent.getChildAt(parent.indexOfChild(customStyleSection) - 1);
        heading.setVisibility(aligned ? View.VISIBLE : View.GONE);
        String renderer = NotificationLayoutSettings.customStyle(this);
        bigTextOption.setChecked(NotificationLayoutSettings.BIG_TEXT.equals(renderer));
        inboxOption.setChecked(NotificationLayoutSettings.INBOX.equals(renderer));
        remoteViewsOption.setChecked(NotificationLayoutSettings.REMOTE_VIEWS.equals(renderer));
    }
}

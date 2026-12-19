package cc.holey.linenotificationenhancer;

import android.text.SpannableString;
import android.text.Spanned;
import android.text.method.LinkMovementMethod;
import android.text.style.ClickableSpan;
import android.view.Gravity;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.TextView;

/** Explains what the app does with LINE notifications, one illustrated card per feature. */
public final class FeaturesActivity extends InformationActivity {
    @Override protected int titleResource() { return R.string.features; }
    @Override protected int introductionResource() { return R.string.features_intro; }

    @Override protected void addSections(LinearLayout parent) {
        feature(parent, R.drawable.ic_chat, R.string.feature_stacking_title, stackingBody());
        feature(parent, R.drawable.ic_notification_layout, R.string.feature_inbox_title, getText(R.string.feature_inbox_body));
        feature(parent, R.drawable.ic_open_external, R.string.feature_direct_open_title, getText(R.string.feature_direct_open_body));
        feature(parent, R.drawable.ic_notifications, R.string.feature_originals_title, getText(R.string.feature_originals_body));
        feature(parent, R.drawable.ic_tune, R.string.feature_per_chat_title, getText(R.string.feature_per_chat_body));
        feature(parent, R.drawable.ic_mode_mute, R.string.feature_quiet_preview_title, getText(R.string.feature_quiet_preview_body));
    }

    private void feature(LinearLayout parent, int icon, int title, CharSequence body) {
        LinearLayout card = Ui.horizontal(this);
        card.setGravity(Gravity.TOP);
        card.setPadding(dp(18), dp(18), dp(20), dp(20));
        card.setBackground(Ui.rounded(this, color(R.color.surface), 24));
        card.addView(Ui.badge(this, icon, ACCENT, color(R.color.accent_surface), 44));
        LinearLayout texts = Ui.vertical(this);
        texts.setPadding(dp(14), dp(2), 0, 0);
        texts.addView(Ui.heading(this, getText(title), Ui.Type.HEADLINE, INK));
        TextView description = Ui.text(this, body, Ui.Type.BODY, MUTED);
        description.setTextSize(15);
        description.setPadding(0, dp(6), 0, 0);
        if (body instanceof Spanned) {
            description.setLinkTextColor(ACCENT);
            description.setMovementMethod(LinkMovementMethod.getInstance());
        } else description.setTextIsSelectable(true);
        texts.addView(description);
        card.addView(texts, Ui.weight(1));
        LinearLayout.LayoutParams layout = Ui.fill(); layout.bottomMargin = dp(12);
        parent.addView(card, layout);
    }

    private CharSequence stackingBody() {
        String body = getString(R.string.feature_stacking_body);
        String label = getString(R.string.feature_limits_link);
        SpannableString linked = new SpannableString(body);
        int start = body.lastIndexOf(label);
        if (start >= 0) linked.setSpan(new ClickableSpan() {
            @Override public void onClick(View view) {
                StyledDialogs.info(FeaturesActivity.this, R.drawable.ic_info, R.string.feature_limits_title, R.string.feature_limits_body);
            }
        }, start, start + label.length(), Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
        return linked;
    }
}

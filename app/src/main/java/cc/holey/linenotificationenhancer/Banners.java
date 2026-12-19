package cc.holey.linenotificationenhancer;

import android.content.Context;
import android.graphics.Color;
import android.graphics.drawable.Drawable;
import android.text.Spanned;
import android.text.method.LinkMovementMethod;
import android.text.style.ClickableSpan;
import android.view.Gravity;
import android.view.View;
import android.widget.Button;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

/**
 * Inline notes for suggestions and warnings: a tinted panel with an icon and title, body text, and an
 * optional compact action.
 */
final class Banners {
    private Banners() { }

    /** Suggestion: accent colors and a lightbulb-style info icon. */
    static LinearLayout suggestion(Context context, int title) {
        return create(context, R.drawable.ic_info, Ui.color(context, R.color.accent),
            Ui.color(context, R.color.accent_surface), title);
    }

    /** Warning: amber colors and a warning icon. */
    static LinearLayout warning(Context context, int title) {
        return create(context, R.drawable.ic_warning, context.getColor(R.color.warning_text),
            context.getColor(R.color.warning_surface), title);
    }

    private static LinearLayout create(Context context, int icon, int tint, int surface, int title) {
        LinearLayout banner = Ui.vertical(context);
        banner.setPadding(Ui.dp(context, 16), Ui.dp(context, 14), Ui.dp(context, 16), Ui.dp(context, 14));
        banner.setBackground(Ui.rounded(context, surface, 20));
        banner.setTag(tint);
        LinearLayout heading = Ui.horizontal(context);
        ImageView image = Ui.icon(context, icon, tint);
        LinearLayout.LayoutParams iconLayout = Ui.size(context, 20, 20);
        iconLayout.setMarginEnd(Ui.dp(context, 10)); heading.addView(image, iconLayout);
        TextView headingText = Ui.text(context, context.getText(title), Ui.Type.LABEL, tint);
        heading.addView(headingText, Ui.weight(1));
        banner.addView(heading);
        return banner;
    }

    /** Adds body text; a link inside it (such as Learn more) becomes tappable. */
    static TextView text(LinearLayout banner, CharSequence value) {
        Context context = banner.getContext();
        TextView body = Ui.text(context, value, Ui.Type.BODY_SMALL, Ui.color(context, R.color.ink));
        body.setLinkTextColor((Integer) banner.getTag());
        if (value instanceof Spanned && ((Spanned) value).getSpans(0, value.length(), ClickableSpan.class).length > 0) {
            body.setMovementMethod(LinkMovementMethod.getInstance());
            body.setHighlightColor(Color.TRANSPARENT);
        }
        LinearLayout.LayoutParams layout = Ui.fill();
        layout.topMargin = Ui.dp(context, 6);
        layout.setMarginStart(Ui.dp(context, 30));
        banner.addView(body, layout);
        return body;
    }

    /** Adds a compact action in the banner's color, 48dp tall for an easy tap; it opens Android settings. */
    static TextView action(LinearLayout banner, int label, Runnable action) {
        Context context = banner.getContext();
        int tint = (Integer) banner.getTag();
        TextView button = Ui.text(context, context.getText(label), Ui.Type.LABEL, tint);
        Drawable external = context.getDrawable(R.drawable.ic_open_external);
        if (external != null) {
            external = external.mutate();
            external.setBounds(0, 0, Ui.dp(context, 18), Ui.dp(context, 18)); external.setTint(tint);
            button.setCompoundDrawablesRelative(null, null, external, null);
            button.setCompoundDrawablePadding(Ui.dp(context, 8));
        }
        button.setGravity(Gravity.CENTER_VERTICAL);
        button.setMinHeight(Ui.dp(context, 44));
        button.setPadding(Ui.dp(context, 14), 0, Ui.dp(context, 12), 0);
        button.setBackground(Ui.ripple(context, Ui.rounded(context, Ui.alpha(tint, .12f), 22), 22));
        button.setFocusable(true);
        Ui.announceAs(button, Button.class);
        button.setOnClickListener(view -> action.run());
        LinearLayout.LayoutParams layout = new LinearLayout.LayoutParams(-2, -2);
        layout.topMargin = Ui.dp(context, 10);
        layout.setMarginStart(Ui.dp(context, 30));
        banner.addView(button, layout);
        return button;
    }
}

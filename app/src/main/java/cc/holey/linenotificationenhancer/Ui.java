package cc.holey.linenotificationenhancer;

import android.animation.ValueAnimator;
import android.app.Activity;
import android.content.Context;
import android.content.res.ColorStateList;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.ColorFilter;
import android.graphics.Paint;
import android.graphics.PixelFormat;
import android.graphics.RectF;
import android.graphics.Typeface;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.LayerDrawable;
import android.graphics.drawable.RippleDrawable;
import android.graphics.drawable.StateListDrawable;
import android.os.Build;
import android.text.TextUtils;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.view.accessibility.AccessibilityNodeInfo;
import android.widget.Button;
import android.widget.Checkable;
import android.widget.FrameLayout;
import android.widget.ImageButton;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.Switch;
import android.widget.TextView;

/**
 * The app's design system: type scale, color access, shapes, and the small components every page is
 * built from. Pages are built in code, so this is the one place that defines how the app looks.
 */
final class Ui {
    private Ui() { }

    // ---------------------------------------------------------------- tokens

    static int dp(Context c, float value) { return Math.round(value * c.getResources().getDisplayMetrics().density); }
    static int color(Context c, int resource) { return ColorSettings.color(c, resource); }
    static int alpha(int color, float alpha) { return (Math.round(alpha * 255) << 24) | (color & 0x00ffffff); }
    static boolean wide(Context c) { return c.getResources().getConfiguration().screenWidthDp >= 600; }
    /** Animations follow Android's Remove animations setting. */
    static boolean motion() { return ValueAnimator.areAnimatorsEnabled(); }

    static final Typeface REGULAR = Typeface.create("sans-serif", Typeface.NORMAL);
    static final Typeface MEDIUM = Typeface.create("sans-serif-medium", Typeface.NORMAL);
    static final Typeface BOLD = Typeface.create("sans-serif", Typeface.BOLD);

    /** The type scale: size in sp, face, letter spacing in em, and line height multiplier. */
    enum Type {
        DISPLAY(32, 2, -0.02f, 1.1f), TITLE(22, 2, -0.01f, 1.15f), HEADLINE(17, 1, 0f, 1.2f),
        BODY(16, 0, 0f, 1.3f), BODY_SMALL(14, 0, 0f, 1.3f), LABEL(14, 1, 0.01f, 1.2f),
        CAPTION(12, 0, 0.01f, 1.25f), OVERLINE(13, 1, 0.04f, 1.2f);
        final int size, face; final float tracking, leading;
        Type(int size, int face, float tracking, float leading) {
            this.size = size; this.face = face; this.tracking = tracking; this.leading = leading;
        }
        Typeface typeface() { return face == 2 ? BOLD : face == 1 ? MEDIUM : REGULAR; }
    }

    static TextView text(Context c, CharSequence value, Type type, int color) {
        TextView view = new TextView(c);
        view.setText(value);
        style(view, type, color);
        return view;
    }

    static void style(TextView view, Type type, int color) {
        view.setTextSize(type.size);
        view.setTypeface(type.typeface());
        view.setLetterSpacing(type.tracking);
        view.setLineSpacing(0, type.leading);
        view.setTextColor(color);
    }

    static TextView heading(Context c, CharSequence value, Type type, int color) {
        TextView view = text(c, value, type, color);
        if (Build.VERSION.SDK_INT >= 28) view.setAccessibilityHeading(true);
        return view;
    }

    // ---------------------------------------------------------------- shapes and feedback

    static GradientDrawable rounded(Context c, int fill, float radius) {
        GradientDrawable shape = new GradientDrawable();
        shape.setColor(fill); shape.setCornerRadius(dp(c, radius));
        return shape;
    }

    static GradientDrawable oval(int fill) {
        GradientDrawable shape = new GradientDrawable();
        shape.setShape(GradientDrawable.OVAL); shape.setColor(fill);
        return shape;
    }

    static GradientDrawable outlined(Context c, int fill, int stroke, float strokeWidth, float radius) {
        GradientDrawable shape = rounded(c, fill, radius);
        shape.setStroke(dp(c, strokeWidth), stroke);
        return shape;
    }

    /** Press feedback tinted with the page ink, clipped to {@code radius}. */
    static RippleDrawable ripple(Context c, Drawable content, float radius) {
        return new RippleDrawable(ColorStateList.valueOf(alpha(color(c, R.color.ink), .10f)), content,
            content != null ? null : rounded(c, Color.WHITE, radius));
    }

    /** A clickable surface: fill, rounded corners, and ripple feedback. */
    static void surface(View view, int fill, float radius) {
        view.setBackground(ripple(view.getContext(), rounded(view.getContext(), fill, radius), radius));
    }

    static void pressable(View view, float radius) {
        view.setBackground(ripple(view.getContext(), null, radius));
    }

    static void announceAs(View view, Class<?> type) {
        view.setAccessibilityDelegate(new View.AccessibilityDelegate() {
            @Override public void onInitializeAccessibilityNodeInfo(View host, AccessibilityNodeInfo info) {
                super.onInitializeAccessibilityNodeInfo(host, info);
                info.setClassName(type.getName());
                if (host instanceof Checkable) {
                    info.setCheckable(true); info.setChecked(((Checkable) host).isChecked());
                }
            }
        });
    }

    // ---------------------------------------------------------------- layout atoms

    static View space(Context c, float height) {
        View space = new View(c);
        space.setLayoutParams(new LinearLayout.LayoutParams(1, dp(c, height)));
        space.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
        return space;
    }

    static void gap(LinearLayout parent, float height) { parent.addView(space(parent.getContext(), height)); }

    /** A hairline divider, inset from the start so it lines up with row text. */
    static View divider(Context c, float insetStart) {
        View line = new View(c);
        line.setBackgroundColor(color(c, R.color.divider));
        LinearLayout.LayoutParams layout = new LinearLayout.LayoutParams(-1, Math.max(1, dp(c, 1) * 3 / 4));
        layout.setMarginStart(dp(c, insetStart));
        line.setLayoutParams(layout);
        line.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
        return line;
    }

    static LinearLayout vertical(Context c) {
        LinearLayout layout = new LinearLayout(c); layout.setOrientation(LinearLayout.VERTICAL); return layout;
    }

    static LinearLayout horizontal(Context c) {
        LinearLayout layout = new LinearLayout(c); layout.setOrientation(LinearLayout.HORIZONTAL);
        layout.setGravity(Gravity.CENTER_VERTICAL); layout.setBaselineAligned(false); return layout;
    }

    /** A grouped surface for rows: rounded, clipped so row ripples follow the corners. */
    static LinearLayout group(Context c) {
        LinearLayout group = vertical(c);
        ThemePreset preset = ThemePreset.current(c);
        int fill = color(c, R.color.surface);
        if (preset == ThemePreset.TECHNOLOGY) {
            group.setBackground(outlined(c, fill, color(c, R.color.divider), 1, 14));
        } else {
            group.setBackground(rounded(c, fill, preset == ThemePreset.LOVEBIRDS ? 28 : 24));
        }
        group.setClipToOutline(true);
        return group;
    }

    static LinearLayout.LayoutParams fill() { return new LinearLayout.LayoutParams(-1, -2); }
    static LinearLayout.LayoutParams weight(float weight) { return new LinearLayout.LayoutParams(0, -2, weight); }
    static LinearLayout.LayoutParams size(Context c, float width, float height) {
        return new LinearLayout.LayoutParams(dp(c, width), dp(c, height));
    }
    static LinearLayout.LayoutParams margins(LinearLayout.LayoutParams layout, Context c, float start, float top, float end, float bottom) {
        layout.setMarginStart(dp(c, start)); layout.topMargin = dp(c, top);
        layout.setMarginEnd(dp(c, end)); layout.bottomMargin = dp(c, bottom);
        return layout;
    }

    /** A vertical column that stops growing past {@code maxWidth} and centers itself on wide screens. */
    @android.annotation.SuppressLint("ViewConstructor") // Created in code with a maximum width.
    static final class Column extends LinearLayout {
        private final int maxWidth;
        Column(Context c, float maxWidth) {
            super(c); setOrientation(VERTICAL); this.maxWidth = dp(c, maxWidth);
        }
        // The padding set by callers; the centering margin is added on top of it while measuring.
        private int baseLeft, baseRight;
        @Override protected void onMeasure(int widthSpec, int heightSpec) {
            int width = MeasureSpec.getSize(widthSpec);
            int side = Math.max(0, (width - maxWidth) / 2);
            if (getPaddingLeft() != baseLeft + side || getPaddingRight() != baseRight + side)
                super.setPadding(baseLeft + side, getPaddingTop(), baseRight + side, getPaddingBottom());
            super.onMeasure(widthSpec, heightSpec);
        }
        @Override public void setPadding(int left, int top, int right, int bottom) {
            baseLeft = left; baseRight = right;
            super.setPadding(left, top, right, bottom);
        }
    }

    // ---------------------------------------------------------------- icons and buttons

    static ImageView icon(Context c, int resource, int tint) {
        ImageView image = new ImageView(c);
        image.setImageResource(resource);
        image.setColorFilter(tint);
        image.setScaleType(ImageView.ScaleType.FIT_CENTER);
        image.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
        return image;
    }

    /** An icon inside a tinted circle, used to mark rows, tiles, and sheet headers. */
    static ImageView badge(Context c, int resource, int tint, int fill, float size) {
        ImageView image = icon(c, resource, tint);
        image.setBackground(oval(fill));
        int pad = Math.round(dp(c, size) * 0.24f);
        image.setPadding(pad, pad, pad, pad);
        image.setLayoutParams(size(c, size, size));
        return image;
    }

    /** A 48dp icon button with a round ripple; the description is also its tooltip. */
    static ImageButton iconButton(Context c, int resource, CharSequence description, int tint, Runnable action) {
        ImageButton button = new ImageButton(c);
        button.setImageResource(resource);
        button.setColorFilter(tint);
        button.setScaleType(ImageView.ScaleType.CENTER_INSIDE);
        button.setPadding(dp(c, 12), dp(c, 12), dp(c, 12), dp(c, 12));
        button.setContentDescription(description);
        button.setTooltipText(description);
        button.setBackground(new RippleDrawable(ColorStateList.valueOf(alpha(color(c, R.color.ink), .12f)), null, oval(Color.WHITE)));
        button.setOnClickListener(view -> action.run());
        button.setLayoutParams(size(c, 48, 48));
        return button;
    }

    /** A filled round icon button on a soft surface, for the app bar and floating actions. */
    static ImageButton tonalIconButton(Context c, int resource, CharSequence description, Runnable action) {
        ImageButton button = iconButton(c, resource, description, color(c, R.color.ink), action);
        button.setBackground(new RippleDrawable(ColorStateList.valueOf(alpha(color(c, R.color.ink), .12f)),
            oval(color(c, R.color.surface)), null));
        button.setPadding(dp(c, 11), dp(c, 11), dp(c, 11), dp(c, 11));
        button.setLayoutParams(size(c, 44, 44));
        return button;
    }

    enum Kind { FILLED, TONAL, OUTLINE, TEXT, DANGER, DANGER_TONAL }

    /** A pill button; icon and label are centered together. */
    static Button button(Context c, CharSequence label, int icon, Kind kind, Runnable action) {
        Button button = new Button(c);
        button.setText(label);
        button.setAllCaps(false);
        style(button, Type.LABEL, 0);
        button.setTextSize(15);
        // Labels wrap as far as they need to, so large text sizes never clip.
        button.setSingleLine(false);
        button.setGravity(Gravity.CENTER);
        button.setMinWidth(0); button.setMinimumWidth(0);
        button.setMinHeight(dp(c, 52)); button.setMinimumHeight(dp(c, 52));
        button.setPadding(dp(c, 22), dp(c, 12), dp(c, 22), dp(c, 12));
        button.setStateListAnimator(null); button.setElevation(0);
        int fill, text;
        int accent = color(c, R.color.accent), danger = color(c, R.color.danger_text);
        switch (kind) {
            case FILLED: fill = accent; text = color(c, R.color.on_accent); break;
            case TONAL: fill = color(c, R.color.accent_surface); text = ColorSettings.dark(c) ? accent : color(c, R.color.ink); break;
            case DANGER: fill = c.getColor(R.color.danger_fill); text = Color.WHITE; break;
            case DANGER_TONAL: fill = color(c, R.color.danger_surface); text = danger; break;
            case OUTLINE: fill = Color.TRANSPARENT; text = accent; break;
            default: fill = Color.TRANSPARENT; text = accent; break;
        }
        int[][] states = {{-android.R.attr.state_enabled}, {}};
        button.setTextColor(new ColorStateList(states, new int[] {color(c, R.color.disabled_text), text}));
        GradientDrawable shape = new GradientDrawable();
        shape.setCornerRadius(dp(c, 26));
        shape.setColor(new ColorStateList(states, new int[] {
            kind == Kind.TEXT || kind == Kind.OUTLINE ? Color.TRANSPARENT : color(c, R.color.disabled_surface), fill}));
        if (kind == Kind.OUTLINE) shape.setStroke(dp(c, 1), color(c, R.color.divider));
        button.setBackground(new RippleDrawable(ColorStateList.valueOf(alpha(kind == Kind.FILLED || kind == Kind.DANGER
            ? Color.WHITE : text, .18f)), shape, null));
        if (icon != 0) {
            Drawable image = c.getDrawable(icon);
            if (image != null) {
                image = image.mutate();
                image.setBounds(0, 0, dp(c, 20), dp(c, 20));
                button.setCompoundDrawablesRelative(image, null, null, null);
                button.setCompoundDrawablePadding(dp(c, 10));
                button.setCompoundDrawableTintList(button.getTextColors());
                centerContent(button);
            }
        }
        button.setOnClickListener(view -> action.run());
        return button;
    }

    /**
     * Centers a start icon and the label together by balancing the side padding. The label is measured against
     * the button's full width, not as it is currently wrapped: wide padding left by an earlier label would
     * otherwise wrap a short one and keep it wrapped.
     */
    static void centerContent(Button button) {
        int minSide = dp(button.getContext(), 20);
        button.addOnLayoutChangeListener((view, left, top, right, bottom, oldLeft, oldTop, oldRight, oldBottom) -> {
            Drawable icon = button.getCompoundDrawablesRelative()[0];
            int iconSpace = icon == null ? 0 : icon.getBounds().width() + button.getCompoundDrawablePadding();
            int available = right - left - 2 * minSide - iconSpace;
            if (available <= 0) return;
            int content = labelWidth(button, available) + iconSpace;
            int side = Math.max(minSide, (right - left - content) / 2);
            if (Math.abs(button.getPaddingStart() - side) > 1)
                button.post(() -> button.setPaddingRelative(side, button.getPaddingTop(), side, button.getPaddingBottom()));
        });
    }

    /** The width of the label's longest line when it wraps only at the available width. */
    private static int labelWidth(Button button, int available) {
        CharSequence label = button.getText();
        android.text.StaticLayout layout = android.text.StaticLayout.Builder
            .obtain(label, 0, label.length(), button.getPaint(), available)
            .setBreakStrategy(button.getBreakStrategy())
            .setHyphenationFrequency(button.getHyphenationFrequency())
            .build();
        float width = 0;
        for (int i = 0; i < layout.getLineCount(); i++) width = Math.max(width, layout.getLineWidth(i));
        // One spare pixel, so rounding never wraps a label that fits.
        return Math.min(available, (int) Math.ceil(width) + 1);
    }

    /** Changes a button's label and centers it again, even when the button's size stays the same. */
    static void setLabel(Button button, CharSequence label) {
        button.setText(label);
        button.requestLayout();
    }

    // ---------------------------------------------------------------- switches

    /** A switch with the app's own track and thumb, the same on every Android version. */
    static Switch toggle(Context c) {
        Switch control = new Switch(c);
        int accent = color(c, R.color.accent);
        int onAccent = color(c, R.color.on_accent);
        int muted = color(c, R.color.muted);
        int[][] states = {{-android.R.attr.state_enabled}, {android.R.attr.state_checked}, {}};

        GradientDrawable track = new GradientDrawable();
        track.setCornerRadius(dp(c, 16));
        track.setSize(dp(c, 56), dp(c, 32));
        track.setColor(new ColorStateList(states, new int[] {color(c, R.color.disabled_surface), accent, color(c, R.color.neutral_surface)}));
        track.setStroke(dp(c, 2), new ColorStateList(states, new int[] {color(c, R.color.disabled_surface), accent, alpha(muted, .55f)}));
        control.setTrackDrawable(track);

        StateListDrawable thumb = new StateListDrawable();
        thumb.addState(new int[] {android.R.attr.state_checked}, thumbShape(c, onAccent, 24));
        thumb.addState(new int[] {}, thumbShape(c, muted, 16));
        control.setThumbDrawable(thumb);
        control.setThumbTintList(null); control.setTrackTintList(null);
        control.setSwitchMinWidth(dp(c, 56));
        control.setShowText(false);
        control.setBackground(null);
        return control;
    }

    private static Drawable thumbShape(Context c, int fill, float diameter) {
        GradientDrawable dot = oval(fill);
        LayerDrawable layer = new LayerDrawable(new Drawable[] {dot});
        int size = dp(c, diameter);
        int width = dp(c, 28), height = dp(c, 32);
        layer.setLayerSize(0, size, size);
        layer.setLayerGravity(0, Gravity.CENTER);
        layer.setLayerInset(0, (width - size) / 2, (height - size) / 2, (width - size) / 2, (height - size) / 2);
        return layer;
    }

    // ---------------------------------------------------------------- selectable rows and controls

    /**
     * A row that can be checked, for single-choice lists. It reports itself to accessibility services as
     * a radio button and shows a check mark at the end when selected.
     */
    @android.annotation.SuppressLint("ViewConstructor") // Created in code with the label, detail and icon.
    static class ChoiceRow extends LinearLayout implements Checkable {
        private boolean checked;
        private final ImageView mark;
        final TextView title;
        ChoiceRow(Context c, CharSequence label, CharSequence detail, int icon) {
            super(c);
            setOrientation(HORIZONTAL); setGravity(Gravity.CENTER_VERTICAL);
            setMinimumHeight(dp(c, 56));
            setPadding(dp(c, 16), dp(c, 10), dp(c, 12), dp(c, 10));
            if (icon != 0) {
                ImageView image = Ui.icon(c, icon, color(c, R.color.muted));
                LinearLayout.LayoutParams layout = size(c, 22, 22); layout.setMarginEnd(dp(c, 16));
                addView(image, layout);
            }
            LinearLayout texts = vertical(c);
            title = text(c, label, Type.BODY, color(c, R.color.ink));
            texts.addView(title);
            if (detail != null && detail.length() > 0) {
                TextView secondary = text(c, detail, Type.BODY_SMALL, color(c, R.color.muted));
                secondary.setPadding(0, dp(c, 2), 0, 0);
                texts.addView(secondary);
            }
            addView(texts, weight(1));
            mark = Ui.icon(c, R.drawable.ic_check, color(c, R.color.accent));
            LinearLayout.LayoutParams markLayout = size(c, 22, 22); markLayout.setMarginStart(dp(c, 12));
            addView(mark, markLayout);
            setFocusable(true); setClickable(true);
            setContentDescription(detail == null ? label : label + ", " + detail);
            announceAs(this, android.widget.RadioButton.class);
            refresh();
        }
        @Override public void setChecked(boolean value) { checked = value; refresh(); }
        @Override public boolean isChecked() { return checked; }
        @Override public void toggle() { setChecked(!checked); }
        private void refresh() {
            mark.setVisibility(checked ? VISIBLE : INVISIBLE);
            Context c = getContext();
            setBackground(ripple(c, rounded(c, checked ? color(c, R.color.accent_surface) : Color.TRANSPARENT, 16), 16));
            title.setTypeface(checked ? MEDIUM : REGULAR);
            setSelected(checked);
        }
    }

    /**
     * A framed, checkable tile around any content (a preview image, a swatch, an icon). Selected tiles get
     * an accent outline and a check badge; it reports itself as a radio button.
     */
    @android.annotation.SuppressLint("ViewConstructor") // Created in code with the tile content and radius.
    static class SelectableTile extends FrameLayout implements Checkable {
        private boolean checked;
        private final ImageView badge;
        private final float radius;
        SelectableTile(Context c, View content, float radius) {
            super(c);
            this.radius = radius;
            addView(content, new FrameLayout.LayoutParams(-1, -2));
            badge = Ui.icon(c, R.drawable.ic_check, color(c, R.color.on_accent));
            badge.setBackground(oval(color(c, R.color.accent)));
            int pad = dp(c, 3); badge.setPadding(pad, pad, pad, pad);
            FrameLayout.LayoutParams badgeLayout = new FrameLayout.LayoutParams(dp(c, 22), dp(c, 22), Gravity.TOP | Gravity.END);
            badgeLayout.topMargin = dp(c, 8); badgeLayout.setMarginEnd(dp(c, 8));
            addView(badge, badgeLayout);
            setPadding(dp(c, 3), dp(c, 3), dp(c, 3), dp(c, 3));
            setFocusable(true); setClickable(true);
            announceAs(this, android.widget.RadioButton.class);
            refresh();
        }
        @Override public void setChecked(boolean value) { checked = value; refresh(); }
        @Override public boolean isChecked() { return checked; }
        @Override public void toggle() { setChecked(!checked); }
        private void refresh() {
            Context c = getContext();
            badge.setVisibility(checked ? VISIBLE : GONE);
            GradientDrawable frame = rounded(c, checked ? color(c, R.color.accent_surface) : color(c, R.color.surface), radius);
            frame.setStroke(dp(c, checked ? 2 : 1), checked ? color(c, R.color.accent) : color(c, R.color.divider));
            setBackground(ripple(c, frame, radius));
            setSelected(checked);
        }
    }

    /** A segmented control: equal-width options in a pill track; the selected one is raised. */
    static LinearLayout segmented(Context c, CharSequence[] labels, int[] icons, int selected,
            java.util.function.IntConsumer choose) {
        LinearLayout track = horizontal(c);
        track.setBackground(rounded(c, color(c, R.color.neutral_surface), 26));
        int pad = dp(c, 4);
        track.setPadding(pad, pad, pad, pad);
        for (int i = 0; i < labels.length; i++) {
            int index = i;
            Segment segment = new Segment(c, labels[i], icons == null ? 0 : icons[i]);
            segment.setChecked(i == selected);
            segment.setOnClickListener(view -> {
                for (int j = 0; j < track.getChildCount(); j++) ((Segment) track.getChildAt(j)).setChecked(j == index);
                choose.accept(index);
            });
            track.addView(segment, new LinearLayout.LayoutParams(0, -1, 1));
        }
        return track;
    }

    @android.annotation.SuppressLint("ViewConstructor") // Created in code with the segment label and icon.
    static final class Segment extends LinearLayout implements Checkable {
        private boolean checked;
        private final TextView label;
        private final ImageView image;
        Segment(Context c, CharSequence text, int icon) {
            super(c);
            setOrientation(VERTICAL); setGravity(Gravity.CENTER);
            setMinimumHeight(dp(c, icon != 0 ? 60 : 44));
            setPadding(dp(c, 6), dp(c, 6), dp(c, 6), dp(c, 6));
            image = icon == 0 ? null : Ui.icon(c, icon, color(c, R.color.muted));
            if (image != null) addView(image, size(c, 20, 20));
            label = text(c, text, Type.LABEL, color(c, R.color.muted));
            label.setGravity(Gravity.CENTER); label.setMaxLines(2); label.setTextSize(13);
            LinearLayout.LayoutParams labelLayout = fill(); if (image != null) labelLayout.topMargin = dp(c, 4);
            addView(label, labelLayout);
            setContentDescription(text);
            setFocusable(true); setClickable(true);
            announceAs(this, android.widget.RadioButton.class);
            refresh();
        }
        @Override public void setChecked(boolean value) { checked = value; refresh(); }
        @Override public boolean isChecked() { return checked; }
        @Override public void toggle() { setChecked(!checked); }
        private void refresh() {
            Context c = getContext();
            int ink = checked ? (ColorSettings.dark(c) ? color(c, R.color.accent) : color(c, R.color.ink)) : color(c, R.color.muted);
            label.setTextColor(ink);
            if (image != null) image.setColorFilter(checked ? color(c, R.color.accent) : color(c, R.color.muted));
            GradientDrawable fill = rounded(c, checked ? color(c, R.color.surface) : Color.TRANSPARENT, 22);
            setBackground(ripple(c, fill, 22));
            setElevation(checked ? dp(c, 1) : 0);
            setSelected(checked);
        }
    }

    /** A rounded filter chip with an optional count. */
    @android.annotation.SuppressLint("ViewConstructor") // Created in code with the filter label.
    static final class Chip extends LinearLayout implements Checkable {
        private boolean checked;
        private final TextView label;
        Chip(Context c, CharSequence text) {
            super(c);
            setGravity(Gravity.CENTER_VERTICAL);
            setMinimumHeight(dp(c, 36));
            setPadding(dp(c, 14), 0, dp(c, 14), 0);
            label = Ui.text(c, text, Type.LABEL, color(c, R.color.ink));
            label.setSingleLine(true);
            addView(label);
            setFocusable(true); setClickable(true);
            announceAs(this, android.widget.RadioButton.class);
            refresh();
        }
        void setText(CharSequence text) { label.setText(text); setContentDescription(text); }
        @Override public void setChecked(boolean value) { checked = value; refresh(); }
        @Override public boolean isChecked() { return checked; }
        @Override public void toggle() { setChecked(!checked); }
        private void refresh() {
            Context c = getContext();
            label.setTextColor(checked ? color(c, R.color.on_accent) : color(c, R.color.ink));
            GradientDrawable shape = rounded(c, checked ? color(c, R.color.accent) : color(c, R.color.surface), 18);
            if (!checked) shape.setStroke(dp(c, 1), color(c, R.color.divider));
            setBackground(ripple(c, shape, 18));
            setSelected(checked);
        }
    }

    // ---------------------------------------------------------------- avatars

    private static final int[] AVATAR_LIGHT = {0xffffdad3, 0xffffe2b8, 0xffddefc6, 0xffc9ebdd, 0xffcde6f5, 0xffd9deff, 0xffebd9fa, 0xfff8d7e6};
    private static final int[] AVATAR_LIGHT_INK = {0xff8a2e1d, 0xff7a4b00, 0xff3f5f12, 0xff0d5b43, 0xff14506f, 0xff2f3f8f, 0xff5e2c80, 0xff80244f};
    private static final int[] AVATAR_DARK = {0xff5a2a21, 0xff533a12, 0xff34451d, 0xff17463a, 0xff173c52, 0xff2a3366, 0xff452b5a, 0xff5a2340};
    private static final int[] AVATAR_DARK_INK = {0xffffd2c8, 0xffffddae, 0xffd8edbc, 0xffbfe9d6, 0xffc2e2f4, 0xffd5dbff, 0xffead5fa, 0xfff8d0e2};

    static int hue(String key) { return Math.floorMod(key == null ? 0 : key.hashCode() * 31 + 7, AVATAR_LIGHT.length); }
    static int avatarFill(Context c, String key) { return (ColorSettings.dark(c) ? AVATAR_DARK : AVATAR_LIGHT)[hue(key)]; }
    /** A readable name color derived from {@code key}, for sender names in group chats. */
    static int nameColor(Context c, String key) { return (ColorSettings.dark(c) ? AVATAR_DARK_INK : AVATAR_LIGHT_INK)[hue(key)]; }

    /** The first visible character of a name, as one grapheme so emoji and CJK stay whole. */
    static String initial(String name) {
        String value = name == null ? "" : name.trim();
        if (value.isEmpty()) return "?";
        java.text.BreakIterator characters = java.text.BreakIterator.getCharacterInstance();
        characters.setText(value);
        int end = characters.next();
        return value.substring(0, end == java.text.BreakIterator.DONE ? 1 : end).toUpperCase(java.util.Locale.getDefault());
    }

    /** A round avatar: the conversation's LINE avatar when Android provided one, otherwise a colored monogram. */
    static ImageView avatar(Context c, String id, String title, float size) {
        return avatar(c, id, id, title, size);
    }

    /** A group member's avatar: their LINE picture when kept, otherwise their colored initial. */
    static ImageView memberAvatar(Context c, String conversation, String name, float size) {
        return avatar(c, conversation == null ? null : AvatarStore.sender(conversation, name), null, name, size);
    }

    /** Shows the picture kept under {@code picture}, or a monogram colored by {@code id}, or by {@code title} when null. */
    private static ImageView avatar(Context c, String picture, String id, String title, float size) {
        ImageView avatar = new ImageView(c);
        avatar.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
        avatar.setLayoutParams(size(c, size, size));
        android.graphics.Bitmap bitmap = AvatarStore.bitmap(c, picture);
        Drawable image = bitmap == null ? null : new android.graphics.drawable.BitmapDrawable(c.getResources(), bitmap);
        if (image != null) {
            avatar.setImageDrawable(image);
            avatar.setScaleType(ImageView.ScaleType.CENTER_CROP);
            avatar.setBackground(oval(color(c, R.color.neutral_surface)));
            avatar.setClipToOutline(true);
        } else {
            avatar.setImageDrawable(new Monogram(initial(title), avatarFill(c, id == null ? title : id),
                nameColor(c, id == null ? title : id)));
        }
        return avatar;
    }

    /** The conversation's colored initial as a round bitmap icon, matching its avatar in the conversation list. */
    static android.graphics.drawable.Icon monogramIcon(Context c, String id, String title) {
        int size = 192;
        android.graphics.Bitmap bitmap = android.graphics.Bitmap.createBitmap(size, size, android.graphics.Bitmap.Config.ARGB_8888);
        String key = id == null ? title : id;
        Monogram monogram = new Monogram(initial(title), avatarFill(c, key), nameColor(c, key));
        monogram.setBounds(0, 0, size, size);
        monogram.draw(new Canvas(bitmap));
        return android.graphics.drawable.Icon.createWithBitmap(bitmap);
    }

    /** A filled circle with one centered character. */
    static final class Monogram extends Drawable {
        private final Paint fill = new Paint(Paint.ANTI_ALIAS_FLAG), ink = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final String letter;
        Monogram(String letter, int background, int foreground) {
            this.letter = letter;
            fill.setColor(background);
            ink.setColor(foreground); ink.setTypeface(MEDIUM); ink.setTextAlign(Paint.Align.CENTER);
        }
        @Override public void draw(Canvas canvas) {
            android.graphics.Rect bounds = getBounds();
            float radius = Math.min(bounds.width(), bounds.height()) / 2f;
            canvas.drawCircle(bounds.exactCenterX(), bounds.exactCenterY(), radius, fill);
            ink.setTextSize(radius * 0.9f);
            Paint.FontMetrics metrics = ink.getFontMetrics();
            canvas.drawText(letter, bounds.exactCenterX(), bounds.exactCenterY() - (metrics.ascent + metrics.descent) / 2, ink);
        }
        @Override public void setAlpha(int alpha) { fill.setAlpha(alpha); ink.setAlpha(alpha); }
        @Override public void setColorFilter(ColorFilter filter) { fill.setColorFilter(filter); ink.setColorFilter(filter); }
        @Override public int getOpacity() { return PixelFormat.TRANSLUCENT; }
    }

    // ---------------------------------------------------------------- living status marks

    /** A status dot; while {@code live}, a soft ring keeps expanding from it, like a radio signal. */
    @android.annotation.SuppressLint("ViewConstructor") // Created in code with the current tint and listener state.
    static final class Pulse extends View {
        private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private int tint;
        private boolean live;
        private float phase;
        private ValueAnimator animator;
        Pulse(Context c, int tint, boolean live) {
            super(c); this.tint = tint; this.live = live;
            setImportantForAccessibility(IMPORTANT_FOR_ACCESSIBILITY_NO);
        }
        void set(int tint, boolean live) {
            this.tint = tint;
            if (this.live != live) { this.live = live; stop(); if (isAttachedToWindow()) start(); }
            invalidate();
        }
        @Override protected void onAttachedToWindow() { super.onAttachedToWindow(); start(); }
        @Override protected void onDetachedFromWindow() { stop(); super.onDetachedFromWindow(); }
        private void start() {
            if (!live || !motion() || animator != null) return;
            animator = ValueAnimator.ofFloat(0f, 1f);
            animator.setDuration(1800); animator.setRepeatCount(ValueAnimator.INFINITE);
            animator.addUpdateListener(update -> { phase = (float) update.getAnimatedValue(); invalidate(); });
            animator.start();
        }
        private void stop() { if (animator != null) { animator.cancel(); animator = null; } phase = 0; }
        @Override protected void onDraw(Canvas canvas) {
            float cx = getWidth() / 2f, cy = getHeight() / 2f;
            float dot = Math.min(getWidth(), getHeight()) / 6f;
            if (live && animator != null) {
                paint.setColor(alpha(tint, 0.35f * (1 - phase)));
                canvas.drawCircle(cx, cy, dot + (Math.min(cx, cy) - dot) * phase, paint);
            }
            paint.setColor(live ? alpha(tint, .22f) : alpha(tint, .14f));
            canvas.drawCircle(cx, cy, dot * 1.9f, paint);
            paint.setColor(tint);
            canvas.drawCircle(cx, cy, dot, paint);
        }
    }

    /** A progress ring with the completed count in the middle. */
    @android.annotation.SuppressLint("ViewConstructor") // Created in code with the progress counts and tint.
    static final class Ring extends View {
        private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG), label = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final int done, total, tint, track;
        private final RectF area = new RectF();
        private float shown;
        Ring(Context c, int done, int total, int tint) {
            super(c); this.done = done; this.total = total; this.tint = tint;
            this.track = alpha(color(c, R.color.ink), .10f);
            paint.setStyle(Paint.Style.STROKE); paint.setStrokeCap(Paint.Cap.ROUND);
            label.setTextAlign(Paint.Align.CENTER); label.setTypeface(BOLD); label.setColor(color(c, R.color.ink));
            shown = motion() ? 0 : 1;
            setImportantForAccessibility(IMPORTANT_FOR_ACCESSIBILITY_NO);
        }
        @Override protected void onAttachedToWindow() {
            super.onAttachedToWindow();
            if (shown < 1) {
                ValueAnimator grow = ValueAnimator.ofFloat(0f, 1f);
                grow.setDuration(700); grow.setStartDelay(120);
                grow.setInterpolator(new android.view.animation.DecelerateInterpolator(2f));
                grow.addUpdateListener(update -> { shown = (float) update.getAnimatedValue(); invalidate(); });
                grow.start();
            }
        }
        @Override protected void onDraw(Canvas canvas) {
            float stroke = getWidth() * 0.09f;
            paint.setStrokeWidth(stroke);
            area.set(stroke, stroke, getWidth() - stroke, getHeight() - stroke);
            paint.setColor(track); canvas.drawArc(area, 0, 360, false, paint);
            paint.setColor(tint);
            float sweep = total == 0 ? 0 : 360f * done / total * shown;
            if (sweep > 0) canvas.drawArc(area, -90, sweep, false, paint);
            label.setTextSize(getHeight() * 0.3f);
            Paint.FontMetrics metrics = label.getFontMetrics();
            canvas.drawText(done + "/" + total, getWidth() / 2f, getHeight() / 2f - (metrics.ascent + metrics.descent) / 2, label);
        }
    }

    /**
     * Floating message bubbles: the app's illustration for empty and waiting states, drawn in the accent
     * colors so it follows every theme. The bubbles drift gently unless animations are off.
     */
    static final class Bubbles extends View {
        private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final RectF shape = new RectF();
        private final int accent, container, surface, line;
        private float phase;
        private ValueAnimator animator;
        Bubbles(Context c) {
            super(c);
            accent = color(c, R.color.accent); container = color(c, R.color.accent_surface);
            surface = color(c, R.color.surface); line = alpha(color(c, R.color.muted), .35f);
            setImportantForAccessibility(IMPORTANT_FOR_ACCESSIBILITY_NO);
        }
        @Override protected void onAttachedToWindow() {
            super.onAttachedToWindow();
            if (!motion()) return;
            animator = ValueAnimator.ofFloat(0f, (float) (Math.PI * 2));
            animator.setDuration(5200); animator.setRepeatCount(ValueAnimator.INFINITE);
            animator.setInterpolator(new android.view.animation.LinearInterpolator());
            animator.addUpdateListener(update -> { phase = (float) update.getAnimatedValue(); invalidate(); });
            animator.start();
        }
        @Override protected void onDetachedFromWindow() { if (animator != null) animator.cancel(); animator = null; super.onDetachedFromWindow(); }
        @Override protected void onDraw(Canvas canvas) {
            float w = getWidth(), h = getHeight(), u = Math.min(w / 10f, h / 7f);
            float cx = w / 2f, cy = h / 2f;
            paint.setColor(container);
            canvas.drawCircle(cx, cy, u * 3.3f, paint);
            bubble(canvas, cx - u * 4.2f, cy - u * 2.4f + drift(0), u * 4.6f, u * 1.9f, surface, true, 3);
            bubble(canvas, cx - u * 0.6f, cy - u * 0.2f + drift(2.1f), u * 4.8f, u * 1.9f, accent, false, 2);
            bubble(canvas, cx - u * 3.4f, cy + u * 2.0f + drift(4.2f), u * 3.4f, u * 1.6f, surface, true, 1);
        }
        private float drift(float offset) { return (float) Math.sin(phase + offset) * Math.min(getWidth(), getHeight()) * 0.015f; }
        private void bubble(Canvas canvas, float x, float y, float width, float height, int fill, boolean lines, int count) {
            paint.setColor(fill);
            float r = height / 2f;
            shape.set(x, y, x + width, y + height);
            canvas.drawRoundRect(shape, r, r, paint);
            if (fill == surface) {
                paint.setColor(alpha(Color.BLACK, .05f));
                paint.setStyle(Paint.Style.STROKE); paint.setStrokeWidth(height * .04f);
                canvas.drawRoundRect(shape, r, r, paint);
                paint.setStyle(Paint.Style.FILL);
            }
            paint.setColor(lines ? line : alpha(Color.WHITE, .85f));
            float dot = height * 0.13f;
            for (int i = 0; i < count; i++) {
                float px = x + r + i * dot * 3.2f;
                canvas.drawCircle(px, y + height / 2f, dot, paint);
            }
        }
    }

    // ---------------------------------------------------------------- window

    /** Draws pages behind the status and navigation bars; pages pad themselves with {@link #insets}. */
    @SuppressWarnings("deprecation")
    static void edgeToEdge(Activity activity) {
        android.view.Window window = activity.getWindow();
        if (Build.VERSION.SDK_INT >= 30) window.setDecorFitsSystemWindows(false);
        else {
            int flags = View.SYSTEM_UI_FLAG_LAYOUT_STABLE | View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN;
            if (Build.VERSION.SDK_INT >= 27) flags |= View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION;
            View decor = window.getDecorView();
            decor.setSystemUiVisibility(decor.getSystemUiVisibility() | flags);
        }
        if (Build.VERSION.SDK_INT < 27) window.setNavigationBarColor(Color.BLACK);
    }

    interface Insets { void apply(int left, int top, int right, int bottom); }

    /** Calls {@code apply} with the system bar, cutout, and keyboard insets whenever they change. */
    @SuppressWarnings("deprecation")
    static void insets(View view, Insets apply) {
        view.setOnApplyWindowInsetsListener((target, insets) -> {
            int left = insets.getSystemWindowInsetLeft(), top = insets.getSystemWindowInsetTop();
            int right = insets.getSystemWindowInsetRight(), bottom = insets.getSystemWindowInsetBottom();
            if (Build.VERSION.SDK_INT >= 28 && insets.getDisplayCutout() != null) {
                left = Math.max(left, insets.getDisplayCutout().getSafeInsetLeft());
                right = Math.max(right, insets.getDisplayCutout().getSafeInsetRight());
            }
            apply.apply(left, top, right, bottom);
            return insets;
        });
        view.requestApplyInsets();
    }

    /** Fades and lifts {@code view} into place, once, when a page first appears. */
    static void enter(View view, int order) {
        if (!motion()) return;
        view.setAlpha(0f);
        view.setTranslationY(dp(view.getContext(), 14));
        view.animate().alpha(1f).translationY(0f).setStartDelay(40L * Math.min(order, 8)).setDuration(320)
            .setInterpolator(new android.view.animation.PathInterpolator(.2f, .8f, .2f, 1f)).start();
    }

    static void ellipsize(TextView view, int lines) {
        view.setMaxLines(lines); view.setEllipsize(TextUtils.TruncateAt.END);
    }
}

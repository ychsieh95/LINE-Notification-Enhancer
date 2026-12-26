package cc.holey.linenotificationenhancer;

import android.animation.ValueAnimator;
import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;
import android.view.View;

/**
 * Small phone sketches for the Conversation list settings, drawn in the current theme and accent: the two
 * view types as still pictures, and the three ways a card moves while the quick mode menu is open as short
 * looping animations. With Android's Remove animations on, each motion shows its open state instead.
 */
final class ListSketches {
    private ListSketches() { }

    /** Shared frame and colors. */
    private abstract static class Phone extends View {
        final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
        final RectF box = new RectF();
        private final RectF frame = new RectF();
        private final Path clip = new Path();
        final int page, surface, ink, muted, accent, accentSurface, outline;

        Phone(Context c) {
            super(c);
            page = Ui.color(c, R.color.page_background); surface = Ui.color(c, R.color.surface);
            ink = Ui.color(c, R.color.ink); muted = Ui.color(c, R.color.muted);
            accent = Ui.color(c, R.color.accent); accentSurface = Ui.color(c, R.color.accent_surface);
            outline = Ui.alpha(0xff808080, .35f);
            // The tile around the sketch carries the description.
            setImportantForAccessibility(IMPORTANT_FOR_ACCESSIBILITY_NO);
        }

        @Override protected final void onDraw(Canvas canvas) {
            float w = getWidth(), h = getHeight(), r = w * 0.16f;
            frame.set(1, 1, w - 1, h - 1);
            clip.reset(); clip.addRoundRect(frame, r, r, Path.Direction.CW);
            int save = canvas.save();
            canvas.clipPath(clip);
            paint.setStyle(Paint.Style.FILL);
            paint.setColor(page);
            canvas.drawRect(0, 0, w, h, paint);
            content(canvas, w, h);
            canvas.restoreToCount(save);
            paint.setStyle(Paint.Style.STROKE); paint.setStrokeWidth(Ui.dp(getContext(), 1));
            paint.setColor(outline);
            canvas.drawRoundRect(frame, r, r, paint);
            paint.setStyle(Paint.Style.FILL);
        }

        abstract void content(Canvas canvas, float w, float h);

        /** The page title, {@code shift} pixels up when the page has scrolled. */
        void title(Canvas canvas, float w, float h, float shift) {
            paint.setColor(ink);
            bar(canvas, w * 0.12f, h * 0.07f - shift, w * 0.55f, h * 0.045f);
        }

        /** A rounded bar standing in for a line of text. */
        void bar(Canvas canvas, float left, float top, float width, float height) {
            box.set(left, top, left + width, top + height);
            canvas.drawRoundRect(box, height / 2, height / 2, paint);
        }

        /** One conversation row: avatar, name, message, and a mode mark or chip. */
        void row(Canvas canvas, float left, float top, float width, float height, boolean detailed) {
            float avatar = height * (detailed ? 0.56f : 0.6f);
            paint.setColor(Ui.alpha(accent, .45f));
            canvas.drawCircle(left + width * 0.08f + avatar / 2, top + height / 2, avatar / 2, paint);
            float text = left + width * 0.08f + avatar + width * 0.07f;
            float line = height * (detailed ? 0.12f : 0.15f);
            paint.setColor(ink);
            bar(canvas, text, top + height * (detailed ? 0.18f : 0.24f), width * 0.36f, line);
            paint.setColor(Ui.alpha(muted, .7f));
            bar(canvas, text, top + height * (detailed ? 0.42f : 0.56f), width * 0.48f, line * 0.85f);
            if (detailed) {
                bar(canvas, text, top + height * 0.62f, width * 0.34f, line * 0.85f);
                paint.setColor(accentSurface);
                bar(canvas, left + width * 0.72f, top + height * 0.18f, width * 0.2f, line * 1.2f);
            } else {
                paint.setColor(accent);
                float mark = line * 1.1f;
                box.set(left + width * 0.82f, top + height * 0.22f, left + width * 0.82f + mark, top + height * 0.22f + mark);
                canvas.drawRoundRect(box, mark * 0.25f, mark * 0.25f, paint);
            }
        }
    }

    /** The conversation list in Compact (shorter rows, more of them) or Detailed (taller rows with a chip). */
    @android.annotation.SuppressLint("ViewConstructor") // Created in code with the conversation layout choice.
    static final class ViewType extends Phone {
        private final boolean detailed;
        ViewType(Context c, boolean detailed) { super(c); this.detailed = detailed; }

        @Override void content(Canvas canvas, float w, float h) {
            title(canvas, w, h, 0);
            float left = w * 0.08f, width = w * 0.84f, top = h * 0.17f;
            int rows = detailed ? 4 : 6;
            float rowHeight = detailed ? h * 0.19f : h * 0.125f;
            paint.setColor(surface);
            box.set(left, top, left + width, h + w * 0.1f);
            canvas.drawRoundRect(box, w * 0.08f, w * 0.08f, paint);
            for (int i = 0; i < rows; i++) {
                float y = top + i * rowHeight;
                if (i > 0) {
                    paint.setColor(Ui.alpha(muted, .18f));
                    canvas.drawRect(left + width * 0.3f, y, left + width, y + Math.max(1, h * 0.004f), paint);
                }
                row(canvas, left, y, width, rowHeight, detailed);
            }
        }
    }

    /**
     * The quick mode menu opening over the lowest card: the card floats above the menu, the list scrolls it
     * up, or the card stays under the menu while the menu names it. Loops while the sketch is on screen.
     */
    @android.annotation.SuppressLint("ViewConstructor") // Created in code with the motion setting.
    static final class Motion extends Phone {
        private final String motion;
        private final int scrim;
        private ValueAnimator loop;
        private float time = 0.5f;

        Motion(Context c, String motion) {
            super(c);
            this.motion = ModeMenuMotions.validOrDefault(motion);
            scrim = Ui.color(c, R.color.scrim);
        }

        @Override protected void onAttachedToWindow() {
            super.onAttachedToWindow();
            if (!Ui.motion()) { time = 0.5f; return; }
            loop = ValueAnimator.ofFloat(0f, 1f);
            loop.setDuration(3600);
            loop.setRepeatCount(ValueAnimator.INFINITE);
            loop.setInterpolator(new android.view.animation.LinearInterpolator());
            loop.addUpdateListener(animation -> { time = (float) animation.getAnimatedValue(); invalidate(); });
            loop.start();
        }

        @Override protected void onDetachedFromWindow() {
            if (loop != null) { loop.cancel(); loop = null; }
            super.onDetachedFromWindow();
        }

        /** How far the menu is open: closed, opening, open, closing, closed. */
        private float openness() {
            float t = time;
            if (t < 0.14f || t >= 0.92f) return 0f;
            if (t < 0.32f) return ease((t - 0.14f) / 0.18f);
            if (t < 0.74f) return 1f;
            return 1f - ease((t - 0.74f) / 0.18f);
        }

        private static float ease(float x) { return x * x * (3 - 2 * x); }

        @Override void content(Canvas canvas, float w, float h) {
            float open = openness();
            float left = w * 0.08f, width = w * 0.84f, listTop = h * 0.15f;
            float rowHeight = h * 0.125f, step = rowHeight + h * 0.02f;
            int rows = 6, cardIndex = 4;
            float sheetHeight = h * 0.42f, sheetTop = h - sheetHeight * open;
            float cardTop = listTop + cardIndex * step;
            float target = h - sheetHeight - h * 0.03f - rowHeight;
            float scroll = ModeMenuMotions.SCROLL.equals(motion) ? (cardTop - target) * open : 0f;
            float cardShift = ModeMenuMotions.FLOAT.equals(motion) ? (target - cardTop) * open : 0f;

            // The page, scrolled for Scroll: the title moves up with the list, as on Conversations.
            title(canvas, w, h, scroll);
            int save = canvas.save();
            for (int i = 0; i < rows; i++) {
                if (i == cardIndex) continue;
                float y = listTop + i * step - scroll;
                paint.setColor(surface);
                box.set(left, y, left + width, y + rowHeight);
                canvas.drawRoundRect(box, w * 0.06f, w * 0.06f, paint);
                row(canvas, left, y, width, rowHeight, false);
            }
            canvas.restoreToCount(save);

            // The scrim dims everything but the lifted card and the menu.
            paint.setColor(Ui.alpha(scrim, Math.min(1f, (scrim >>> 24) / 255f) * open));
            canvas.drawRect(0, 0, w, h, paint);

            // The lifted card, slightly enlarged with a soft shadow while the menu is open.
            float y = cardTop - scroll + cardShift;
            float grow = 1f + 0.04f * open, cx = left + width / 2, cy = y + rowHeight / 2;
            save = canvas.save();
            canvas.scale(grow, grow, cx, cy);
            paint.setColor(Ui.alpha(0xff000000, 0.14f * open));
            box.set(left, y + h * 0.012f, left + width, y + rowHeight + h * 0.012f);
            canvas.drawRoundRect(box, w * 0.06f, w * 0.06f, paint);
            paint.setColor(surface);
            box.set(left, y, left + width, y + rowHeight);
            canvas.drawRoundRect(box, w * 0.06f, w * 0.06f, paint);
            row(canvas, left, y, width, rowHeight, false);
            canvas.restoreToCount(save);

            if (open <= 0f) return;
            // The menu: handle, the conversation's name for Stay, and three choices with the first selected.
            paint.setColor(surface);
            box.set(0, sheetTop, w, h + w * 0.2f);
            canvas.drawRoundRect(box, w * 0.14f, w * 0.14f, paint);
            paint.setColor(Ui.alpha(muted, .45f));
            bar(canvas, w * 0.42f, sheetTop + h * 0.02f, w * 0.16f, h * 0.012f);
            float y2 = sheetTop + h * 0.055f;
            paint.setColor(ink);
            bar(canvas, w * 0.12f, y2, w * 0.4f, h * 0.03f);
            y2 += h * 0.05f;
            if (ModeMenuMotions.STAY.equals(motion)) {
                paint.setColor(accent);
                bar(canvas, w * 0.12f, y2, w * 0.5f, h * 0.024f);
                y2 += h * 0.045f;
            }
            for (int i = 0; i < 3; i++) {
                if (i == 0) {
                    paint.setColor(accentSurface);
                    box.set(w * 0.06f, y2 - h * 0.012f, w * 0.94f, y2 + h * 0.05f);
                    canvas.drawRoundRect(box, h * 0.02f, h * 0.02f, paint);
                }
                paint.setColor(Ui.alpha(muted, .8f));
                canvas.drawCircle(w * 0.16f, y2 + h * 0.019f, h * 0.014f, paint);
                paint.setColor(ink);
                bar(canvas, w * 0.25f, y2 + h * 0.008f, w * (i == 0 ? 0.5f : 0.4f), h * 0.022f);
                y2 += h * 0.07f;
            }
        }
    }
}

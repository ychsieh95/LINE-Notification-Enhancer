package cc.holey.linenotificationenhancer;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;
import android.graphics.Typeface;
import android.os.SystemClock;
import android.view.View;

/**
 * A thank-you from the About lovebirds after a contribution completes. A little stage opens in the Support
 * development card; 財比 and 荳比 fly in from either side and land on a branch, bow together and say "Thank you!",
 * bounce three times with rising hearts, then turn and fly off together to the upper right, and the stage folds
 * away. The whole moment takes 6.6 seconds. With animations turned off, it is a still picture instead: both birds
 * smiling on the branch with the speech bubble and a heart, which stays.
 *
 * <p>The scene is 280 model units wide, centered, with the birds' feet on y = {@link #FEET}, as in the preview the
 * choreography was designed in. Times are milliseconds from when the page next has the window's focus, so a moment
 * started while Google Play's checkout still covers the page plays in full once the page shows again.
 */
final class LovebirdsThanksView extends View {
    /** The stage height and the space above it, in model units. */
    private static final float HEIGHT = 190, MARGIN = 8, ORIGIN = 3, FEET = 148;
    private static final long LENGTH = 6600;
    private static final long[] HEARTS = { 2900, 3300, 3700 };

    private final Lovebird[] models = { Lovebird.CAIBI, Lovebird.DOUBI };
    private final Lovebird.Pose pose = new Lovebird.Pose();
    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint text = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Path heart = new Path(), tail = new Path();
    private final RectF box = new RectF();
    private final String thanks;
    private final boolean motion = Ui.motion();
    /** When the moment began, 0 while it waits for the page to show, or -1 while nothing plays. */
    private long start = -1;
    private final Runnable tick = this::tick;
    private boolean still;
    private float x, y, dir;

    LovebirdsThanksView(Context c) {
        super(c);
        thanks = c.getString(R.string.support_lovebirds_thanks);
        LovebirdsView.heart(heart);
        text.setTypeface(Typeface.DEFAULT_BOLD);
        text.setTextAlign(Paint.Align.CENTER);
        setContentDescription(c.getString(R.string.support_lovebirds_description));
        setVisibility(GONE);
    }

    /** Plays the thank-you from the start, or shows the still picture when animations are off. */
    void play() {
        still = !motion;
        start = still ? -1 : 0;
        setVisibility(VISIBLE);
        requestLayout();
        invalidate();
        removeCallbacks(tick);
        if (!still) postOnAnimation(tick);
    }

    /** Each frame: start the clock once the page shows, grow or fold the stage, and end after 6.6 seconds. */
    private void tick() {
        if (start < 0) return;
        if (start == 0 && hasWindowFocus()) start = SystemClock.uptimeMillis();
        long t = elapsed();
        if (t >= LENGTH) {
            start = -1;
            setVisibility(GONE);
            return;
        }
        if (t <= 450 || t >= 6100) requestLayout();
        invalidate();
        postOnAnimation(tick);
    }

    private float scale() { return Math.min(getWidth(), Ui.dp(getContext(), 340)) / 280f; }

    /** The time since the moment began: 0 until the page shows, and {@link #LENGTH} once it is over. */
    private long elapsed() {
        if (start == 0) return 0;
        return start < 0 ? LENGTH : Math.min(LENGTH, SystemClock.uptimeMillis() - start);
    }

    /** How open the stage is, from 0 to 1: it opens over the first 450 ms and folds over the last 500. */
    private float open(long t) {
        if (still) return 1;
        return LovebirdsView.ease(t / 450f) * (1 - LovebirdsView.ease((t - 6100) / 500f));
    }

    @Override protected void onMeasure(int widthSpec, int heightSpec) {
        int width = MeasureSpec.getSize(widthSpec);
        float s = Math.min(width, Ui.dp(getContext(), 340)) / 280f;
        long t = still ? 0 : elapsed();
        setMeasuredDimension(width, Math.round((HEIGHT + MARGIN) * s * open(t)));
    }

    @Override protected void onDetachedFromWindow() {
        // Leaving the page ends the moment; the thank-you banner stays.
        removeCallbacks(tick);
        if (!still) { start = -1; setVisibility(GONE); }
        super.onDetachedFromWindow();
    }

    @Override protected void onDraw(Canvas canvas) {
        if (start < 0 && !still) return;
        long t = still ? 0 : elapsed();
        float s = scale(), open = open(t);
        canvas.save();
        canvas.clipRect(0, 0, getWidth(), getHeight());
        canvas.translate((getWidth() - 280 * s) / 2f, (MARGIN * open + ORIGIN) * s);

        float branch = still ? 1 : LovebirdsView.ease(t / 450f) * (1 - LovebirdsView.ease((t - 6000) / 400f));
        if (branch > 0) {
            int layer = canvas.saveLayerAlpha(-20 * s, 0, 300 * s, HEIGHT * s, Math.round(branch * 255));
            LovebirdsView.drawPerch(canvas, paint, box, 140 * s, FEET * s, s);
            canvas.restoreToCount(layer);
        }
        if (still || t >= 450 && t < 6000) for (int i = 0; i < 2; i++) drawBird(canvas, i, t, s);
        drawBubble(canvas, still ? 1 : LovebirdsView.ease((t - 1850) / 250f) * (1 - LovebirdsView.ease((t - 4050) / 300f)), s);

        if (still) LovebirdsView.drawHeart(canvas, paint, heart, 140 * s, 65 * s, 16 * s, 1);
        else {
            for (int j = 0; j < HEARTS.length; j++) {
                float u = (t - HEARTS[j]) / 1400f;
                if (u < 0 || u >= 1) continue;
                LovebirdsView.drawHeart(canvas, paint, heart, (140 + 27 * (j - 1) + 3 * (float) Math.sin(6 * u)) * s,
                    (80 - 20 * u) * s, 11 * (.6f + .4f * Math.min(1, 4 * u)) * s, 1 - u * u);
            }
            // A last heart left behind as they fly off.
            if (t >= 5350 && t < 6350) {
                float u = (t - 5350) / 1000f;
                LovebirdsView.drawHeart(canvas, paint, heart, 140 * s, (99 - 12 * u) * s, 12 * s,
                    (float) Math.sin(Math.PI * u));
            }
        }
        canvas.restore();
    }

    private void drawBird(Canvas canvas, int i, long t, float s) {
        pose(i, t);
        int save = canvas.save();
        canvas.translate(x * s, y * s);
        canvas.scale(dir * s, s);
        canvas.translate(-56, -Lovebird.PERCH);
        models[i].draw(canvas, pose);
        canvas.restoreToCount(save);
    }

    /** A rounded speech bubble over the birds, pointing down between them. */
    private void drawBubble(Canvas canvas, float alpha, float s) {
        if (alpha <= 0) return;
        text.setTextSize(13 * s);
        float width = Math.max(100 * s, text.measureText(thanks) + 28 * s);
        int surface = Ui.color(getContext(), R.color.accent_surface), ink = Ui.color(getContext(), R.color.accent);
        paint.setColor(Ui.alpha(surface, alpha * android.graphics.Color.alpha(surface) / 255f));
        box.set(140 * s - width / 2, 5 * s, 140 * s + width / 2, 36 * s);
        canvas.drawRoundRect(box, 15 * s, 15 * s, paint);
        tail.reset();
        tail.moveTo(133 * s, 34 * s);
        tail.lineTo(140 * s, 42 * s);
        tail.lineTo(147 * s, 34 * s);
        tail.close();
        canvas.drawPath(tail, paint);
        text.setColor(Ui.alpha(ink, alpha));
        Paint.FontMetrics metrics = text.getFontMetrics();
        canvas.drawText(thanks, 140 * s, 20.5f * s - (metrics.ascent + metrics.descent) / 2, text);
    }

    /** Where bird {@code i} (0 for 財比, 1 for 荳比) is at time {@code t}, its facing, and its pose. */
    private void pose(int i, long t) {
        x = 82 + 116 * i;
        y = FEET;
        dir = i == 0 ? 1 : -1;
        Lovebird.Pose p = pose;
        p.headTilt = p.blink = p.wingLift = p.hop = p.lean = p.shift = p.gape = p.smile = p.sleep = p.startle = 0;
        if (still) {
            p.breath = 0; p.headTilt = 6; p.lean = 4; p.smile = 1;
            return;
        }
        p.breath = .5f + .5f * (float) Math.sin((t + 900 * i) / 520.0);
        float b = (t - (i == 0 ? 1250 : 1470)) / 160f;
        p.blink = b >= 0 && b <= 1 ? (float) Math.sin(Math.PI * b) : 0;

        if (t < 1450) {
            // Fly in from either edge, flapping, and flare to land.
            float u = clamp((t - 450) / 1000f), e = 1 - (1 - u) * (1 - u) * (1 - u);
            x = (i == 0 ? -50 : 330) + (x - (i == 0 ? -50 : 330)) * e;
            y = FEET - 36 * (1 - e) - 22 * (float) Math.sin(Math.PI * u);
            p.wingLift = flap(t, i, 180) * (1 - ease((t - 1200) / 250f));
            p.lean = -12 * (1 - ease((t - 1150) / 300f));
            p.headTilt = -5 * (1 - e);
        } else if (t < 1650) {
            // A little landing bounce.
            float q = (float) Math.sin(Math.PI * (t - 1450) / 200f);
            p.lean = 5 * q; p.headTilt = 5 * q; p.wingLift = .22f * q;
            y += 3 * q;
        } else if (t < 2850) {
            // Bow together, smile, and say thank you.
            float q = (float) Math.sin(Math.PI * clamp((t - 1650) / 900f));
            p.lean = 13 * q; p.headTilt = 14 * q;
            p.smile = ease((t - 1800) / 300f);
            p.gape = .32f * Math.max(0, (float) Math.sin((t - 1850) * Math.PI / 210)) * clamp((2850 - t) / 250f);
        } else if (t < 4150) {
            // Three happy bounces with fluttering wings.
            float h = (t - 2850) / 1300f;
            p.smile = 1;
            p.hop = 9 * Math.abs((float) Math.sin(3 * Math.PI * h)) * (1 - .3f * h);
            p.wingLift = Math.abs((float) Math.sin(8 * Math.PI * h)) * .75f * (1 - .5f * h);
            p.headTilt = -7 * (float) Math.sin(6 * Math.PI * h) - 7 + 3 * (float) Math.sin(4 * Math.PI * h);
        } else if (t < 4850) {
            // 荳比 turns to face the same way, then both crouch, ready to go.
            float turn = ease((t - 4150) / 400f), crouch = (float) Math.sin(Math.PI * clamp((t - 4550) / 300f));
            if (i == 1) dir = -(float) Math.cos(Math.PI * turn);
            p.smile = 1; p.headTilt = 6;
            p.hop = 3 * (float) Math.sin(Math.PI * clamp((t - 4150) / 400f));
            y += 5 * crouch;
            p.lean = 4 + 8 * crouch;
            p.wingLift = .45f * ease((t - 4650) / 200f);
        } else {
            // Off together to the upper right, 荳比 a moment behind.
            float u = clamp((t - 4850 - 60 * i) / 1000f);
            dir = 1;
            x += 300 * u * u;
            y = FEET - 135 * u * u - 20 * (float) Math.sin(Math.PI * u);
            p.smile = 1; p.lean = 14 * ease(u / .2f); p.headTilt = -8;
            p.wingLift = flap(t, i, 160);
        }
    }

    /** A full flapping stroke, 0.25 to 1.8, every {@code period} ms; 荳比 flaps a little out of step. */
    private static float flap(long t, int i, float period) {
        return .25f + 1.55f * (.5f + .5f * (float) Math.sin((t + 65 * i) * Math.PI * 2 / period));
    }

    private static float clamp(float v) { return LovebirdsView.clamp(v); }

    private static float ease(float v) { return LovebirdsView.ease(v); }
}

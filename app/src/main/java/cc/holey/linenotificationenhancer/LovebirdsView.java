package cc.holey.linenotificationenhancer;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;
import android.graphics.Typeface;
import android.view.HapticFeedbackConstants;
import android.view.MotionEvent;
import android.view.View;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/**
 * The About easter egg: 財比 and 荳比 perched side by side on a branch, facing each other. They breathe, blink,
 * and look around on their own, and every so often lean in together with a heart between them and smile. Left
 * alone, either one dozes off after a random while, and an awake bird now and then shuffles over and nips the
 * other, waking it if it was asleep. Tapping a bird makes it happy: it bounces, flaps, and smiles with little hearts. With animations
 * turned off, they sit still, side by side and smiling, with a heart.
 */
final class LovebirdsView extends View {
    /** Room above the birds, in model units, for the hearts and Zs. */
    private static final float TOP = 30f;
    private static final long NUZZLE = 1800, HAPPY = 1800, SMILE = 2400, BITE = 1300, FLINCH = 700;
    private static final long HEART = 1400, MARK = 700;
    /** How soon an awake bird nips a partner that has just fallen asleep. */
    private static final long WAKE_UP_BITE = 8000;
    private static final int ACCENT = 0xffe2672a, ZZZ = 0xff6e80aa;

    // Each bird dozes off after a random idle time in its range; 荳比 tends to doze sooner, but the ranges
    // overlap, so either can fall asleep first.
    private final Bird caibi = new Bird(Lovebird.CAIBI, false, 0, 28_000, 18_000);
    private final Bird doubi = new Bird(Lovebird.DOUBI, true, 1, 22_000, 18_000);
    private final Bird[] birds = { caibi, doubi };
    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint stroke = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint text = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Path heart = new Path();
    private final RectF box = new RectF();
    private final List<float[]> hearts = new ArrayList<>();
    private final List<Mark> marks = new ArrayList<>();
    private final float[] point = new float[2];
    private final Random random = new Random();
    private final boolean motion = Ui.motion();
    private long start, last, nextNuzzle, nextBite, lastTap;
    private boolean running, heartShown;

    LovebirdsView(Context c) {
        super(c);
        caibi.other = doubi;
        doubi.other = caibi;
        heart(heart);
        stroke.setStyle(Paint.Style.STROKE);
        stroke.setStrokeCap(Paint.Cap.ROUND);
        text.setTypeface(Typeface.DEFAULT_BOLD);
        text.setTextAlign(Paint.Align.CENTER);
        setContentDescription(c.getString(R.string.lovebirds_description));
    }

    @Override protected void onMeasure(int widthSpec, int heightSpec) {
        int width = MeasureSpec.getSize(widthSpec);
        float s = Math.min(width, Ui.dp(getContext(), 340)) / 280f;
        setMeasuredDimension(width, Math.round((TOP + Lovebird.PERCH + 14) * s));
    }

    @Override protected void onAttachedToWindow() {
        super.onAttachedToWindow();
        start = android.os.SystemClock.uptimeMillis();
        last = 0;
        nextNuzzle = 2600;
        nextBite = nextBiteDelay();
        lastTap = 0;
        for (Bird bird : birds) { bird.reset(); bird.restartIdle(0); }
        hearts.clear();
        marks.clear();
        if (motion) { running = true; postInvalidateOnAnimation(); }
    }

    @Override protected void onDetachedFromWindow() {
        running = false;
        super.onDetachedFromWindow();
    }

    @Override public boolean onTouchEvent(MotionEvent event) {
        if (event.getAction() == MotionEvent.ACTION_DOWN) return true;
        if (event.getAction() != MotionEvent.ACTION_UP) return super.onTouchEvent(event);
        Bird bird = event.getX() < getWidth() / 2f ? caibi : doubi;
        long now = elapsed();
        // A tap wakes a sleeping bird and makes it happy, and keeps both awake a while longer.
        if (motion && now - bird.happyAt > 900) {
            bird.happyAt = now;
            bird.sleepTarget = 0;
            bird.restartIdle(now);
            lastTap = now;
        }
        performHapticFeedback(HapticFeedbackConstants.CONTEXT_CLICK);
        performClick();
        return true;
    }

    @Override public boolean performClick() { return super.performClick(); }

    /** The wait until the next nip while both birds are awake. */
    private long nextBiteDelay() { return 20_000 + random.nextInt(20_000); }

    private long elapsed() { return android.os.SystemClock.uptimeMillis() - start; }

    /** Model units to pixels: two birds and the space around them fit the width used. */
    private float scale() { return Math.min(getWidth(), Ui.dp(getContext(), 340)) / 280f; }

    private static boolean within(long now, long at, long length) { return now >= at && now - at <= length; }

    private boolean biting(long now) { return within(now, caibi.biteAt, BITE + 200) || within(now, doubi.biteAt, BITE + 200); }

    /** Advances the shared schedule: nuzzles, dozing, nips, and their effect on the other bird. */
    private float update(long now) {
        long dt = Math.min(50, Math.max(0, now - last));
        last = now;
        boolean bothAwake = caibi.awake() && doubi.awake();

        // Every so often both lean in together, smile, and a heart rises between them, unless one is asleep.
        float nuzzle = 0;
        if (now > nextNuzzle + NUZZLE) {
            nextNuzzle = now + 6000 + random.nextInt(5000);
            heartShown = false;
        }
        if (now >= nextNuzzle && bothAwake && !biting(now)) {
            float t = (now - nextNuzzle) / (float) NUZZLE;
            nuzzle = (float) Math.sin(Math.PI * Math.min(1f, t));
            if (t >= .45f && !heartShown) {
                heartShown = true;
                caibi.smileAt = now;
                doubi.smileAt = now;
                addHeart(getWidth() / 2f, perchY() - scale() * 80, now, 18);
            }
        } else if (now >= nextNuzzle && now < nextNuzzle + 100) nextNuzzle += 2000;

        if (!biting(now)) {
            // Left alone, either bird dozes off after its own random idle time.
            for (Bird bird : birds) {
                if (bird.sleepTarget == 0 && now - Math.max(bird.idleSince, lastTap) > bird.dozeAfter) {
                    bird.sleepTarget = 1;
                    nextBite = Math.min(nextBite, now + WAKE_UP_BITE);
                }
            }
            // Now and then an awake bird nips the other; a sleeping partner is always the one nipped.
            if (now > nextBite) {
                Bird biter = caibi.sleepTarget == 1 ? doubi : doubi.sleepTarget == 1 ? caibi
                    : random.nextBoolean() ? caibi : doubi;
                if (biter.sleepTarget == 0 && biter.sleep < .05f) {
                    biter.biteAt = now;
                    biter.bitLanded = false;
                }
                nextBite = now + nextBiteDelay();
            }
        }
        // The nip lands 42% of the way through: the other bird flinches and wakes up. Only the nipped bird's idle
        // time starts over, so the biter may be the next to doze off.
        for (Bird bird : birds) {
            if (!bird.bitLanded && within(now, bird.biteAt, BITE) && now - bird.biteAt >= BITE * .42f) {
                bird.bitLanded = true;
                Bird other = bird.other;
                if (other.sleep > .3f) marks.add(new Mark(other, false, now));
                marks.add(new Mark(bird, true, now));
                other.flinchAt = now;
                other.sleepTarget = 0;
                other.restartIdle(now);
            }
        }
        for (Bird bird : birds) {
            float rate = bird.sleepTarget == 1 ? dt / 900f : dt / 160f;
            float diff = bird.sleepTarget - bird.sleep;
            bird.sleep += Math.signum(diff) * Math.min(Math.abs(diff), rate);
        }
        return nuzzle;
    }

    private float perchY() { return (Lovebird.PERCH + TOP) * scale(); }

    private void addHeart(float x, float y, long at, float size) { hearts.add(new float[] { x, y, at, size }); }

    @Override protected void onDraw(Canvas canvas) {
        long now = motion ? elapsed() : 0;
        float s = scale(), w = getWidth(), cx = w / 2f;
        float perchY = perchY();

        // The birds stand 116 model units apart, centered, each facing the other.
        caibi.centerX = cx - 58 * s;
        doubi.centerX = cx + 58 * s;

        float nuzzle = motion ? update(now) : 0;

        drawPerch(canvas, w, perchY, s);
        for (Bird bird : birds) bird.draw(canvas, now, nuzzle, s, perchY);
        for (Bird bird : birds) drawZzz(canvas, bird, now, s, perchY);

        // Hearts rise and fade over 1.4 seconds; without motion, one sits still between the birds.
        if (!motion) drawHeart(canvas, cx, perchY - s * 84, s * 18, 1f);
        for (int i = hearts.size() - 1; i >= 0; i--) {
            float[] h = hearts.get(i);
            float t = (now - h[2]) / (float) HEART;
            if (t >= 1f) { hearts.remove(i); continue; }
            float grow = Math.min(1f, t * 4f);
            drawHeart(canvas, h[0] + (float) Math.sin(t * 6) * s * 3, h[1] - t * s * 20, s * h[3] * (.6f + .4f * grow),
                1f - t * t);
        }
        for (int i = marks.size() - 1; i >= 0; i--) {
            Mark mark = marks.get(i);
            float t = (now - mark.at) / (float) MARK;
            if (t >= 1f) { marks.remove(i); continue; }
            if (mark.burst) drawBurst(canvas, mark.bird, t, s);
            else {
                // A "!" over a bird nipped awake.
                text.setColor(Ui.alpha(ACCENT, 1f - t));
                text.setTextSize(16 * s);
                canvas.drawText("!", mark.bird.centerX + (mark.bird.facesLeft ? -2 : 2) * s, perchY - (112 + t * 6) * s, text);
            }
        }
        if (running) postInvalidateOnAnimation();
    }

    /** Three short strokes snapping out from the biter's beak. */
    private void drawBurst(Canvas canvas, Bird bird, float t, float s) {
        bird.model.beakTip(bird.pose, point);
        float dir = bird.facesLeft ? -1 : 1;
        float tipX = bird.centerX + dir * s * (point[0] - 56) + dir * 3 * s;
        float tipY = perchY() + s * (point[1] - Lovebird.PERCH);
        stroke.setColor(Ui.alpha(ACCENT, 1f - t));
        stroke.setStrokeWidth(.8f * s);
        for (int angle : new int[] { -60, -15, 30 }) {
            double rad = Math.toRadians(angle);
            float r1 = (5 + 6 * t) * s, r2 = (10 + 8 * t) * s;
            float cos = (float) Math.cos(rad) * dir, sin = (float) Math.sin(rad);
            canvas.drawLine(tipX + cos * r1, tipY + sin * r1, tipX + cos * r2, tipY + sin * r2, stroke);
        }
    }

    /** Zs drifting up behind a sleeping bird's head, away from its beak. */
    private void drawZzz(Canvas canvas, Bird bird, long now, float s, float perchY) {
        float shown = ease((bird.sleep - .4f) / .6f);
        if (shown <= 0) return;
        float dir = bird.facesLeft ? 1 : -1, baseY = perchY - (88 - bird.pose.hop) * s;
        for (int i = 0; i < 3; i++) {
            float t = ((now / 2400f) + i / 3f) % 1f;
            text.setColor(Ui.alpha(ZZZ, shown * (float) Math.sin(Math.PI * t)));
            text.setTextSize((7 + 6 * t) * s);
            canvas.drawText("z", bird.centerX + dir * (10 + 16 * t) * s,
                baseY - (8 + 26 * t) * s + (float) Math.sin(t * 9) * 1.5f * s, text);
        }
    }

    private void drawPerch(Canvas canvas, float w, float y, float s) { drawPerch(canvas, paint, box, w / 2f, y, s); }

    private void drawHeart(Canvas canvas, float x, float y, float size, float alpha) {
        drawHeart(canvas, paint, heart, x, y, size, alpha);
    }

    /** Makes {@code path} a heart one unit across, centered on the origin. */
    static void heart(Path path) {
        path.reset();
        path.moveTo(0, .35f);
        path.cubicTo(-.55f, -.05f, -.5f, -.55f, -.22f, -.5f);
        path.cubicTo(-.08f, -.48f, 0, -.38f, 0, -.28f);
        path.cubicTo(0, -.38f, .08f, -.48f, .22f, -.5f);
        path.cubicTo(.5f, -.55f, .55f, -.05f, 0, .35f);
        path.close();
    }

    /** The branch, 276 model units long and centered on {@code cx}, with its top line through {@code y}. */
    static void drawPerch(Canvas canvas, Paint paint, RectF box, float cx, float y, float s) {
        float left = cx - s * 138, right = cx + s * 138, thick = s * 7;
        paint.setColor(0xff8a5a3b);
        box.set(left, y - thick / 2, right, y + thick / 2);
        canvas.drawRoundRect(box, thick / 2, thick / 2, paint);
        paint.setColor(0xffa8774f);
        box.set(left + thick, y - thick / 2, right - thick, y - thick / 6);
        canvas.drawRoundRect(box, thick / 4, thick / 4, paint);
        // A little twig with a leaf at the left end.
        paint.setColor(0xff8a5a3b);
        canvas.save();
        canvas.rotate(-35, left + s * 20, y);
        box.set(left + s * 18, y - s * 1.5f, left + s * 34, y + s * 1.5f);
        canvas.drawRoundRect(box, s, s, paint);
        paint.setColor(0xff79b851);
        box.set(left + s * 30, y - s * 4, left + s * 44, y + s * 4);
        canvas.drawOval(box, paint);
        canvas.restore();
    }

    static void drawHeart(Canvas canvas, Paint paint, Path heart, float x, float y, float size, float alpha) {
        int save = canvas.save();
        canvas.translate(x, y);
        canvas.scale(size, size);
        paint.setColor(Ui.alpha(0xffef5a7a, alpha));
        canvas.drawPath(heart, paint);
        canvas.restoreToCount(save);
    }

    static float clamp(float v) { return Math.max(0f, Math.min(1f, v)); }

    static float ease(float v) { v = clamp(v); return v * v * (3 - 2 * v); }

    /** Rises to 1 over the first {@code in} of {@code t} and falls back to 0 over the last {@code out}. */
    private static float envelope(float t, float in, float out) {
        return t < 0 || t > 1 ? 0 : Math.min(1f, Math.min(t / in, (1 - t) / out));
    }

    /** A bite burst at the biter's beak, or a "!" over a bird nipped awake. */
    private static final class Mark {
        final Bird bird;
        final boolean burst;
        final long at;

        Mark(Bird bird, boolean burst, long at) { this.bird = bird; this.burst = burst; this.at = at; }
    }

    /** One bird's place in the scene, its moods, and its idle timing. */
    private final class Bird {
        final Lovebird model;
        final boolean facesLeft;
        final Lovebird.Pose pose = new Lovebird.Pose();
        final long phase, dozeMin, dozeSpread;
        /** How long this bird stays awake when left alone, picked again each time its idle time starts over. */
        long dozeAfter;
        final int index;
        Bird other;
        float centerX;
        long nextBlink, nextLook, lookAt, idleSince;
        long happyAt, smileAt, biteAt, flinchAt;
        float lookFrom, lookTo;
        /** How asleep the bird is, 0 to 1, easing toward {@link #sleepTarget}. */
        float sleep, sleepTarget;
        int happyHearts;
        boolean bitLanded;

        Bird(Lovebird model, boolean facesLeft, int index, long dozeMin, long dozeSpread) {
            this.model = model;
            this.facesLeft = facesLeft;
            this.index = index;
            this.dozeMin = dozeMin;
            this.dozeSpread = dozeSpread;
            dozeAfter = dozeMin;
            phase = index * 900L;
            reset();
        }

        void reset() {
            nextBlink = 1200 + index * 1700L;
            nextLook = 3200 + index * 2100L;
            lookAt = idleSince = 0;
            lookFrom = lookTo = 0;
            happyAt = smileAt = biteAt = flinchAt = -10_000;
            sleep = sleepTarget = 0;
            happyHearts = 0;
            bitLanded = true;
        }

        void restartIdle(long now) {
            idleSince = now;
            dozeAfter = dozeMin + (long) (random.nextFloat() * dozeSpread);
        }

        boolean awake() { return sleepTarget == 0 && sleep < .05f; }

        void draw(Canvas canvas, long now, float nuzzle, float s, float perchY) {
            pose(now, nuzzle, s, perchY);
            int save = canvas.save();
            // Model x = 56 sits on centerX, and the perch line on the branch.
            canvas.translate(centerX, perchY);
            canvas.scale(facesLeft ? -s : s, s);
            canvas.translate(-56, -Lovebird.PERCH);
            model.draw(canvas, pose);
            canvas.restoreToCount(save);
        }

        private void pose(long now, float nuzzle, float s, float perchY) {
            if (!motion) {
                pose.breath = 0; pose.headTilt = 6; pose.blink = 0; pose.wingLift = 0; pose.hop = 0; pose.lean = 4;
                pose.shift = 0; pose.gape = 0; pose.smile = 1; pose.sleep = 0; pose.startle = 0;
                return;
            }
            float sl = ease(sleep);
            pose.breath = .5f + .5f * (float) Math.sin((now + phase) / (520.0 * (1 + sl * 1.2f)));

            // Blink for 160 ms every 2.5 to 6 seconds, now and then twice.
            if (now > nextBlink + 160) nextBlink = now + 2500 + random.nextInt(3500);
            float b = now >= nextBlink ? (now - nextBlink) / 160f : -1;
            pose.blink = b >= 0 && b <= 1 ? (float) Math.sin(Math.PI * b) : 0;

            // Look around: ease the head to a new tilt every few seconds.
            if (now > nextLook) {
                lookFrom = currentLook(now);
                lookTo = -10 + random.nextInt(24);
                lookAt = now;
                nextLook = now + 2400 + random.nextInt(3600);
            }
            float look = currentLook(now) * (1 - sl);

            // Happy, after a tap: three bounces with fluttering wings, smiling eyes, a bobbing head, and a small
            // heart on each bounce.
            float h = (now - happyAt) / (float) HAPPY;
            float happy = envelope(h, .08f, .15f), hop = 0, wing = 0, bob = 0;
            if (h >= 0 && h <= 1) {
                hop = 9 * Math.abs((float) Math.sin(3 * Math.PI * h)) * (1 - .3f * h);
                wing = Math.abs((float) Math.sin(8 * Math.PI * h)) * .75f * (1 - h * .5f);
                bob = -7 * (float) Math.sin(6 * Math.PI * h) * happy;
                int bounce = (int) (h * 3);
                if (bounce >= happyHearts && bounce < 3) {
                    happyHearts = bounce + 1;
                    addHeart(centerX + (facesLeft ? -4 : 4) * s + (bounce - 1) * 6 * s, perchY - (100 + hop) * s, now, 11);
                }
            } else happyHearts = 0;

            // Smile, as a nuzzle's heart rises: happy eyes, rosy cheeks, and the head tipped up and swaying.
            float sm = (now - smileAt) / (float) SMILE;
            float smile = envelope(sm, .1f, .2f);
            float sway = smile * (-7 + 3 * (float) Math.sin(sm * Math.PI * 4));

            // Bite: shuffle over, lean in with the beak open, snap it shut on the other's beak, and step back.
            float bt = (now - biteAt) / (float) BITE;
            float shift = 0, lean = 0, gape = 0, biteTilt = 0, shuffle = 0;
            if (bt >= 0 && bt <= 1) {
                float reach = ease(bt / .3f) * (1 - ease((bt - .55f) / .45f));
                shift = 21 * reach;
                lean = 12 * reach + (bt > .38f && bt < .5f ? 3 : 0);
                biteTilt = 10 * reach;
                gape = bt < .38f ? ease((bt - .12f) / .2f) : bt < .44f ? 1 - (bt - .38f) / .06f : 0;
                if (bt < .32f) shuffle = 2.2f * Math.abs((float) Math.sin(bt / .32f * 3 * Math.PI));
            }

            // Flinch, when nipped: pull back, puff up, and open the eyes wide.
            float f = (now - flinchAt) / (float) FLINCH;
            float flinch = 0, startle = 0;
            if (f >= 0 && f <= 1) {
                flinch = (float) Math.sin(Math.PI * Math.min(1f, f * 1.6f)) * (1 - f);
                startle = envelope(f, .08f, .6f);
            }

            pose.sleep = sl;
            pose.smile = Math.max(smile, happy);
            pose.startle = startle * (1 - pose.smile);
            pose.hop = hop + shuffle + 3 * flinch;
            pose.wingLift = Math.max(wing, .35f * flinch);
            pose.shift = shift - 9 * flinch;
            pose.gape = gape;
            pose.lean = nuzzle * 13f + lean - 14 * flinch - 2 * sl;
            pose.headTilt = look * (1f - nuzzle) + nuzzle * 14f + 22 * sl + bob + sway * (1 - nuzzle) + biteTilt
                - 8 * flinch;
            if (sl > .5f || pose.smile > .5f) pose.blink = 0;
        }

        private float currentLook(long now) {
            float t = Math.min(1f, (now - lookAt) / 360f);
            t = t * t * (3 - 2 * t);
            return lookFrom + (lookTo - lookFrom) * t;
        }
    }
}

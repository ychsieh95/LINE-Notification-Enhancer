package cc.holey.linenotificationenhancer;

import android.graphics.Canvas;
import android.graphics.LinearGradient;
import android.graphics.Matrix;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RadialGradient;
import android.graphics.Shader;

/**
 * A drawn model of one of the two lovebirds in the About easter egg: 財比, a peach-faced lovebird with a green
 * body, and 荳比, a lutino with a yellow body and an orange face. Both are drawn from the same parts, in a
 * 120 by 120 model space, perched with the feet on y = {@link #PERCH} and facing right; only the colors and a
 * few markings differ. {@link Pose} moves the parts, so the same model breathes, blinks, looks around, flaps,
 * hops, smiles, dozes off, and nips.
 */
final class Lovebird {
    static final float SIZE = 120f, PERCH = 108f;

    /** 財比: green body and wings, a yellow-orange crown fading to a peach-yellow face, and a blue rump. */
    static final Lovebird CAIBI = new Lovebird(
        0xff86c64a, 0xff5fa437, 0xffbfe07a, 0xff66ad3c, 0xff3f6e4c, 0xff6aa63a,
        0xffee8b2c, 0xfff8c96c, 0xff1d1412, 0xffe9e2da, 3.3f, 0xff58a8e0, 0xffb9989a, false, 1f);
    /** 荳比: yellow body, an orange face and crown, pale flight feathers, red-brown eyes, and a leg band. */
    static final Lovebird DOUBI = new Lovebird(
        0xfffbd52a, 0xfff2c219, 0xfffff08a, 0xfff2c935, 0xfffff4c4, 0xfff6d23a,
        0xfff2801a, 0xfff9ad3f, 0xff5c1717, 0xfffaf6f2, 4.4f, 0, 0xfff2b9b6, true, 1.3f);

    final int body, bodyShade, belly, wing, flight, tail, crown, face, iris, eyeRing, rump, legs;
    final float ring;
    final boolean band;

    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint line = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Path tailPath = new Path(), bodyPath = new Path(), wingPath = new Path(), primaries = new Path();
    private final Path headPath = new Path(), upperBeak = new Path(), lowerBeak = new Path(), toe = new Path();
    private final Shader bodyShader, faceShader, crownShader, chestShader, headShader, blushShader;
    private static final int BEAK = 0xfff6cfc9, BEAK_SHADE = 0xffe3aba8, BEAK_LINE = 0xffc98f8d;
    private static final int MOUTH = 0xffa8505a, BLUSH = 0xffff6f8a;

    private Lovebird(int body, int bodyShade, int belly, int wing, int flight, int tail, int crown, int face,
            int iris, int eyeRing, float ring, int rump, int legs, boolean band, float mask) {
        this.body = body; this.bodyShade = bodyShade; this.belly = belly; this.wing = wing; this.flight = flight;
        this.tail = tail; this.crown = crown; this.face = face; this.iris = iris; this.eyeRing = eyeRing;
        this.ring = ring; this.rump = rump; this.legs = legs; this.band = band;
        line.setStyle(Paint.Style.STROKE);
        line.setStrokeCap(Paint.Cap.ROUND);

        // A short, wedge-shaped tail, angled down behind the perch.
        tailPath.moveTo(42, 84);
        tailPath.cubicTo(36, 96, 28, 108, 21, 117);
        tailPath.quadTo(26, 121, 32, 118);
        tailPath.cubicTo(40, 110, 48, 100, 53, 92);
        tailPath.close();
        // The plump, egg-shaped body.
        bodyPath.moveTo(60, 42);
        bodyPath.cubicTo(80, 44, 87, 62, 84, 80);
        bodyPath.cubicTo(81, 97, 69, 106, 56, 106);
        bodyPath.cubicTo(42, 106, 32, 95, 32, 80);
        bodyPath.cubicTo(32, 60, 42, 42, 60, 42);
        bodyPath.close();
        // The folded wing along the side, ending in long flight feathers over the tail.
        wingPath.moveTo(51, 55);
        wingPath.cubicTo(66, 56, 70, 78, 61, 93);
        wingPath.cubicTo(54, 104, 42, 110, 29, 113);
        wingPath.cubicTo(32, 99, 34, 74, 51, 55);
        wingPath.close();
        primaries.moveTo(62, 90);
        primaries.cubicTo(56, 97, 46, 101, 35, 101);
        primaries.lineTo(20, 120);
        primaries.lineTo(70, 120);
        primaries.close();
        // The large, hooked lovebird beak.
        upperBeak.moveTo(81, 25);
        upperBeak.cubicTo(89, 24, 95, 32, 93, 43);
        upperBeak.cubicTo(92.5f, 46, 90.5f, 46, 90, 44);
        upperBeak.cubicTo(89, 41, 86, 40, 82, 41);
        upperBeak.quadTo(78, 33, 81, 25);
        upperBeak.close();
        lowerBeak.moveTo(82, 40);
        lowerBeak.cubicTo(86, 39, 89, 41, 89, 44);
        lowerBeak.cubicTo(87, 48, 84, 49, 81, 47);
        lowerBeak.close();
        headPath.addCircle(64, 35, 24, Path.Direction.CW);
        // One toe wrapping the front of the perch.
        toe.moveTo(-2f, -5);
        toe.lineTo(2f, -5);
        toe.quadTo(4.5f, 0, 3, 3.5f);
        toe.quadTo(0, 4.8f, -2f, 1.5f);
        toe.close();

        bodyShader = new LinearGradient(0, 40, 0, 106, new int[] { body, body, bodyShade }, new float[] { 0f, .55f, 1f },
            Shader.TileMode.CLAMP);
        chestShader = new RadialGradient(74, 58, 18, new int[] { face, face, alpha(face, 0f) }, new float[] { 0f, .45f, 1f },
            Shader.TileMode.CLAMP);
        headShader = new RadialGradient(60, 30, 27, body, bodyShade, Shader.TileMode.CLAMP);
        // The face and crown as soft patches, so they fade into the body color toward the nape; 荳比's reach
        // further, covering the whole crown.
        faceShader = new RadialGradient(80, 40, 26 * mask, new int[] { face, face, alpha(face, 0f) },
            new float[] { 0f, .55f, 1f }, Shader.TileMode.CLAMP);
        blushShader = new RadialGradient(76, 41.5f, 5.5f, alpha(BLUSH, .55f), alpha(BLUSH, 0f), Shader.TileMode.CLAMP);
        crownShader = new RadialGradient(73, 15, 21 * mask, new int[] { crown, crown, alpha(crown, 0f) },
            new float[] { 0f, .45f, 1f }, Shader.TileMode.CLAMP);
    }

    /** How the parts are moved for one frame. Angles in degrees, distances in model units. */
    static final class Pose {
        /** Breathing: 0 to 1, swelling the body slightly. */
        float breath;
        /** Head turn around the neck: positive tips the beak down. */
        float headTilt;
        /** 0 for open eyes to 1 for closed. */
        float blink;
        /** How far the wing lifts off the body, 0 to 1. */
        float wingLift;
        /** How high the bird is off the perch. */
        float hop;
        /** Whole-bird lean around the feet: positive leans forward, toward the beak. */
        float lean;
        /** How far the bird has shuffled along the perch, toward the beak. */
        float shift;
        /** How far the beak is open, 0 to 1. */
        float gape;
        /** Happy, arched eyes and rosy cheeks, 0 to 1. */
        float smile;
        /** Dozing: eyes shut, head sunk and tipped down, feathers fluffed, 0 to 1. */
        float sleep;
        /** Startled: wide eyes with small pupils and puffed feathers, 0 to 1. */
        float startle;
    }

    private final Matrix tipMatrix = new Matrix();

    /** Writes the tip of the beak for {@code pose} into {@code out}, in model space. */
    void beakTip(Pose pose, float[] out) {
        tipMatrix.reset();
        tipMatrix.preRotate(pose.lean, 56, PERCH);
        tipMatrix.preTranslate(pose.shift, -pose.hop);
        tipMatrix.preTranslate(-pose.sleep * 1.5f, pose.sleep * 4f);
        tipMatrix.preRotate(pose.headTilt, 62, 52);
        tipMatrix.preRotate(-pose.gape * 6f, 80, 31);
        out[0] = 92; out[1] = 43;
        tipMatrix.mapPoints(out);
    }

    /** Draws the bird into {@code canvas}, whose current transform maps the 120 by 120 model space. */
    void draw(Canvas canvas, Pose pose) {
        int base = canvas.save();
        canvas.rotate(pose.lean, 56, PERCH);
        canvas.translate(pose.shift, -pose.hop);

        // Legs and the back of the feet, behind the body.
        line.setColor(shade(legs, .85f));
        line.setStrokeWidth(4.5f);
        float legTop = PERCH - 6 + pose.hop * 0.35f;
        canvas.drawLine(50, 100, 50, legTop, line);
        canvas.drawLine(62, 100, 62, legTop, line);

        int bodySave = canvas.save();
        float swell = 1f + 0.025f * pose.breath + 0.07f * pose.sleep + 0.05f * pose.startle;
        canvas.scale(swell, swell, 57, 104);

        paint.setShader(null);
        paint.setColor(tail);
        canvas.drawPath(tailPath, paint);
        line.setColor(shade(tail, .8f));
        line.setStrokeWidth(1.2f);
        canvas.drawLine(45, 90, 27, 116, line);

        paint.setShader(bodyShader);
        canvas.drawPath(bodyPath, paint);
        paint.setShader(null);
        // The pale lower belly and the face color running down onto the throat and chest.
        int clip = canvas.save();
        canvas.clipPath(bodyPath);
        paint.setColor(alpha(belly, .55f));
        canvas.drawOval(54, 74, 86, 108, paint);
        paint.setShader(chestShader);
        canvas.drawCircle(74, 58, 18, paint);
        paint.setShader(null);
        canvas.restoreToCount(clip);

        // 財比's blue rump, between the wing tip and the tail.
        if (rump != 0) {
            int rumpClip = canvas.save();
            canvas.clipPath(bodyPath);
            paint.setColor(rump);
            canvas.drawOval(28, 84, 42, 102, paint);
            canvas.restoreToCount(rumpClip);
        }

        drawWing(canvas, pose.wingLift);
        canvas.restoreToCount(bodySave);

        drawHead(canvas, pose);
        canvas.restoreToCount(base);

        // The toes stay on the perch unless the bird is hopping, and are drawn over it.
        int feet = canvas.save();
        canvas.rotate(pose.lean, 56, PERCH);
        canvas.translate(pose.shift, -pose.hop);
        paint.setColor(legs);
        for (float x : new float[] { 50, 62 }) {
            int toeSave = canvas.save();
            canvas.translate(x, PERCH);
            canvas.drawPath(toe, paint);
            canvas.translate(-4.5f, 0);
            canvas.drawPath(toe, paint);
            canvas.restoreToCount(toeSave);
        }
        // 荳比's leg band, on the nearer leg.
        if (band) {
            paint.setColor(0xffc9ced3);
            canvas.drawRoundRect(58.6f, PERCH - 11f, 65.4f, PERCH - 6f, 1.2f, 1.2f, paint);
            paint.setColor(0xfff2f4f6);
            canvas.drawRect(59.4f, PERCH - 10.2f, 64.6f, PERCH - 9.2f, paint);
            line.setColor(0xff8d949b);
            line.setStrokeWidth(.5f);
            canvas.drawRoundRect(58.6f, PERCH - 11f, 65.4f, PERCH - 6f, 1.2f, 1.2f, line);
        }
        canvas.restoreToCount(feet);
    }

    private void drawWing(Canvas canvas, float lift) {
        int save = canvas.save();
        canvas.rotate(55f * lift, 52, 58);
        paint.setColor(wing);
        canvas.drawPath(wingPath, paint);
        int clip = canvas.save();
        canvas.clipPath(wingPath);
        // The darker flight feathers along the lower edge, and the covert feather rows above them.
        paint.setColor(flight);
        canvas.drawPath(primaries, paint);
        line.setColor(alpha(shade(wing, .72f), .7f));
        line.setStrokeWidth(1.1f);
        canvas.drawArc(44, 62, 70, 84, 110, 70, false, line);
        canvas.drawArc(40, 70, 66, 92, 110, 60, false, line);
        line.setColor(alpha(shade(flight, flight == this.wing ? .7f : 1.35f), .6f));
        canvas.drawLine(58, 92, 34, 110, line);
        canvas.drawLine(51, 96, 31, 113, line);
        canvas.restoreToCount(clip);
        // A soft highlight along the top edge.
        line.setColor(alpha(0xffffffff, .22f));
        line.setStrokeWidth(1.6f);
        canvas.drawArc(46, 56, 72, 90, 280, 60, false, line);
        canvas.restoreToCount(save);
    }

    private void drawHead(Canvas canvas, Pose pose) {
        int save = canvas.save();
        // A dozing bird sinks its head into its shoulders.
        canvas.translate(-pose.sleep * 1.5f, pose.sleep * 4f);
        canvas.rotate(pose.headTilt, 62, 52);
        // The head, colored like the body at the back.
        paint.setShader(headShader);
        canvas.drawCircle(64, 35, 24, paint);
        paint.setShader(null);
        // The face: crown color on the forehead fading to the cheek color, covering the front of the head.
        int clip = canvas.save();
        canvas.clipPath(headPath);
        paint.setShader(faceShader);
        canvas.drawCircle(64, 35, 24, paint);
        paint.setShader(crownShader);
        canvas.drawCircle(64, 35, 24, paint);
        // Rosy cheeks under the eye while smiling.
        if (pose.smile > 0) {
            paint.setShader(blushShader);
            paint.setAlpha(Math.round(255 * pose.smile));
            canvas.drawOval(70.5f, 37.9f, 81.5f, 45.1f, paint);
            paint.setAlpha(255);
        }
        paint.setShader(null);
        canvas.restoreToCount(clip);

        // The eye: a pale ring, a dark iris that closes when blinking, and a highlight. Smiling turns it into
        // an upturned arch, and sleeping into a long, low curve.
        float closed = Math.max(pose.blink, Math.max(pose.sleep, pose.smile));
        float open = 1f - closed;
        float ex = 72f, ey = 31f;
        if (open > 0.12f) {
            int eye = canvas.save();
            canvas.scale(1f, open * (1f + .15f * pose.startle), ex, ey);
            paint.setColor(eyeRing);
            canvas.drawCircle(ex, ey, ring + 1.1f, paint);
            paint.setColor(iris);
            canvas.drawCircle(ex, ey, 3.2f - .8f * pose.startle, paint);
            paint.setColor(0xff0c0807);
            canvas.drawCircle(ex + .3f, ey, 1.6f - .5f * pose.startle, paint);
            paint.setColor(0xffffffff);
            canvas.drawCircle(ex + 1.1f, ey - 1.2f, 1f, paint);
            canvas.restoreToCount(eye);
        } else if (pose.smile >= pose.sleep && pose.smile >= pose.blink) {
            line.setColor(0xff2b1d18);
            line.setStrokeWidth(1.8f);
            canvas.drawArc(ex - 3.8f, ey - 1.6f, ex + 3.8f, ey + 4.4f, 200, 140, false, line);
        } else if (pose.sleep > pose.blink) {
            line.setColor(shade(face, .5f));
            line.setStrokeWidth(1.6f);
            canvas.drawArc(ex - 4.2f, ey - 3.2f, ex + 3.8f, ey + 1.6f, 10, 160, false, line);
            canvas.drawLine(ex - 3.4f, ey + .4f, ex - 5.6f, ey + 1.8f, line);
        } else {
            line.setColor(shade(face, .62f));
            line.setStrokeWidth(1.3f);
            canvas.drawArc(ex - 3.6f, ey - 2.5f, ex + 3.6f, ey + 2.5f, 20, 140, false, line);
        }

        // The beak, with a soft highlight on the upper mandible. For a nip, the lower mandible swings open
        // around its hinge, showing the mouth, and the upper one lifts a little.
        int lower = canvas.save();
        canvas.rotate(pose.gape * 26f, 82.5f, 41.5f);
        if (pose.gape > .05f) {
            paint.setColor(MOUTH);
            int mouth = canvas.save();
            canvas.rotate(17, 84, 42);
            canvas.drawOval(80.8f, 40, 87.2f, 44, paint);
            canvas.restoreToCount(mouth);
        }
        paint.setColor(BEAK_SHADE);
        canvas.drawPath(lowerBeak, paint);
        canvas.restoreToCount(lower);
        canvas.rotate(-pose.gape * 6f, 80, 31);
        paint.setColor(BEAK);
        canvas.drawPath(upperBeak, paint);
        line.setColor(BEAK_LINE);
        line.setStrokeWidth(.7f);
        canvas.drawPath(upperBeak, line);
        line.setColor(alpha(0xffffffff, .65f));
        line.setStrokeWidth(1.6f);
        canvas.drawArc(82, 27, 92, 39, 220, 70, false, line);
        canvas.restoreToCount(save);
    }

    static int alpha(int color, float alpha) { return Ui.alpha(color, alpha); }

    static int shade(int color, float factor) {
        int r = Math.min(255, Math.round(((color >> 16) & 0xff) * factor));
        int g = Math.min(255, Math.round(((color >> 8) & 0xff) * factor));
        int b = Math.min(255, Math.round((color & 0xff) * factor));
        return (color & 0xff000000) | (r << 16) | (g << 8) | b;
    }
}

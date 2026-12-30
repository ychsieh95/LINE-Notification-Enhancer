package cc.holey.linenotificationenhancer;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.RectF;
import android.graphics.drawable.BitmapDrawable;
import android.os.SystemClock;
import android.view.View;
import java.util.Random;

/** Decorative birds drawn behind the page. Each bird alternates between perching and taking flight. */
@android.annotation.SuppressLint("ViewConstructor")
final class LovebirdsBackground extends View {
    private static final int SIDE = 0, FRONT = 1, BACK = 2, FLIGHT = 3;
    private final Random random;
    private final Bird[] birds;
    private final boolean stillPreview;
    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.FILTER_BITMAP_FLAG);
    private final RectF destination = new RectF();
    private final Runnable redraw = this::invalidate;
    private boolean visible;
    private long pausedAt;

    LovebirdsBackground(Context context) {
        super(context);
        setId(R.id.theme_lovebirds_background);
        setImportantForAccessibility(IMPORTANT_FOR_ACCESSIBILITY_NO);
        String preview = ScreenshotDemo.active() ? ScreenshotDemo.birdScene() : null;
        stillPreview = "perch".equals(preview);
        random = preview == null ? new Random() : new Random(412);
        paint.setAlpha(ColorSettings.dark(context) ? 49 : 57);
        birds = new Bird[] {
            new Bird(context, R.drawable.theme_caibi, R.drawable.theme_caibi_front,
                R.drawable.theme_caibi_back, R.drawable.theme_caibi_flight),
            new Bird(context, R.drawable.theme_doubi, R.drawable.theme_doubi_front,
                R.drawable.theme_doubi_back, R.drawable.theme_doubi_flight)
        };
        long now = SystemClock.uptimeMillis();
        for (Bird bird : birds) {
            bird.x = random.nextFloat();
            bird.y = random.nextFloat();
            perch(bird, now, Ui.motion());
            if (Ui.motion() && ("flight".equals(preview) || preview == null && random.nextBoolean())) {
                takeFlight(bird, now - 600);
            }
        }
        if (stillPreview) {
            birds[0].x = .22f; birds[0].y = .71f; birds[0].pose = FRONT;
            birds[1].x = .77f; birds[1].y = .36f; birds[1].pose = BACK;
        }
    }

    @Override public void onVisibilityAggregated(boolean isVisible) {
        super.onVisibilityAggregated(isVisible);
        if (visible == isVisible) return;
        visible = isVisible;
        long now = SystemClock.uptimeMillis();
        removeCallbacks(redraw);
        if (visible) {
            if (pausedAt != 0) {
                long pause = now - pausedAt;
                for (Bird bird : birds) {
                    bird.start += pause;
                    bird.end += pause;
                }
            }
            invalidate();
        } else {
            pausedAt = now;
        }
    }

    @Override protected void onDetachedFromWindow() {
        removeCallbacks(redraw);
        super.onDetachedFromWindow();
    }

    @Override protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        boolean motion = !stillPreview && Ui.motion();
        boolean play = visible && motion;
        long now = !visible && pausedAt != 0 ? pausedAt : SystemClock.uptimeMillis();
        long next = Long.MAX_VALUE;
        boolean moving = false;
        for (Bird bird : birds) {
            if (!motion && bird.pose == FLIGHT) {
                bird.x = bird.targetX;
                bird.y = bird.targetY;
                perch(bird, now, false);
            } else if (play && now >= bird.end) {
                if (bird.pose == FLIGHT) {
                    bird.x = bird.targetX;
                    bird.y = bird.targetY;
                    perch(bird, now, true);
                } else takeFlight(bird, now);
            }
            drawBird(canvas, bird, now);
            moving |= bird.pose == FLIGHT;
            next = Math.min(next, bird.end);
        }
        removeCallbacks(redraw);
        if (!play) return;
        if (moving) postInvalidateOnAnimation();
        else postDelayed(redraw, Math.max(1, next - now));
    }

    private void perch(Bird bird, long now, boolean wait) {
        bird.pose = random.nextInt(3);
        bird.start = now;
        bird.end = wait ? now + 6000 + random.nextInt(10001) : now;
        bird.flip = random.nextBoolean();
    }

    private void takeFlight(Bird bird, long now) {
        bird.pose = FLIGHT;
        bird.start = now;
        bird.end = now + 4000 + random.nextInt(3001);
        // Offset the destination to keep flights visible even when a random point is close.
        bird.targetX = (bird.x + .28f + .44f * random.nextFloat()) % 1f;
        bird.targetY = random.nextFloat();
        // Flight illustrations face left.
        bird.flip = bird.targetX > bird.x;
    }

    private void drawBird(Canvas canvas, Bird bird, long now) {
        Bitmap image = bird.poses[bird.pose];
        float x = bird.x;
        float y = bird.y;
        float lift = 0;
        if (bird.pose == FLIGHT) {
            float progress = Math.max(0, Math.min(1, (float) (now - bird.start) / (bird.end - bird.start)));
            float eased = progress * progress * (3 - 2 * progress);
            x += (bird.targetX - x) * eased;
            y += (bird.targetY - y) * eased;
            lift = (float) Math.sin(progress * Math.PI) * Ui.dp(getContext(), 26);
        }
        float size = Math.min(Ui.dp(getContext(), bird.pose == FLIGHT ? 94 : 70), Math.min(getWidth(), getHeight()) * .25f);
        float scale = size / Math.max(image.getWidth(), image.getHeight());
        float halfWidth = image.getWidth() * scale / 2;
        float halfHeight = image.getHeight() * scale / 2;
        float edge = Ui.dp(getContext(), 14);
        float verticalEdge = Ui.dp(getContext(), 34);
        float centerX = halfWidth + edge + Math.max(0, getWidth() - 2 * (halfWidth + edge)) * x;
        float centerY = halfHeight + verticalEdge + Math.max(0, getHeight() - 2 * (halfHeight + verticalEdge)) * y;
        centerY = Math.max(halfHeight + verticalEdge, centerY - lift);
        destination.set(centerX - halfWidth, centerY - halfHeight, centerX + halfWidth, centerY + halfHeight);
        canvas.save();
        if (bird.flip) canvas.scale(-1, 1, centerX, centerY);
        canvas.drawBitmap(image, null, destination, paint);
        canvas.restore();
    }

    private static final class Bird {
        final Bitmap[] poses;
        int pose;
        float x, y, targetX, targetY;
        long start, end;
        boolean flip;

        Bird(Context context, int side, int front, int back, int flight) {
            poses = new Bitmap[] {bitmap(context, side), bitmap(context, front), bitmap(context, back), bitmap(context, flight)};
        }

        private static Bitmap bitmap(Context context, int resource) {
            return ((BitmapDrawable) context.getDrawable(resource)).getBitmap();
        }
    }
}

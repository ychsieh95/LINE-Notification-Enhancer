package cc.holey.linenotificationenhancer;

import android.app.*;
import android.content.*;
import android.graphics.drawable.Icon;
import android.os.Bundle;
import android.service.notification.StatusBarNotification;

/**
 * Device checks for the incoming-call pop-up with a fictional LINE call. No LINE notification is
 * read or changed. Pass -e preview true to leave the pop-up visible for a manual look.
 */
public final class CallAlertTest extends Instrumentation {
    private static final String KEY_TAG = "call-alert-test";
    /** Named as text because the class exists only on Android 12 and later. */
    private static final String CALL_STYLE = "android.app.Notification$CallStyle";
    private boolean preview, fullScreen;
    private String gesture;

    @Override public void onCreate(Bundle args) {
        preview = "true".equals(args.getString("preview"));
        fullScreen = "true".equals(args.getString("fullscreen"));
        gesture = CallRules.validGesture(args.getString("gesture"));
        start();
    }

    @Override public void onStart() {
        Bundle result = new Bundle();
        Context context = getTargetContext();
        SharedPreferences prefs = AppState.prefs(context);
        boolean hadSetting = prefs.contains(CallAlerts.PREF);
        boolean original = CallAlerts.enabled(context);
        String originalLock = prefs.getString(CallAlerts.LOCK_SCREEN_PREF, null);
        String originalOrder = prefs.getString(CallAlerts.BUTTON_ORDER_PREF, null);
        String originalGesture = prefs.getString(CallAlerts.GESTURE_PREF, null);
        NotificationManager manager = context.getSystemService(NotificationManager.class);
        StatusBarNotification ringing = lineCall(context, true, 1);
        String key = ringing.getKey();
        try {
            check(manager.areNotificationsEnabled(), "Notification permission is needed for device checks");
            CallAlerts.createChannel(AppState.localized(context));
            NotificationChannel channel = manager.getNotificationChannel(CallAlerts.CHANNEL);
            check(channel.getImportance() == NotificationManager.IMPORTANCE_HIGH, "Call channel must pop up");
            check(channel.getSound() == null && !channel.shouldVibrate(),
                "Call channel must be silent by default, because LINE plays its own ringtone");

            prefs.edit().putString(CallAlerts.LOCK_SCREEN_PREF, CallAlerts.LOCK_NOTIFICATION).remove(CallAlerts.BUTTON_ORDER_PREF).commit();
            check(CallAlerts.fullScreenSettings(context) == null, "Notification-only calls requested full-screen access");
            Notification built = CallAlerts.build(context, key, ringing.getNotification());
            check((built.flags & Notification.FLAG_INSISTENT) != 0, "A sound added by the user must repeat");
            check((built.flags & Notification.FLAG_ONGOING_EVENT) != 0, "Pop-up must stay until handled");
            check(CallAlerts.CHANNEL.equals(built.getChannelId()), "Pop-up must use the call channel");
            check(built.actions != null && built.actions.length == 3, "Expected Answer, Decline, and Ignore");
            Context localized = AppState.localized(context);
            check(localized.getString(R.string.call_decline).contentEquals(built.actions[0].title)
                && localized.getString(R.string.call_ignore).contentEquals(built.actions[1].title)
                && localized.getString(R.string.call_answer).contentEquals(built.actions[2].title),
                "The default order must be Decline, Ignore, Answer, labeled in the app's language");
            check(built.actions[2].actionIntent == ringing.getNotification().actions[1].actionIntent,
                "Answer must send LINE's own pending intent");
            check(!CALL_STYLE.equals(built.extras.getString(Notification.EXTRA_TEMPLATE)),
                "Without a full-screen intent Android rejects the call style");
            for (String order : CallRules.ORDERS) {
                prefs.edit().putString(CallAlerts.BUTTON_ORDER_PREF, order).commit();
                Notification ordered = CallAlerts.build(context, key, ringing.getNotification());
                int[] roles = CallRules.roles(order);
                for (int i = 0; i < roles.length; i++) {
                    int title = roles[i] == CallRules.ROLE_ANSWER ? R.string.call_answer
                        : roles[i] == CallRules.ROLE_DECLINE ? R.string.call_decline : R.string.call_ignore;
                    check(localized.getString(title).contentEquals(ordered.actions[i].title),
                        "The pop-up buttons must follow the chosen order " + order);
                }
            }
            // Put back the user's order, so a preview call shows the order chosen on Home.
            if (originalOrder != null) prefs.edit().putString(CallAlerts.BUTTON_ORDER_PREF, originalOrder).commit();
            else prefs.edit().remove(CallAlerts.BUTTON_ORDER_PREF).commit();
            check(built.deleteIntent != null, "Swiping the pop-up away must count as Ignore");
            check(built.fullScreenIntent == null, "Notification must not open the call screen");
            prefs.edit().remove(CallAlerts.LOCK_SCREEN_PREF).commit();
            check(CallAlerts.fullScreenChosen(context), "The default lock screen choice must be full screen");
            Intent settings = CallAlerts.fullScreenSettings(context);
            if (android.os.Build.VERSION.SDK_INT >= 34 && !manager.canUseFullScreenIntent()) {
                check(settings != null && android.provider.Settings.ACTION_MANAGE_APP_USE_FULL_SCREEN_INTENT.equals(settings.getAction())
                    && ("package:" + context.getPackageName()).equals(settings.getDataString()), "Wrong full-screen permission link");
            } else check(settings == null, "Full-screen permission link is unnecessary");
            Notification full = CallAlerts.build(context, key, ringing.getNotification());
            check(full.fullScreenIntent != null && full.fullScreenIntent.isActivity(),
                "Full screen must open the call screen on the lock screen");
            check(full.actions.length == 3, "Full screen must keep the pop-up buttons while unlocked");
            if (android.os.Build.VERSION.SDK_INT >= 31 && CallAlerts.fullScreenPermitted(context)) {
                check(CALL_STYLE.equals(full.extras.getString(Notification.EXTRA_TEMPLATE)),
                    "Full screen must use Android's call style for red Decline and green Answer");
                StringBuilder order = new StringBuilder();
                boolean hasIgnore = false;
                for (Notification.Action action : full.actions) {
                    order.append(action.title).append(" | ");
                    hasIgnore |= AppState.localized(context).getString(R.string.call_ignore).contentEquals(action.title);
                }
                check(hasIgnore, "Ignore must stay beside Android's Decline and Answer: " + order);
            }
            prefs.edit().putString(CallAlerts.LOCK_SCREEN_PREF, CallAlerts.LOCK_NOTIFICATION).commit();

            prefs.edit().putBoolean(CallAlerts.PREF, false).commit();
            check(CallAlerts.handle(context, ringing, 3), "A call must never be handled as a message");
            check(!shown(manager, key, false), "Setting off must not pop up");

            prefs.edit().putBoolean(CallAlerts.PREF, true).commit();
            CallAlerts.handle(context, ringing, NotificationManager.IMPORTANCE_HIGH);
            check(!shown(manager, key, false), "LINE's own pop-up must not be duplicated");
            CallAlerts.handle(context, ringing, NotificationManager.IMPORTANCE_DEFAULT);
            check(shown(manager, key, true), "LINE pop-up off must show this app's pop-up");

            StatusBarNotification answered = lineCall(context, false, 1);
            CallAlerts.handle(context, answered, NotificationManager.IMPORTANCE_DEFAULT);
            check(!shown(manager, key, false), "A call in progress must clear the ringing pop-up");

            CallAlerts.handle(context, ringing, NotificationManager.IMPORTANCE_DEFAULT);
            check(shown(manager, key, true), "Ringing again must pop up");
            CallAlerts.ignore(context, key);
            check(!shown(manager, key, false), "Ignore must remove the pop-up");
            CallAlerts.handle(context, ringing, NotificationManager.IMPORTANCE_DEFAULT);
            check(!shown(manager, key, false), "An ignored call must not ring again when LINE updates it");

            CallAlerts.removed(context, key);
            CallAlerts.handle(context, ringing, NotificationManager.IMPORTANCE_DEFAULT);
            check(shown(manager, key, true), "A new call after LINE removes the old one must pop up");
            CallAlerts.removed(context, key);
            check(!shown(manager, key, false), "LINE removing its call must remove the pop-up");

            // These checks turn the screen on, which would hide a preview from the lock screen.
            if (!preview) checkCallScreenButtons(context, prefs);
            if (originalGesture != null) prefs.edit().putString(CallAlerts.GESTURE_PREF, originalGesture).commit();
            else prefs.edit().remove(CallAlerts.GESTURE_PREF).commit();

            if (preview) {
                prefs.edit().putString(CallAlerts.GESTURE_PREF, gesture).commit();
                if (fullScreen) prefs.edit().putString(CallAlerts.LOCK_SCREEN_PREF, CallAlerts.LOCK_FULL_SCREEN).commit();
                CallAlerts.handle(context, ringing, NotificationManager.IMPORTANCE_DEFAULT);
            }
            result.putString("stream", "PASS: silent call channel, LINE buttons with Ignore in the app's language, call style with full screen, notification or full-screen lock screen choice, repeat for an added sound, pop-up only when LINE's is off, in-progress clearing, Ignore, removal, tap, swipe up, and swipe to center on the call screen\n");
            finish(Activity.RESULT_OK, result);
        } catch (Throwable failure) {
            CallAlerts.removed(context, key);
            result.putString("stream", "FAIL: " + failure + "\n");
            finish(Activity.RESULT_CANCELED, result);
        } finally {
            if (!preview) {
                if (hadSetting) prefs.edit().putBoolean(CallAlerts.PREF, original).commit();
                else prefs.edit().remove(CallAlerts.PREF).commit();
                if (originalLock != null) prefs.edit().putString(CallAlerts.LOCK_SCREEN_PREF, originalLock).commit();
                else prefs.edit().remove(CallAlerts.LOCK_SCREEN_PREF).commit();
                if (originalOrder != null) prefs.edit().putString(CallAlerts.BUTTON_ORDER_PREF, originalOrder).commit();
                else prefs.edit().remove(CallAlerts.BUTTON_ORDER_PREF).commit();
                if (originalGesture != null) prefs.edit().putString(CallAlerts.GESTURE_PREF, originalGesture).commit();
                else prefs.edit().remove(CallAlerts.GESTURE_PREF).commit();
            }
        }
    }

    /** Touches the real call screen buttons; fictional broadcasts stand in for LINE's Answer and Decline. */
    private void checkCallScreenButtons(Context context, SharedPreferences prefs) {
        Context localized = AppState.localized(context);
        String answer = localized.getString(R.string.call_answer), decline = localized.getString(R.string.call_decline),
            ignore = localized.getString(R.string.call_ignore);
        java.util.List<String> sent = java.util.Collections.synchronizedList(new java.util.ArrayList<>());
        BroadcastReceiver receiver = new BroadcastReceiver() {
            @Override public void onReceive(Context c, Intent intent) { sent.add(intent.getAction()); }
        };
        IntentFilter filter = new IntentFilter("call-test-screen-answer"); filter.addAction("call-test-screen-decline");
        if (android.os.Build.VERSION.SDK_INT >= 33) context.registerReceiver(receiver, filter, Context.RECEIVER_NOT_EXPORTED);
        else context.registerReceiver(receiver, filter);
        try {
            prefs.edit().putString(CallAlerts.GESTURE_PREF, CallRules.GESTURE_TAP).commit();
            Activity screen = callScreen(context, answer, decline);
            drag(screen, answer, 0, false);
            check(sentOnly(sent, "call-test-screen-answer"), "A tap must answer when Tap is chosen: " + sent);
            check(finished(screen), "Answering must close the call screen");

            for (String gesture : new String[] {CallRules.GESTURE_UP, CallRules.GESTURE_CENTER}) {
                boolean center = gesture.equals(CallRules.GESTURE_CENTER);
                prefs.edit().putString(CallAlerts.GESTURE_PREF, gesture).commit();
                sent.clear();
                screen = callScreen(context, answer, decline);
                check((screen.findViewById(R.id.call_swipe_target) != null) == center, "Only Swipe to center shows the target");
                for (String label : new String[] {answer, decline, ignore}) {
                    drag(screen, label, 0, false);
                    drag(screen, label, CallRules.SWIPE_NEEDED / 2, false);
                    drag(screen, label, -1, false);
                    drag(screen, label, 1, true);
                    float[] way = way(screen, label);
                    touch(button(screen, label), way[1], way[0], false); // The same distance, across the way to go.
                }
                android.os.SystemClock.sleep(500);
                check(sent.isEmpty() && !screen.isFinishing(), "A tap, short drag, drag elsewhere, or cancelled swipe must do nothing: " + gesture + sent);
                checkOnScreen(screen, answer, decline, ignore);
                if (center) {
                    float[] fromAnswer = way(screen, answer), fromDecline = way(screen, decline), fromIgnore = way(screen, ignore);
                    check(fromAnswer[0] < 0 && fromDecline[0] > 0 && Math.abs(fromAnswer[1]) <= 1 && Math.abs(fromDecline[1]) <= 1,
                        "Answer must be right and Decline left of the center by default");
                    check(Math.abs(fromIgnore[0]) <= 1 && fromIgnore[1] < 0, "Ignore must be right below the center");
                }
                drag(screen, answer, 1, false);
                check(sentOnly(sent, "call-test-screen-answer"), "Swiping Answer must answer: " + gesture + sent);
                check(finished(screen), "Swiping Answer must close the call screen: " + gesture);

                // With Answer first, the two sides change places, which also turns the swipe to the center around.
                sent.clear();
                prefs.edit().putString(CallAlerts.BUTTON_ORDER_PREF, "AID").commit();
                screen = callScreen(context, answer, decline);
                check(!center || way(screen, answer)[0] > 0 && way(screen, decline)[0] < 0, "The sides must follow the button order");
                drag(screen, decline, 1, false);
                check(sentOnly(sent, "call-test-screen-decline"), "Swiping Decline must decline: " + gesture + sent);
                check(finished(screen), "Swiping Decline must close the call screen: " + gesture);
                prefs.edit().remove(CallAlerts.BUTTON_ORDER_PREF).commit();

                sent.clear();
                screen = callScreen(context, answer, decline);
                drag(screen, ignore, 1, false);
                check(finished(screen) && sent.isEmpty(), "Swiping Ignore must close the call screen and send nothing to LINE: " + gesture + sent);
            }

            // Screen readers click the button instead of dragging it.
            sent.clear();
            screen = callScreen(context, answer, decline);
            android.view.View spoken = button(screen, answer);
            runOnMainSync(() -> check(spoken.performAccessibilityAction(
                android.view.accessibility.AccessibilityNodeInfo.ACTION_CLICK, null), "Answer must stay clickable for screen readers"));
            check(sentOnly(sent, "call-test-screen-answer"), "A screen reader click must answer without a swipe: " + sent);
            check(finished(screen), "A screen reader click must close the call screen");

            prefs.edit().putString(CallAlerts.GESTURE_PREF, CallRules.GESTURE_TAP).commit();
            sent.clear();
            screen = callScreen(context, answer, decline);
            checkOnScreen(screen, answer, decline, ignore);
            drag(screen, ignore, 0, false);
            check(finished(screen) && sent.isEmpty(), "A tap must ignore and send nothing to LINE when Tap is chosen: " + sent);
        } finally {
            context.unregisterReceiver(receiver);
        }
    }

    private Activity callScreen(Context context, String answer, String decline) {
        PendingIntent[] actions = new PendingIntent[2];
        String[] names = {"call-test-screen-decline", "call-test-screen-answer"};
        for (int i = 0; i < 2; i++) actions[i] = PendingIntent.getBroadcast(context, 9200 + i,
            new Intent(names[i]).setPackage(context.getPackageName()), PendingIntent.FLAG_IMMUTABLE);
        // The screen animates while the call rings, so the app never goes idle: poll instead of startActivitySync.
        ActivityMonitor monitor = addMonitor(CallScreenActivity.class.getName(), null, false);
        context.startActivity(new Intent(context, CallScreenActivity.class).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            .putExtra(CallAlerts.EXTRA_KEY, "call-screen-test").putExtra(CallAlerts.EXTRA_CALLER, "Morgan Lee")
            .putExtra(CallAlerts.EXTRA_DETAIL, "LINE voice call").putExtra(CallAlerts.EXTRA_ACTIONS, actions)
            .putExtra(CallAlerts.EXTRA_LABELS, new String[] {decline, answer})
            .putExtra(CallAlerts.EXTRA_ROLES, new int[] {CallRules.ROLE_DECLINE, CallRules.ROLE_ANSWER}));
        Activity screen = waitForMonitorWithTimeout(monitor, 5000);
        removeMonitor(monitor);
        check(screen != null, "The call screen did not open");
        for (int i = 0; i < 60 && screen.getWindow().getDecorView().getHeight() == 0; i++) android.os.SystemClock.sleep(50);
        for (int i = 0; i < 60 && button(screen, answer).getHeight() == 0; i++) android.os.SystemClock.sleep(50);
        check(button(screen, answer).getHeight() > 0, "The call screen was not laid out");
        return screen;
    }

    private static android.view.View button(Activity screen, String label) {
        java.util.ArrayList<android.view.View> found = new java.util.ArrayList<>();
        screen.getWindow().getDecorView().findViewsWithText(found, label, android.view.View.FIND_VIEWS_WITH_CONTENT_DESCRIPTION);
        for (android.view.View view : found) if (view instanceof android.widget.ImageButton) return view;
        throw new AssertionError("Call screen button missing: " + label);
    }

    /** The pixels of a full swipe of the button, right and down: to the target, or up when there is none. */
    private float[] way(Activity screen, String label) {
        android.view.View button = button(screen, label);
        float[] way = {0, -CallRules.SWIPE_UP_DP * button.getResources().getDisplayMetrics().density};
        runOnMainSync(() -> {
            android.view.View target = screen.findViewById(R.id.call_swipe_target);
            if (target == null) return;
            android.graphics.Rect from = new android.graphics.Rect(0, 0, button.getWidth(), button.getHeight()),
                to = new android.graphics.Rect(0, 0, target.getWidth(), target.getHeight());
            android.view.ViewGroup root = (android.view.ViewGroup) screen.getWindow().getDecorView();
            root.offsetDescendantRectToMyCoords(button, from); root.offsetDescendantRectToMyCoords(target, to);
            way[0] = to.exactCenterX() - from.exactCenterX(); way[1] = to.exactCenterY() - from.exactCenterY();
        });
        return way;
    }

    /** Drags the button {@code part} of a full swipe; 0 is a tap and a negative part moves the other way. */
    private void drag(Activity screen, String label, float part, boolean cancel) {
        float[] way = way(screen, label);
        touch(button(screen, label), way[0] * part, way[1] * part, cancel);
    }

    private void checkOnScreen(Activity screen, String... labels) {
        runOnMainSync(() -> {
            for (String label : labels) {
                android.view.View cell = (android.view.View) button(screen, label).getParent();
                android.graphics.Rect seen = new android.graphics.Rect();
                check(cell.getGlobalVisibleRect(seen) && seen.width() == cell.getWidth() && seen.height() == cell.getHeight(),
                    "Call screen button is cut off: " + label);
            }
        });
    }

    /** One finger down on the button, moved right and down in steps, then released or cancelled. */
    private void touch(android.view.View button, float right, float below, boolean cancel) {
        int[] place = new int[2];
        runOnMainSync(() -> button.getLocationOnScreen(place));
        float x = place[0] + button.getWidth() / 2f, y = place[1] + button.getHeight() / 2f;
        long down = android.os.SystemClock.uptimeMillis();
        send(button, down, android.view.MotionEvent.ACTION_DOWN, x, y, place);
        if (right != 0 || below != 0) for (int step = 1; step <= 8; step++) {
            android.os.SystemClock.sleep(16);
            send(button, down, android.view.MotionEvent.ACTION_MOVE, x + right * step / 8, y + below * step / 8, place);
        }
        send(button, down, cancel ? android.view.MotionEvent.ACTION_CANCEL : android.view.MotionEvent.ACTION_UP, x + right, y + below, place);
        android.os.SystemClock.sleep(450); // Let the button settle back before the next touch.
    }

    private void send(android.view.View button, long down, int action, float x, float y, int[] place) {
        runOnMainSync(() -> {
            // Raw coordinates are on the screen; the offset makes them local to the button, as Android does.
            android.view.MotionEvent event = android.view.MotionEvent.obtain(down, android.os.SystemClock.uptimeMillis(), action, x, y, 0);
            event.offsetLocation(-place[0], -place[1]);
            button.dispatchTouchEvent(event);
            event.recycle();
        });
    }

    private static boolean sentOnly(java.util.List<String> sent, String action) {
        for (int i = 0; i < 60 && sent.isEmpty(); i++) android.os.SystemClock.sleep(50);
        android.os.SystemClock.sleep(150);
        return sent.size() == 1 && sent.get(0).equals(action);
    }

    private static boolean finished(Activity screen) {
        for (int i = 0; i < 60 && !screen.isFinishing(); i++) android.os.SystemClock.sleep(50);
        return screen.isFinishing();
    }

    /** Android posts and cancels asynchronously; wait briefly for the expected state. */
    private static boolean shown(NotificationManager manager, String key, boolean expected) {
        for (int i = 0; i < 40 && visible(manager, key) != expected; i++) android.os.SystemClock.sleep(50);
        return visible(manager, key);
    }

    private static boolean visible(NotificationManager manager, String key) {
        for (StatusBarNotification posted : manager.getActiveNotifications())
            if (CallAlerts.tag(key).equals(posted.getTag()) && posted.getId() == CallAlerts.ID) return true;
        return false;
    }

    /** A fictional LINE call shaped like LINE's: ringing has Answer and Decline, in progress has a timer. */
    @SuppressWarnings("deprecation")
    private static StatusBarNotification lineCall(Context context, boolean ringing, int id) {
        PendingIntent answer = PendingIntent.getActivity(context, 9101,
            new Intent(context, MainActivity.class).setAction("call-test-answer"), PendingIntent.FLAG_IMMUTABLE);
        PendingIntent decline = PendingIntent.getActivity(context, 9102,
            new Intent(context, MainActivity.class).setAction("call-test-decline"), PendingIntent.FLAG_IMMUTABLE);
        Notification.Builder builder = new Notification.Builder(context, LineNotificationService.CHANNEL)
            .setSmallIcon(R.drawable.ic_chat).setContentTitle("Morgan Lee").setContentText("LINE voice call")
            .setCategory(Notification.CATEGORY_CALL).setContentIntent(answer);
        if (ringing) {
            Icon icon = Icon.createWithResource(context, R.drawable.ic_chat);
            // Like LINE's CallStyle call: Decline first, and the extras name both intents.
            Bundle roles = new Bundle();
            roles.putParcelable("android.answerIntent", answer); roles.putParcelable("android.declineIntent", decline);
            // LINE's labels follow LINE's language, which can differ from this app's (here Japanese).
            builder.addAction(new Notification.Action.Builder(icon, "拒否", decline).build())
                .addAction(new Notification.Action.Builder(icon, "応答", answer).build()).addExtras(roles);
        } else {
            builder.setUsesChronometer(true)
                .addAction(new Notification.Action.Builder(Icon.createWithResource(context, R.drawable.ic_chat),
                    "Hang up", decline).build());
        }
        return new StatusBarNotification("jp.naver.line.android", "jp.naver.line.android", id, KEY_TAG, 1, 1, 0,
            builder.build(), android.os.Process.myUserHandle(), System.currentTimeMillis());
    }

    private static void check(boolean condition, String message) {
        if (!condition) throw new AssertionError(message);
    }
}

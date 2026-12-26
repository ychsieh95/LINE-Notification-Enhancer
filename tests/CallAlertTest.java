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
    private boolean preview, fullScreen;

    @Override public void onCreate(Bundle args) {
        preview = "true".equals(args.getString("preview"));
        fullScreen = "true".equals(args.getString("fullscreen"));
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
            check(!Notification.CallStyle.class.getName().equals(built.extras.getString(Notification.EXTRA_TEMPLATE)),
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
                check(Notification.CallStyle.class.getName().equals(full.extras.getString(Notification.EXTRA_TEMPLATE)),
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

            if (preview) {
                if (fullScreen) prefs.edit().putString(CallAlerts.LOCK_SCREEN_PREF, CallAlerts.LOCK_FULL_SCREEN).commit();
                CallAlerts.handle(context, ringing, NotificationManager.IMPORTANCE_DEFAULT);
            }
            result.putString("stream", "PASS: silent call channel, LINE buttons with Ignore in the app's language, call style with full screen, notification or full-screen lock screen choice, repeat for an added sound, pop-up only when LINE's is off, in-progress clearing, Ignore, removal\n");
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
            }
        }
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

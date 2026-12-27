package cc.holey.linenotificationenhancer;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.app.Person;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.os.Bundle;
import android.os.Parcelable;
import android.service.notification.StatusBarNotification;
import java.util.LinkedHashSet;

/**
 * Shows an incoming LINE call as a ringing pop-up when Android will not pop up LINE's own call
 * notification. Answer and Decline are LINE's own buttons; Ignore only silences this pop-up.
 */
final class CallAlerts {
    static final String CHANNEL = "line_incoming_calls";
    static final String PREF = "call_popups";
    static final int ID = 2;
    static final String EXTRA_KEY = "line.call_key";
    /** LINE removes its call notification when the call stops ringing; this is only a safety net. */
    static final long TIMEOUT = 90_000;
    /** LINE notification keys the user ignored, so LINE updates to the same call do not ring again. */
    private static final LinkedHashSet<String> IGNORED = new LinkedHashSet<>();
    private CallAlerts() { }

    /** Lock screen presentation: the full-screen call screen (default) or a notification. */
    static final String LOCK_SCREEN_PREF = "call_lock_screen";
    static final String LOCK_NOTIFICATION = "notification", LOCK_FULL_SCREEN = "full_screen";
    static final String EXTRA_CALLER = "line.call_caller", EXTRA_DETAIL = "line.call_detail",
        EXTRA_ICON = "line.call_icon", EXTRA_ACTIONS = "line.call_actions", EXTRA_LABELS = "line.call_labels",
        EXTRA_ROLES = "line.call_roles";
    /** Notification.EXTRA_ANSWER_INTENT and EXTRA_DECLINE_INTENT, set by LINE's CallStyle notification. */
    private static final String LINE_ANSWER = "android.answerIntent", LINE_DECLINE = "android.declineIntent";

    static boolean enabled(Context c) { return AppState.prefs(c).getBoolean(PREF, false); }

    /** The chosen left-to-right order of Decline, Ignore, and Answer; see {@link CallRules#ORDERS}. */
    static final String BUTTON_ORDER_PREF = "call_button_order";
    static String buttonOrder(Context c) {
        return CallRules.validOrder(AppState.prefs(c).getString(BUTTON_ORDER_PREF, CallRules.DEFAULT_ORDER));
    }

    /** How the full-screen call screen's buttons work, one of {@link CallRules}' gestures; swiped up by default. */
    static final String GESTURE_PREF = "call_button_gesture";
    static String gesture(Context c) { return CallRules.validGesture(AppState.prefs(c).getString(GESTURE_PREF, null)); }

    static boolean fullScreenChosen(Context c) {
        return LOCK_FULL_SCREEN.equals(AppState.prefs(c).getString(LOCK_SCREEN_PREF, LOCK_FULL_SCREEN));
    }

    /** Android 14 and later let the user allow or deny full-screen notifications for each app. */
    static boolean fullScreenPermitted(Context c) {
        return android.os.Build.VERSION.SDK_INT < CallRules.FULL_SCREEN_PERMISSION_SDK
            || c.getSystemService(NotificationManager.class).canUseFullScreenIntent();
    }

    /** Only offer Android 14's full-screen settings page when permission is needed. */
    static Intent fullScreenSettings(Context c) {
        if (android.os.Build.VERSION.SDK_INT < CallRules.FULL_SCREEN_PERMISSION_SDK
                || !CallRules.needsFullScreenPermission(fullScreenChosen(c), android.os.Build.VERSION.SDK_INT, fullScreenPermitted(c)))
            return null;
        return new Intent(android.provider.Settings.ACTION_MANAGE_APP_USE_FULL_SCREEN_INTENT,
            android.net.Uri.fromParts("package", c.getPackageName(), null));
    }

    static void createChannel(Context localized) {
        NotificationChannel channel = new NotificationChannel(CHANNEL,
            localized.getString(R.string.call_channel_name), NotificationManager.IMPORTANCE_HIGH);
        channel.setDescription(localized.getString(R.string.call_channel_description));
        channel.setLockscreenVisibility(Notification.VISIBILITY_PRIVATE);
        // LINE plays its own ringtone and vibration for a call even when its pop-up is off, so a sound
        // here would ring twice. The pop-up is silent by default; the user can add a sound in Android
        // settings, and FLAG_INSISTENT then repeats it until the call is handled.
        channel.setSound(null, null);
        channel.enableVibration(false);
        localized.getSystemService(NotificationManager.class).createNotificationChannel(channel);
    }

    static String tag(String lineKey) { return "call:" + AppState.hash(lineKey); }

    /**
     * Handles a LINE notification if it is a call and returns true; messages return false. A ringing
     * call gets this app's pop-up only while LINE's own call notification cannot pop up.
     */
    static boolean handle(Context c, StatusBarNotification sbn, int lineImportance) {
        Notification n = sbn.getNotification();
        int callType = n.extras.getInt("android.callType", CallRules.CALL_TYPE_UNKNOWN);
        boolean fullScreen = n.fullScreenIntent != null;
        if (!CallRules.isCall(n.category, fullScreen, callType)) return false;
        int actions = n.actions == null ? 0 : n.actions.length;
        boolean ringing = CallRules.incoming(callType, fullScreen,
            n.extras.getBoolean(Notification.EXTRA_SHOW_CHRONOMETER), actions);
        String key = sbn.getKey();
        if (ringing && CallRules.needsPopup(enabled(c), lineImportance) && !ignored(key) && canPost(c)) {
            try { c.getSystemService(NotificationManager.class).notify(tag(key), ID, build(c, key, n)); }
            catch (SecurityException ignored) { }
        } else cancel(c, key);
        return true;
    }

    private static boolean canPost(Context c) {
        NotificationManager manager = c.getSystemService(NotificationManager.class);
        NotificationChannel channel = manager.getNotificationChannel(CHANNEL);
        return manager.areNotificationsEnabled()
            && (channel == null || channel.getImportance() != NotificationManager.IMPORTANCE_NONE);
    }

    private static String text(CharSequence value) { return value == null ? "" : value.toString(); }

    static Notification build(Context context, String key, Notification line) {
        Context c = AppState.localized(context);
        Bundle extras = line.extras;
        String incoming = c.getString(R.string.call_incoming);
        String caller = text(extras.getCharSequence(Notification.EXTRA_TITLE));
        String detail = text(extras.getCharSequence(Notification.EXTRA_TEXT));
        Intent ignoreIntent = new Intent(context, IgnoreReceiver.class).putExtra(EXTRA_KEY, key);
        PendingIntent ignore = PendingIntent.getBroadcast(context, tag(key).hashCode(), ignoreIntent,
            PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
        String title = caller.isEmpty() ? incoming : caller;
        String text = detail.isEmpty() || detail.equals(caller) ? incoming : detail;
        Notification.Builder builder = NotificationIcons.style(context, new Notification.Builder(context, CHANNEL))
            .setContentTitle(title)
            .setContentText(text)
            .setLargeIcon(line.getLargeIcon())
            .setCategory(Notification.CATEGORY_CALL).setOngoing(true).setAutoCancel(true)
            .setOnlyAlertOnce(true).setShowWhen(false).setTimeoutAfter(TIMEOUT)
            // Tapping the body opens LINE's call screen; swiping the pop-up away counts as Ignore.
            .setContentIntent(line.contentIntent != null ? line.contentIntent : line.fullScreenIntent)
            .setDeleteIntent(ignore)
            .setVisibility(Notification.VISIBILITY_PRIVATE)
            .setPublicVersion(NotificationIcons.style(context, new Notification.Builder(context, CHANNEL))
                .setContentTitle(incoming).build());
        // LINE's own buttons, such as Answer and Decline, do exactly what LINE does. Answer and Decline
        // use this app's labels so they match Ignore in the app's language; other buttons keep LINE's.
        int count = CallRules.lineActions(line.actions == null ? 0 : line.actions.length);
        java.util.ArrayList<PendingIntent> intents = new java.util.ArrayList<>();
        java.util.ArrayList<String> labels = new java.util.ArrayList<>();
        java.util.ArrayList<Integer> roles = new java.util.ArrayList<>();
        Parcelable answer = extras.getParcelable(LINE_ANSWER), decline = extras.getParcelable(LINE_DECLINE);
        for (int i = 0; i < count; i++) {
            Notification.Action action = line.actions[i];
            if (action == null || action.actionIntent == null) continue;
            int role = CallRules.role(action.actionIntent.equals(answer), action.actionIntent.equals(decline));
            intents.add(action.actionIntent); labels.add(label(c, role, action.title)); roles.add(role);
        }
        // Android shows red Decline and green Answer only for its call style, which it allows only
        // with a full-screen intent; otherwise LINE's buttons appear in the system color.
        boolean callStyle = android.os.Build.VERSION.SDK_INT >= 31 && fullScreenChosen(context)
            && fullScreenPermitted(context) && answer instanceof PendingIntent && decline instanceof PendingIntent;
        Notification.Action ignoreAction = new Notification.Action.Builder(
            android.graphics.drawable.Icon.createWithResource(context, R.drawable.ic_close),
            c.getString(R.string.call_ignore), ignore).build();
        if (callStyle) {
            // Android's call style always puts Decline on the left and Answer on the right,
            // so the chosen button order applies only to the other pop-up and the call screen.
            Person person = new Person.Builder().setName(title).setIcon(line.getLargeIcon()).setImportant(true).build();
            builder.setStyle(Notification.CallStyle.forIncomingCall(person, (PendingIntent) decline, (PendingIntent) answer));
            builder.addAction(ignoreAction);
        } else {
            // LINE's buttons and Ignore, left to right in the order chosen on Home.
            String order = buttonOrder(context);
            java.util.List<Notification.Action> buttons = new java.util.ArrayList<>();
            java.util.List<Integer> places = new java.util.ArrayList<>();
            for (int i = 0; i < count; i++) {
                Notification.Action action = line.actions[i];
                if (action == null || action.actionIntent == null) continue;
                int role = CallRules.role(action.actionIntent.equals(answer), action.actionIntent.equals(decline));
                buttons.add(new Notification.Action.Builder(action.getIcon(), label(c, role, action.title),
                    action.actionIntent).build());
                places.add(CallRules.position(role, order));
            }
            buttons.add(ignoreAction); places.add(CallRules.position(CallRules.ROLE_IGNORE, order));
            Integer[] sorted = new Integer[buttons.size()];
            for (int i = 0; i < sorted.length; i++) sorted[i] = i;
            java.util.Arrays.sort(sorted, (a, b) -> Integer.compare(places.get(a), places.get(b)));
            for (int index : sorted) builder.addAction(buttons.get(index));
        }
        // On the lock screen Android opens the call screen; while unlocked it still shows the pop-up.
        if (fullScreenChosen(context)) {
            Intent screen = new Intent(context, CallScreenActivity.class)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_NO_USER_ACTION)
                .putExtra(EXTRA_KEY, key).putExtra(EXTRA_CALLER, title).putExtra(EXTRA_DETAIL, text)
                .putExtra(EXTRA_ICON, line.getLargeIcon())
                .putExtra(EXTRA_ACTIONS, intents.toArray(new PendingIntent[0]))
                .putExtra(EXTRA_LABELS, labels.toArray(new String[0]))
                .putExtra(EXTRA_ROLES, roles.stream().mapToInt(Integer::intValue).toArray());
            builder.setFullScreenIntent(PendingIntent.getActivity(context, tag(key).hashCode() ^ 0x46554c4c, screen,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE), true);
        }
        Notification notification = builder.build();
        // If the user gives the channel a sound, repeat it until the call is handled or stops ringing in LINE.
        notification.flags |= Notification.FLAG_INSISTENT;
        return notification;
    }

    /** The app's own label for Answer and Decline, so all buttons share one language; LINE's label otherwise. */
    static String label(Context localized, int role, CharSequence lineLabel) {
        if (role == CallRules.ROLE_ANSWER) return localized.getString(R.string.call_answer);
        if (role == CallRules.ROLE_DECLINE) return localized.getString(R.string.call_decline);
        return text(lineLabel);
    }

    /** Call screen button fill: green for Answer, red for Decline, 0 for anything else. */
    static int roleColor(Context c, int role) {
        if (role == CallRules.ROLE_ANSWER) return c.getColor(R.color.call_answer);
        if (role == CallRules.ROLE_DECLINE) return c.getColor(R.color.call_decline);
        return 0;
    }

    static void cancel(Context c, String lineKey) {
        c.getSystemService(NotificationManager.class).cancel(tag(lineKey), ID);
        CallScreenActivity.close(lineKey);
    }

    /** LINE removed its call notification, so the call is over and the key will not be reused. */
    static void removed(Context c, String lineKey) {
        cancel(c, lineKey);
        synchronized (IGNORED) { IGNORED.remove(lineKey); }
    }

    private static boolean ignored(String key) { synchronized (IGNORED) { return IGNORED.contains(key); } }

    static void ignore(Context c, String key) {
        synchronized (IGNORED) {
            IGNORED.add(key);
            while (IGNORED.size() > 20) IGNORED.remove(IGNORED.iterator().next());
        }
        cancel(c, key);
    }

    /** Ignore: stop this app's ringing and pop-up; the call keeps ringing in LINE. */
    public static final class IgnoreReceiver extends BroadcastReceiver {
        @Override public void onReceive(Context context, Intent intent) {
            String key = intent.getStringExtra(EXTRA_KEY);
            if (key != null) ignore(context, key);
        }
    }
}

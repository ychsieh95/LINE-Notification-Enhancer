package cc.holey.linenotificationenhancer;

import android.app.*;
import android.content.ComponentName;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.os.Bundle;
import android.view.*;
import android.widget.Button;
import android.widget.Checkable;
import android.widget.LinearLayout;
import android.widget.Switch;
import android.widget.TextView;
import java.util.ArrayList;

/**
 * Device checks for the app's structure: Conversations as home with the quick mode menu and the reading
 * view, the Control center and every page it leads to, permissions, dialogs, and the shared language.
 */
public final class NavigationPresentationTest extends Instrumentation {
    private static final int MODE_MENU_CHATS = 12;
    private final ArrayList<Activity> opened = new ArrayList<>();
    private boolean keepDefaultIcon, previewOnly;
    private String holdModeMenuMs = "0";
    @Override public void onCreate(Bundle args) {
        keepDefaultIcon = "true".equals(args.getString("keep_default_icon"));
        previewOnly = "true".equals(args.getString("preview_only"));
        // Optional pause with the mode menu open, so a screenshot can be captured during manual checks.
        holdModeMenuMs = args.getString("hold_mode_menu_ms", "0");
        start();
    }
    /** Rethrows a failed check on the test thread, so it is reported and cleaned up after instead of crashing the app. */
    @Override public void runOnMainSync(Runnable action) {
        Throwable[] failure = new Throwable[1];
        super.runOnMainSync(() -> { try { action.run(); } catch (Throwable thrown) { failure[0] = thrown; } });
        if (failure[0] instanceof Error) throw (Error) failure[0];
        if (failure[0] != null) throw (RuntimeException) failure[0];
    }
    /**
     * Waits for the app to become idle, but no longer than a moment: illustrations that animate without end, such as
     * the empty list's and the card motion tiles', can keep a slow virtual device from ever becoming idle.
     */
    @Override public void waitForIdleSync() {
        java.util.concurrent.CountDownLatch idle = new java.util.concurrent.CountDownLatch(1);
        waitForIdle(idle::countDown);
        try { idle.await(1500, java.util.concurrent.TimeUnit.MILLISECONDS); }
        catch (InterruptedException interrupted) { Thread.currentThread().interrupt(); }
    }
    @Override public void onStart() {
        Bundle result = new Bundle();
        int code = Activity.RESULT_OK;
        try {
            // A run stopped partway leaves its fictional conversations in the saved previews.
            deleteTestConversations();
            MainActivity main = (MainActivity) open(MainActivity.class);
            check(SystemDialogs.awaitFocus(this, main.getWindow()), "Conversations did not take focus");
            runOnMainSync(() -> {
                check(main.findViewById(R.id.open_control_center) != null, "Conversations has no way to the Control center");
                // Without notification access, the setup card takes the status pill's place.
                boolean accessRequired = AppState.prefs(main).getBoolean("master", true) && !PermissionChecks.notificationAccess(main);
                check((main.findViewById(R.id.status_pill) == null) == accessRequired, "Conversations shows the wrong status");
                check(!accessRequired || main.findViewById(R.id.setup_card) != null, "Conversations does not ask for notification access");
                check(main.findViewById(R.id.search_query) != null, "Conversations lost its search field");
                check(main.findViewById(R.id.conversation_list) != null, "Conversations lost its list");
            });
            if (previewOnly) {
                checkConversationControls(main);
                result.putString("stream", "PASS: quick mode menu, conversation controls, incoming-message view stability, retained scroll position, and go-to-top/bottom buttons\n");
                return;
            }
            checkPermissions();
            checkConversationControls(main);
            checkBackupStorageScopes(main);
            checkControlCenter(main);
            checkDeleteAlert(main);
            checkGlobalLanguage(main);
            result.putString("stream", "PASS: Conversations home, quick mode menu, conversation controls, Control center and every destination, view type and card motion tiles with Try it, the pinned preview, swipe and long press actions with buttons and Undo, hidden conversations, appearance and backup options, isolated settings imports, optional previews, permission button bounds, delete sheet and global language\n");
        } catch (Throwable failure) {
            code = Activity.RESULT_CANCELED; result.putString("stream", "FAIL: " + failure + "\n");
        } finally {
            runOnMainSync(() -> { for (Activity activity : opened) if (!activity.isFinishing()) activity.finish(); });
            deleteTestConversations();
            finish(code, result);
        }
    }
    private void deleteTestConversations() {
        for (String id : new String[] {"conversation-control-layout-test", "hidden-view-test", "gesture-choice-test"})
            AppState.deleteConversation(getTargetContext(), id);
        for (int i = 0; i < MODE_MENU_CHATS; i++) AppState.deleteConversation(getTargetContext(), "mode-menu-test-" + i);
    }
    private Activity open(Class<? extends Activity> type) {
        Activity activity = startActivitySync(new Intent(getTargetContext(), type).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK));
        opened.add(activity); waitForIdleSync(); return activity;
    }

    // ---------------------------------------------------------------- permissions

    private void checkPermissions() {
        PermissionsActivity permissions = (PermissionsActivity) open(PermissionsActivity.class);
        runOnMainSync(() -> {
            View root = permissions.getWindow().getDecorView();
            for (int label : new int[] {R.string.permissions, R.string.permission_required, R.string.permission_suggested,
                    R.string.permission_access, R.string.permission_notifications,
                    R.string.permission_battery, R.string.permission_background, R.string.permission_unused,
                    R.string.permission_manufacturer, R.string.start_using})
                check(find(root, permissions.getString(label)) != null, "Missing permission section: " + label);
            check(find(root, permissions.getString(R.string.language)) == null, "Language remained on the Permissions page");
            check(permissions.findViewById(R.id.permission_progress) != null, "Permissions lost its progress");
            checkPermissionButtons(root, permissions);
            View content = ((ViewGroup) permissions.findViewById(android.R.id.content)).getChildAt(0);
            int width = content.getWidth(), height = content.getHeight();
            float scale = permissions.getResources().getConfiguration().fontScale;
            try {
                // Twice the text size in a 280dp-wide window must still fit every button.
                scaleText(content, 2f / scale);
                content.measure(View.MeasureSpec.makeMeasureSpec((int) (280 * density(permissions)), View.MeasureSpec.EXACTLY),
                    View.MeasureSpec.makeMeasureSpec(height, View.MeasureSpec.EXACTLY));
                content.layout(0, 0, content.getMeasuredWidth(), height);
                checkPermissionButtons(content, permissions);
            } finally {
                scaleText(content, scale / 2f);
                content.measure(View.MeasureSpec.makeMeasureSpec(width, View.MeasureSpec.EXACTLY),
                    View.MeasureSpec.makeMeasureSpec(height, View.MeasureSpec.EXACTLY));
                content.layout(0, 0, width, height);
            }
            permissions.finish();
        });
        waitForIdleSync();
    }

    // ---------------------------------------------------------------- Conversations and the reading view

    private void checkConversationControls(MainActivity main) {
        String id = "conversation-control-layout-test";
        android.content.SharedPreferences prefs = AppState.prefs(main);
        boolean hadEnabled = prefs.contains("enabled:" + id);
        boolean originalEnabled = prefs.getBoolean("enabled:" + id, true);
        try {
            long now = System.currentTimeMillis();
            AppState.BUFFER.add(id, "Control layout test", true,
                new MessageBuffer.Message("Preview sender", "Preview", now), now, AutoClear.NEVER);
            for (int i = 1; i <= 20; i++) AppState.BUFFER.add(id, "Control layout test", true,
                new MessageBuffer.Message("Preview sender", "Preview message " + i, now + i), now + i, AutoClear.NEVER);
            prefs.edit().putBoolean("enabled:" + id, true).commit();
            checkModeMenuBounds(main, id);
            checkSwipeToDelete(main);
            checkGestureChoices(main);
            checkHiddenConversations(main);
            showConversation(main, id);
            runOnMainSync(() -> {
                TextView title = main.findViewById(R.id.conversation_title);
                check(title != null && "Control layout test".contentEquals(title.getText()), "The reading view does not name the conversation");
                TextView subtitle = main.findViewById(R.id.conversation_sender);
                check(subtitle != null && main.getString(R.string.preview_subtitle).contentEquals(subtitle.getText()),
                    "The reading view lost its introduction");
                View rules = main.findViewById(R.id.rule_card);
                Switch enhancement = main.findViewById(R.id.conversation_enhancement_switch);
                check(rules != null && enhancement != null && isInside(enhancement, rules), "Enhancement switch is not in the rule card");
                View modes = main.findViewById(R.id.notification_mode_section);
                check(modes != null && isInside(modes, rules), "Enabled conversation lost notification mode");
                ViewGroup options = main.findViewById(R.id.notification_mode_options);
                check(options != null && options.getChildCount() == 3, "Notification mode needs three options");
                int checked = 0;
                for (int i = 0; i < 3; i++) if (((Checkable) options.getChildAt(i)).isChecked()) checked++;
                check(checked == 1, "Notification mode selection is ambiguous");
                // A run of messages from one sender shows the name once, on its first message.
                View decor = main.getWindow().getDecorView();
                check(countText(decor, "Preview sender") == 1, "Sender name is not shown once for the run");
                check(countTextContaining(decor, "Preview message") == 20, "Message bubbles are missing");
                check(main.findViewById(R.id.scroll_to_top) != null, "Reading view has no go-to-top button");
                View open = main.findViewById(R.id.open_chat_line_button);
                check(open != null && open.isShown(), "Open in LINE is not in reach");
                int[] openAt = new int[2], scrollAt = new int[2];
                open.getLocationOnScreen(openAt);
                View scroll = (View) field(main, "chatScroll");
                scroll.getLocationOnScreen(scrollAt);
                check(scrollAt[1] + scroll.getHeight() <= openAt[1], "Open in LINE covers the messages");
                enhancement.performClick();
            });
            waitForIdleSync();
            runOnMainSync(() -> {
                check(main.findViewById(R.id.notification_mode_section) == null, "Disabled conversation still shows notification mode");
                Switch enhancement = main.findViewById(R.id.conversation_enhancement_switch);
                check(enhancement != null && !enhancement.isChecked(), "Enhancement switch did not turn off");
                check(main.findViewById(R.id.open_chat_line_button) != null, "Disabled conversation lost Open in LINE");
            });
            checkAutomaticRefreshKeepsScroll(main);
            runOnMainSync(() -> main.findViewById(R.id.conversation_back).performClick());
            waitForIdleSync();
            runOnMainSync(() -> check(main.findViewById(R.id.conversation_list) != null && field(main, "selected") == null,
                "Back did not return to Conversations"));
        } finally {
            AppState.deleteConversation(main, id);
            android.content.SharedPreferences.Editor restore = prefs.edit();
            if (hadEnabled) restore.putBoolean("enabled:" + id, originalEnabled);
            else restore.remove("enabled:" + id);
            restore.commit();
            showConversation(main, null);
        }
    }
    /**
     * The Compact list's quick mode menu opens from the bottom and, for each card motion setting, keeps the
     * tapped row visible as the setting promises, then closes back to the same list position.
     */
    private void checkModeMenuBounds(MainActivity main, String id) {
        android.content.SharedPreferences prefs = AppState.prefs(main);
        boolean hadCompact = prefs.contains("conversation_closer");
        boolean originalCompact = prefs.getBoolean("conversation_closer", true);
        String originalMotion = prefs.getString(ModeMenuMotions.KEY, null);
        long now = System.currentTimeMillis();
        String[] extra = new String[MODE_MENU_CHATS];
        for (int i = 0; i < extra.length; i++) {
            extra[i] = "mode-menu-test-" + i;
            AppState.BUFFER.add(extra[i], "Mode menu test " + (i + 1), false,
                new MessageBuffer.Message("Fictional sender", "Fictional message " + (i + 1), now - 60_000L * (i + 1)),
                now, AutoClear.NEVER);
        }
        prefs.edit().putBoolean("conversation_closer", true).commit();
        try {
            for (String motion : ModeMenuMotions.ALL) {
                prefs.edit().putString(ModeMenuMotions.KEY, motion).commit();
                showConversation(main, null);
                final View[] anchor = new View[1];
                final int[] before = new int[3];
                awaitModeButton(main);
                runOnMainSync(() -> {
                    anchor[0] = lowestModeButton(main.getWindow().getDecorView(), main);
                    check(anchor[0] != null, "Compact conversation list has no visible notification mode button");
                    Object list = field(main, "conversationList");
                    View card = anchor[0];
                    while (card.getParent() != list && card.getParent() instanceof View) card = (View) card.getParent();
                    check(card.getParent() == list, "Mode button is not inside a conversation row");
                    int[] at = new int[2]; card.getLocationOnScreen(at);
                    before[0] = at[1]; before[1] = card.getHeight(); before[2] = scrollY(main);
                    anchor[0].performClick();
                });
                waitForIdleSync();
                android.os.SystemClock.sleep(700);
                long hold = Long.parseLong(holdModeMenuMs);
                if (hold > 0) android.os.SystemClock.sleep(hold);
                final View[] overlay = new View[1];
                runOnMainSync(() -> {
                    overlay[0] = modeMenuView(main);
                    check(overlay[0] != null && overlay[0].isAttachedToWindow(), "Notification mode menu did not open (" + motion + ")");
                    View sheet = overlay[0].findViewById(R.id.mode_menu_sheet), card = overlay[0].findViewById(R.id.mode_menu_card);
                    check(sheet != null && card != null, "Notification mode menu has no sheet or lifted row");
                    View dismiss = ((ViewGroup) overlay[0]).getChildAt(0);
                    check(dismiss.isClickable() && dismiss.getAccessibilityTraversalAfter() == sheet.getId(),
                        "Dismissal must follow the menu in screen reader traversal");
                    if (android.os.Build.VERSION.SDK_INT >= 28) {
                        CharSequence pane = sheet.getAccessibilityPaneTitle();
                        check(pane != null && pane.toString().startsWith(main.getString(R.string.notification_mode)),
                            "Notification mode is missing from the accessibility pane title");
                    }
                    int[] sheetAt = new int[2], overlayAt = new int[2], cardAt = new int[2];
                    sheet.getLocationOnScreen(sheetAt); overlay[0].getLocationOnScreen(overlayAt); card.getLocationOnScreen(cardAt);
                    int expectedWidth = Math.min(overlay[0].getWidth(), Math.round(560 * density(main)));
                    check(sheetAt[1] + sheet.getHeight() == overlayAt[1] + overlay[0].getHeight() && sheet.getWidth() == expectedWidth,
                        "Notification mode menu does not open from the bottom edge");
                    int cardBottom = cardAt[1] + Math.round(card.getHeight() * card.getScaleY());
                    boolean covered = before[0] + before[1] > sheetAt[1];
                    if (ModeMenuMotions.STAY.equals(motion)) {
                        check(Math.abs(cardAt[1] + card.getHeight() * (card.getScaleY() - 1) / 2 - before[0]) <= 2,
                            "Kept row moved: " + cardAt[1] + " from " + before[0]);
                        check(countTextContaining(sheet, "Mode menu test") + countTextContaining(sheet, "Control layout test") == 1,
                            "Notification mode menu does not name the conversation when the row stays in place");
                    } else {
                        check(cardBottom <= sheetAt[1], "Lifted row is under the menu (" + motion + "): " + cardBottom + " > " + sheetAt[1]);
                        check(countTextContaining(sheet, "Mode menu test") + countTextContaining(sheet, "Control layout test") == 0,
                            "Notification mode menu repeats the lifted row's name");
                    }
                    int choices = 0;
                    for (int i = 0; i < ((ViewGroup) sheet).getChildCount(); i++) if (((ViewGroup) sheet).getChildAt(i) instanceof Checkable) choices++;
                    check(choices == 3, "Notification mode menu needs three choices");
                    if (ModeMenuMotions.SCROLL.equals(motion) && covered)
                        check(scrollY(main) > before[2], "List did not scroll the covered row up");
                    if (!ModeMenuMotions.SCROLL.equals(motion))
                        check(scrollY(main) == before[2], "List scrolled for " + motion);
                    ((ViewGroup) overlay[0]).getChildAt(0).performClick();
                });
                waitForIdleSync();
                android.os.SystemClock.sleep(700);
                runOnMainSync(() -> {
                    check(field(main, "modeMenu") == null && !overlay[0].isAttachedToWindow(), "Notification mode menu did not close (" + motion + ")");
                    check(scrollY(main) == before[2], "List did not return to its position after " + motion);
                });
            }
            // Choosing a mode from the menu saves it.
            showConversation(main, null);
            awaitModeButton(main);
            runOnMainSync(() -> {
                View button = lowestModeButton(main.getWindow().getDecorView(), main);
                button.performClick();
            });
            waitForIdleSync(); android.os.SystemClock.sleep(700);
            final int[] chosen = {-1};
            runOnMainSync(() -> {
                View overlay = modeMenuView(main);
                ViewGroup sheet = overlay.findViewById(R.id.mode_menu_sheet);
                int mode = 0;
                for (int i = 0; i < sheet.getChildCount(); i++) {
                    View row = sheet.getChildAt(i);
                    if (!(row instanceof Checkable)) continue;
                    if (!((Checkable) row).isChecked() && chosen[0] < 0) { chosen[0] = mode; row.performClick(); }
                    mode++;
                }
            });
            waitForIdleSync(); android.os.SystemClock.sleep(700);
            runOnMainSync(() -> {
                boolean saved = false;
                java.util.List<String> chats = new java.util.ArrayList<>(java.util.Arrays.asList(extra)); chats.add(id);
                for (String chat : chats) saved |= AppState.prefs(main).contains("mode:" + chat) && AppState.notificationMode(main, chat) == chosen[0];
                check(chosen[0] > 0 && saved, "Choosing a mode from the menu did not save it");
            });
        } finally {
            for (String chat : extra) AppState.deleteConversation(main, chat);
            prefs.edit().remove("mode:" + id).remove("mute:" + id).commit();
            android.content.SharedPreferences.Editor restore = prefs.edit();
            if (hadCompact) restore.putBoolean("conversation_closer", originalCompact);
            else restore.remove("conversation_closer");
            if (originalMotion != null) restore.putString(ModeMenuMotions.KEY, originalMotion);
            else restore.remove(ModeMenuMotions.KEY);
            restore.commit();
        }
    }
    /** The open quick mode menu's overlay, or null when it is closed. */
    private static View modeMenuView(MainActivity main) {
        Object menu = field(main, "modeMenu");
        return menu == null ? null : ((ModeMenu) menu).view();
    }

    private static Object field(MainActivity main, String name) {
        try {
            java.lang.reflect.Field field = MainActivity.class.getDeclaredField(name);
            field.setAccessible(true); return field.get(main);
        } catch (ReflectiveOperationException failure) { throw new AssertionError(failure); }
    }
    private static int scrollY(MainActivity main) { return ((android.widget.ScrollView) field(main, "listScroll")).getScrollY(); }
    /** Gives a slow device time to lay out the rebuilt list; the caller reports a button that never appears. */
    private void awaitModeButton(MainActivity main) {
        boolean[] ready = new boolean[1];
        for (int attempt = 0; attempt < 100 && !ready[0]; attempt++) {
            runOnMainSync(() -> ready[0] = !main.getWindow().getDecorView().isLayoutRequested()
                && lowestModeButton(main.getWindow().getDecorView(), main) != null);
            if (!ready[0]) android.os.SystemClock.sleep(50);
        }
    }
    /** The fully visible mode button nearest the bottom of the screen, clear of the navigation bar. */
    @SuppressWarnings("deprecation")
    private static View lowestModeButton(View root, MainActivity main) {
        java.util.List<View> buttons = new java.util.ArrayList<>();
        for (int mode : new int[] {R.string.mode_popup, R.string.mode_no_popup, R.string.muted})
            collectModeButtons(root, main.getString(mode), buttons);
        WindowInsets insets = root.getRootWindowInsets();
        int limit = root.getHeight() - (insets == null ? 0 : insets.getSystemWindowInsetBottom()) - Math.round(16 * density(main));
        View lowest = null; int lowestY = -1;
        for (View button : buttons) {
            android.graphics.Rect visible = new android.graphics.Rect();
            if (!button.getGlobalVisibleRect(visible) || visible.height() < button.getHeight()) continue;
            if (visible.bottom > limit) continue;
            if (visible.top > lowestY) { lowestY = visible.top; lowest = button; }
        }
        return lowest;
    }
    private static void collectModeButtons(View view, String description, java.util.List<View> out) {
        if (view instanceof android.widget.ImageView && view.hasOnClickListeners()
                && description.contentEquals(view.getContentDescription() == null ? "" : view.getContentDescription())) out.add(view);
        if (view instanceof ViewGroup) for (int i = 0; i < ((ViewGroup) view).getChildCount(); i++)
            collectModeButtons(((ViewGroup) view).getChildAt(i), description, out);
    }
    /** Waits until the view reached its end in {@code direction} and the opposite button shows; the caller checks the result. */
    private void awaitScrolled(MainActivity main, android.widget.ScrollView scroll, int direction, int oppositeButton) {
        boolean[] settled = new boolean[1];
        for (int attempt = 0; attempt < 100 && !settled[0]; attempt++) {
            android.os.SystemClock.sleep(50);
            runOnMainSync(() -> settled[0] = !scroll.canScrollVertically(direction) && main.findViewById(oppositeButton).isShown());
        }
        waitForIdleSync();
    }
    private void checkAutomaticRefreshKeepsScroll(MainActivity main) {
        // Idle message queues can precede the next frame after replacing a page.
        for (int attempt = 0; attempt < 40; attempt++) {
            final boolean[] laidOut = new boolean[1];
            runOnMainSync(() -> {
                View body = find(main.getWindow().getDecorView(), "Preview message 20");
                laidOut[0] = body != null && body.getHeight() > 0 && !main.getWindow().getDecorView().isLayoutRequested();
            });
            if (laidOut[0]) break;
            android.os.SystemClock.sleep(50);
        }
        final int[] position = new int[1];
        final View[] retained = new View[3];
        runOnMainSync(() -> {
            try {
                java.lang.reflect.Method refresh = MainActivity.class.getDeclaredMethod("refresh");
                refresh.setAccessible(true);
                android.widget.ScrollView scroll = (android.widget.ScrollView) field(main, "chatScroll");
                scroll.scrollTo(0, 300); position[0] = scroll.getScrollY();
                check(position[0] > 0, "Conversation fixture is not scrollable");
                retained[0] = scroll;
                retained[1] = main.findViewById(R.id.conversation_title);
                retained[2] = find(main.getWindow().getDecorView(), "Preview message 1");
                long now = System.currentTimeMillis();
                AppState.BUFFER.add("conversation-control-layout-test", "Control layout test", true,
                    new MessageBuffer.Message("Preview sender", "Incoming refresh test", now + 1000), now, AutoClear.NEVER);
                refresh.invoke(main);
            } catch (ReflectiveOperationException failure) { throw new AssertionError(failure); }
        });
        waitForIdleSync();
        runOnMainSync(() -> {
            android.widget.ScrollView scroll = (android.widget.ScrollView) field(main, "chatScroll");
            check(scroll.getScrollY() == position[0], "Automatic refresh reset the scroll position");
            check(scroll == retained[0] && main.findViewById(R.id.conversation_title) == retained[1],
                "Incoming message rebuilt the reading view");
            check(find(main.getWindow().getDecorView(), "Preview message 1") == retained[2],
                "Incoming message replaced an unchanged message view");
            check(find(main.getWindow().getDecorView(), "Incoming refresh test") != null, "Incoming message was not appended");
            View bottom = main.findViewById(R.id.scroll_to_bottom);
            check(bottom != null && bottom.getContentDescription() != null, "Missing accessible go-to-bottom button");
            bottom.performClick();
        });
        // Let the smooth scroll finish and the buttons return after scrolling settles.
        awaitScrolled(main, (android.widget.ScrollView) retained[0], 1, R.id.scroll_to_top);
        runOnMainSync(() -> {
            android.widget.ScrollView scroll = (android.widget.ScrollView) retained[0];
            check(!scroll.canScrollVertically(1), "Go-to-bottom button did not reach the latest message");
            check(main.findViewById(R.id.scroll_to_bottom).getVisibility() != View.VISIBLE, "Go-to-bottom is shown at the bottom");
            check(main.findViewById(R.id.scroll_to_top).isShown(), "Go-to-top is hidden away from the top");
            main.findViewById(R.id.scroll_to_top).performClick();
        });
        awaitScrolled(main, (android.widget.ScrollView) retained[0], -1, R.id.scroll_to_bottom);
        runOnMainSync(() -> {
            check(((android.widget.ScrollView) retained[0]).getScrollY() == 0, "Go-to-top button did not reach the top");
            check(main.findViewById(R.id.scroll_to_top).getVisibility() != View.VISIBLE, "Go-to-top is shown at the top");
            check(main.findViewById(R.id.scroll_to_bottom).isShown(), "Go-to-bottom is hidden away from the bottom");
        });
    }
    /**
     * A hidden conversation leaves Conversations for Hidden conversations, reached from the row at the end of the
     * list, with no filter chip; unhiding the last one leaves an empty Hidden conversations, and Back returns.
     */
    private void checkHiddenConversations(MainActivity main) {
        String id = "hidden-view-test", name = "Hidden view test";
        long now = System.currentTimeMillis();
        MessageBuffer.Chat chat = new MessageBuffer.Chat(id, name, false);
        try {
            AppState.BUFFER.add(id, name, false, new MessageBuffer.Message("Fictional sender", "Fictional message", now), now, AutoClear.NEVER);
            AppState.setHidden(main, chat, true);
            showConversation(main, null);
            runOnMainSync(() -> {
                View list = main.findViewById(R.id.conversation_list);
                check(find(list, name) == null, "A hidden conversation still shows in Conversations");
                View row = main.findViewById(R.id.hidden_conversations_row);
                check(row != null && row.isShown(), "Conversations has no Hidden conversations row while one is hidden");
                ViewGroup chips = main.findViewById(R.id.filter_chips);
                for (int i = 0; chips != null && i < chips.getChildCount(); i++)
                    check(!String.valueOf(chips.getChildAt(i).getContentDescription()).startsWith(main.getString(R.string.hidden_conversations)),
                        "Hidden conversations is offered as a filter chip");
                row.performClick();
            });
            waitForIdleSync();
            runOnMainSync(() -> {
                check(main.findViewById(R.id.hidden_conversations_back) != null, "Hidden conversations has no Back button");
                check(main.findViewById(R.id.filter_chips) == null, "Hidden conversations shows the mode filter chips");
                check(find(main.findViewById(R.id.conversation_list), name) != null, "Hidden conversations does not list the hidden conversation");
                AppState.setHidden(main, chat, false);
                try {
                    java.lang.reflect.Method refresh = MainActivity.class.getDeclaredMethod("refresh");
                    refresh.setAccessible(true); refresh.invoke(main);
                } catch (ReflectiveOperationException failure) { throw new AssertionError(failure); }
                check(main.findViewById(R.id.hidden_conversations_empty) != null, "Unhiding the last conversation does not empty Hidden conversations");
                main.onBackPressed();
            });
            waitForIdleSync();
            runOnMainSync(() -> {
                check(main.findViewById(R.id.open_control_center) != null, "Back from Hidden conversations does not return to Conversations");
                check(main.findViewById(R.id.hidden_conversations_row) == null, "The Hidden conversations row stays with nothing hidden");
                check(find(main.findViewById(R.id.conversation_list), name) != null, "An unhidden conversation does not return to Conversations");
            });
        } finally {
            AppState.deleteConversation(main, id);
            runOnMainSync(() -> {
                try {
                    java.lang.reflect.Field hidden = MainActivity.class.getDeclaredField("hiddenView");
                    hidden.setAccessible(true); hidden.set(main, false);
                } catch (ReflectiveOperationException failure) { throw new AssertionError(failure); }
            });
            showConversation(main, null);
        }
    }

    private void showConversation(MainActivity main, String id) {
        runOnMainSync(() -> {
            try {
                java.lang.reflect.Field selected = MainActivity.class.getDeclaredField("selected");
                java.lang.reflect.Method render = MainActivity.class.getDeclaredMethod("render");
                selected.setAccessible(true); render.setAccessible(true);
                selected.set(main, id); render.invoke(main);
            } catch (ReflectiveOperationException failure) { throw new AssertionError(failure); }
        });
        waitForIdleSync();
    }

    // ---------------------------------------------------------------- Control center and its pages

    private void checkControlCenter(MainActivity main) {
        ActivityMonitor monitor = addMonitor(ControlCenterActivity.class.getName(), null, false);
        runOnMainSync(() -> main.findViewById(R.id.open_control_center).performClick());
        Activity control = waitForMonitorWithTimeout(monitor, 5000); removeMonitor(monitor);
        check(control != null, "The gear did not open the Control center");
        opened.add(control); waitForIdleSync();
        runOnMainSync(() -> {
            check(control.findViewById(R.id.status_card) != null, "Control center lost its status");
            boolean accessRequired = AppState.prefs(control).getBoolean("master", true) && !PermissionChecks.notificationAccess(control);
            check(!accessRequired || find(control.findViewById(R.id.information_scroll), control.getString(R.string.finish_setup)) == null,
                "Finish setup repeats the missing notification access");
            check(control.findViewById(R.id.process_notifications_switch) instanceof Switch
                && control.findViewById(R.id.replace_notifications_switch) instanceof Switch, "Control center lost its main switches");
            check(find(control.findViewById(R.id.information_scroll), control.getString(R.string.conversations_heading)) == null,
                "Conversations is listed in the Control center");
            // Appearance names the theme, the accent color, and the language.
            String appearance = ControlCenterActivity.appearanceSummary(control);
            check(appearance.endsWith(LanguageSettings.summaryName(control))
                && find(control.findViewById(R.id.tile_appearance), appearance) != null, "Appearance does not name the language");
        });
        runOnMainSync(() -> {
            android.view.ViewGroup information = (android.view.ViewGroup) control.findViewById(R.id.row_about).getParent();
            android.view.View support = control.findViewById(R.id.tile_support);
            check(support.getParent() == information
                && information.indexOfChild(support) > information.indexOfChild(control.findViewById(R.id.row_contact))
                && information.indexOfChild(support) < information.indexOfChild(control.findViewById(R.id.row_about)),
                "Support development must sit between Report or suggest and About");
        });
        int[] ids = {R.id.tile_permissions, R.id.tile_calls, R.id.tile_notifications, R.id.tile_conversation_list,
            R.id.tile_storage, R.id.tile_appearance, R.id.tile_backup, R.id.tile_support,
            R.id.row_features, R.id.row_update_history, R.id.row_privacy, R.id.row_contact, R.id.row_about};
        Class<?>[] pages = {PermissionsActivity.class, CallsActivity.class, SettingsActivity.class, ConversationSettingsActivity.class,
            StorageActivity.class, ThemeActivity.class, BackupActivity.class, SupportActivity.class,
            FeaturesActivity.class, UpdateHistoryActivity.class, PrivacyActivity.class, ContactActivity.class, AboutActivity.class};
        for (int i = 0; i < pages.length; i++) {
            Activity page = openFrom(control, ids[i], pages[i]);
            runOnMainSync(() -> check(page.findViewById(R.id.information_back) != null
                && page.findViewById(R.id.information_scroll) != null, "Destination lost its page frame: " + page.getClass().getSimpleName()));
            if (page instanceof SettingsActivity) checkNotificationsPage(page);
            if (page instanceof StorageActivity) checkStoragePage(page);
            if (page instanceof ThemeActivity) checkAppearancePage(page);
            if (page instanceof BackupActivity) checkBackupPage(page);
            if (page instanceof CallsActivity) checkCallsPage(page);
            if (page instanceof ConversationSettingsActivity) checkConversationListPage(page);
            runOnMainSync(() -> page.findViewById(R.id.information_back).performClick());
            waitForIdleSync();
            check(page.isFinishing(), "Back did not leave " + page.getClass().getSimpleName());
        }
        runOnMainSync(control::finish);
        waitForIdleSync();
    }

    private Activity openFrom(Activity from, int id, Class<?> page) {
        ActivityMonitor destination = addMonitor(page.getName(), null, false);
        runOnMainSync(() -> {
            View item = from.findViewById(id);
            check(item != null && item.isClickable(), "Missing destination: " + page.getSimpleName());
            check(item.performClick(), "Cannot open " + page.getSimpleName());
        });
        Activity opened = waitForMonitorWithTimeout(destination, 5000); removeMonitor(destination);
        check(opened != null, "Destination did not open: " + page.getSimpleName());
        this.opened.add(opened); waitForIdleSync();
        return opened;
    }

    private void checkNotificationsPage(Activity page) {
        runOnMainSync(() -> {
            View root = page.findViewById(R.id.information_scroll);
            check(page.findViewById(R.id.notification_action_configure) instanceof Switch
                && page.findViewById(R.id.notification_action_open_line) instanceof Switch, "Notification button switches missing");
            check(page.findViewById(R.id.sticker_images_switch) instanceof Switch, "Sticker images switch missing");
            // The buttons can be reordered; the handles also offer Move up and Move down without dragging.
            android.content.SharedPreferences prefs = AppState.prefs(page);
            String originalOrder = prefs.getString(NotificationActions.KEY, null);
            try {
                prefs.edit().remove(NotificationActions.KEY).commit();
                ((SettingsActivity) page).rebuild();
                LinearLayout list = page.findViewById(R.id.notification_action_list);
                View configureHandle = page.findViewById(R.id.notification_action_configure_handle);
                check(list != null && configureHandle != null && page.findViewById(R.id.notification_action_open_line_handle) != null,
                    "Notification button handles missing");
                checkReorderActions(configureHandle, false, true);
                checkReorderActions(page.findViewById(R.id.notification_action_open_line_handle), true, false);
                check(configureHandle.performAccessibilityAction(R.id.action_move_down, null), "Move down was not offered");
                check("open_line,configure".equals(prefs.getString(NotificationActions.KEY, null)), "Moved button order was not saved");
                View firstRow = list.getChildAt(0);
                check(firstRow.findViewById(R.id.notification_action_open_line) != null, "List did not follow the new order");
                checkReorderActions(page.findViewById(R.id.notification_action_configure_handle), true, false);
                check(page.findViewById(R.id.notification_action_configure_handle).performAccessibilityAction(R.id.action_move_up, null)
                    && NotificationActions.DEFAULT.equals(prefs.getString(NotificationActions.KEY, null)), "Move up did not restore the order");
            } finally {
                if (originalOrder != null) prefs.edit().putString(NotificationActions.KEY, originalOrder).commit();
                else prefs.edit().remove(NotificationActions.KEY).commit();
                ((SettingsActivity) page).rebuild();
            }
            for (int row : new int[] {R.id.settings_duplicate_filter, R.id.settings_notification_auto_clear, R.id.notification_settings_row})
                check(page.findViewById(row) != null && page.findViewById(row).isClickable(), "Notifications row missing: " + row);
            check(find(root, page.getString(R.string.duplicate_message_window_value,
                Integer.toString(DuplicateMessageSettings.value(page)))) != null, "Duplicate-message window is missing");
            check(page.findViewById(R.id.duplicate_message_window) == null, "Duplicate-message field remained on the page");
            check(page.findViewById(R.id.theme_system) == null && page.findViewById(R.id.settings_language) == null,
                "Appearance controls remained in Notifications");
        });
        Activity layout = openFrom(page, R.id.settings_notification_layout, NotificationLayoutActivity.class);
        runOnMainSync(() -> {
            check(layout.findViewById(R.id.layout_native_preview) != null && layout.findViewById(R.id.layout_aligned_preview) != null,
                "Notification layout previews missing");
            Checkable nativeOption = layout.findViewById(R.id.layout_native_option), alignedOption = layout.findViewById(R.id.layout_aligned_option);
            check(nativeOption != null && alignedOption != null, "Notification layout options missing");
            check(nativeOption.isChecked() != alignedOption.isChecked(), "Notification layout selection is ambiguous");
            View rendererSection = layout.findViewById(R.id.custom_style_section);
            Checkable bigText = layout.findViewById(R.id.custom_style_big_text), inbox = layout.findViewById(R.id.custom_style_inbox),
                remoteViews = layout.findViewById(R.id.custom_style_remote_views);
            check(rendererSection != null && bigText != null && inbox != null && remoteViews != null, "Custom aligned renderer options missing");
            check((rendererSection.getVisibility() == View.VISIBLE) == alignedOption.isChecked(),
                "Custom renderer options visibility does not match aligned selection");
            check((bigText.isChecked() ? 1 : 0) + (inbox.isChecked() ? 1 : 0) + (remoteViews.isChecked() ? 1 : 0) == 1,
                "Custom aligned renderer selection is ambiguous");
            layout.finish();
        });
        waitForIdleSync();
    }

    private void checkStoragePage(Activity page) {
        runOnMainSync(() -> {
            for (int row : new int[] {R.id.settings_message_limit, R.id.settings_preview_storage, R.id.settings_preview_auto_clear})
                check(page.findViewById(row) != null && page.findViewById(row).isClickable(), "Storage row missing: " + row);
            check(page.findViewById(R.id.allow_screenshots) instanceof Switch, "Allow screenshots switch missing");
            check(page.findViewById(R.id.screenshot_hint) instanceof Switch, "Screenshot hint switch missing");
            check(find(page.findViewById(R.id.information_scroll), page.getString(SettingSheets.AUTO_CLEAR_LABELS[
                SettingSheets.autoClearIndex(RetentionSettings.previewValue(page))])) != null, "Auto-clear value is missing");
        });
    }

    private void checkAppearancePage(Activity page) {
        runOnMainSync(() -> {
            int selectedThemes = 0;
            for (int theme : new int[] {R.id.theme_white, R.id.theme_dark, R.id.theme_system}) {
                check(page.findViewById(theme) instanceof Checkable, "Theme mode option missing");
                if (((Checkable) page.findViewById(theme)).isChecked()) selectedThemes++;
            }
            check(selectedThemes == 1, "Theme mode selection is ambiguous");
            int selectedColors = 0;
            for (int color : new int[] {R.id.color_blue, R.id.color_gray, R.id.color_green, R.id.color_yellow}) {
                check(page.findViewById(color) instanceof Checkable, "Accent color option missing");
                if (((Checkable) page.findViewById(color)).isChecked()) selectedColors++;
            }
            check(selectedColors == 1, "Accent color selection is ambiguous");
            check(page.findViewById(R.id.settings_language) != null, "Language row missing from Appearance");
        });
        Activity icons = openFrom(page, R.id.settings_app_icon, AppIconActivity.class);
        runOnMainSync(() -> {
            int[] layouts = {R.id.app_icon_1, R.id.app_icon_2, R.id.app_icon_3, R.id.app_icon_4, R.id.app_icon_5, R.id.app_icon_6,
                R.id.app_icon_7, R.id.app_icon_8, R.id.app_icon_9};
            for (int option : layouts) check(icons.findViewById(option) instanceof Checkable, "App icon layout option missing");
            int[] colors = {R.id.app_icon_color_green, R.id.app_icon_color_blue, R.id.app_icon_color_yellow, R.id.app_icon_color_orange,
                R.id.app_icon_color_brown, R.id.app_icon_color_gray, R.id.app_icon_color_black, R.id.app_icon_color_white};
            for (int color : colors) {
                View option = icons.findViewById(color);
                check(option instanceof Checkable, "App icon color option missing");
                check(findImage(option) != null, "App icon color preview missing");
            }
            int originalIcon = AppIconSettings.appliedIcon(icons); String originalColor = AppIconSettings.appliedColor(icons);
            icons.findViewById(R.id.app_icon_2).performClick();
            icons.findViewById(R.id.app_icon_color_orange).performClick();
            check(((Checkable) icons.findViewById(R.id.app_icon_2)).isChecked()
                && ((Checkable) icons.findViewById(R.id.app_icon_color_orange)).isChecked(), "App icon choice was not selected");
            icons.findViewById(R.id.app_icon_color_brown).performClick();
            check(AppIconSettings.icon(icons) == 2 && AppIconSettings.color(icons).equals("brown")
                && AppIconSettings.appliedIcon(icons) == 2 && AppIconSettings.appliedColor(icons).equals("brown"),
                "Brown app icon selection was not applied immediately");
            for (int position = 1; position < layouts.length; position++) {
                int[] previous = new int[2], current = new int[2];
                icons.findViewById(layouts[position - 1]).getLocationOnScreen(previous);
                icons.findViewById(layouts[position]).getLocationOnScreen(current);
                check(previous[1] < current[1] || previous[1] == current[1] && previous[0] < current[0],
                    "Icon choices do not follow the requested artwork order");
            }
            for (int icon : new int[] {1, 2, 3, 6, 7, 8, 9, 10, 11})
                for (String color : new String[] {"green", "blue", "yellow", "orange", "brown", "gray", "black", "white"}) {
                    android.graphics.Bitmap bitmap = android.graphics.BitmapFactory.decodeResource(
                        icons.getResources(), AppIconSettings.resource(icon, color));
                    check(android.graphics.Color.alpha(bitmap.getPixel(0, 0)) == 0, "App icon preview retained its corner background");
                }
            PackageManager packageManager = icons.getPackageManager();
            String aliasPackage = AppIconSettings.class.getPackage().getName();
            ComponentName selectedAlias = new ComponentName(icons.getPackageName(), aliasPackage + ".Icon2Brown");
            AppIconSettings.apply(icons);
            check(packageManager.getComponentEnabledSetting(selectedAlias) == PackageManager.COMPONENT_ENABLED_STATE_ENABLED,
                "Selected launcher alias was not enabled");
            for (int icon : new int[] {1, 2, 3, 6, 7, 8, 9, 10, 11})
                for (String suffix : new String[] {"Green", "Blue", "Yellow", "Orange", "Brown", "Gray", "Black", "White"}) {
                    ComponentName alias = new ComponentName(icons.getPackageName(), aliasPackage + ".Icon" + icon + suffix);
                    int state = packageManager.getComponentEnabledSetting(alias);
                    boolean enabled = state == PackageManager.COMPONENT_ENABLED_STATE_ENABLED
                        || state == PackageManager.COMPONENT_ENABLED_STATE_DEFAULT && icon == 1 && suffix.equals("Green");
                    check(enabled == alias.equals(selectedAlias), "Launcher retained an unselected icon: " + alias);
                }
            AppIconSettings.set(icons, keepDefaultIcon ? 1 : originalIcon, keepDefaultIcon ? "green" : originalColor);
            AppIconSettings.apply(icons);
            icons.finish();
        });
        waitForIdleSync();
    }

    private void checkBackupPage(Activity page) {
        runOnMainSync(() -> {
            check(page.findViewById(R.id.export_backup_tile) != null && page.findViewById(R.id.import_backup_tile) != null,
                "Backup operations missing from Backup & data");
            check(page.findViewById(R.id.reset_controls_row) != null && page.findViewById(R.id.clear_all_previews_row) != null,
                "Data actions missing from Backup & data");
        });
        for (int tile : new int[] {R.id.export_backup_tile, R.id.import_backup_tile}) {
            runOnMainSync(() -> check(page.findViewById(tile).performClick(), "Backup action cannot be opened"));
            waitForIdleSync();
            runOnMainSync(() -> {
                try {
                    java.lang.reflect.Field controllerField = BackupActivity.class.getDeclaredField("backups"); controllerField.setAccessible(true);
                    Object controller = controllerField.get(page);
                    java.lang.reflect.Field dialogField = BackupActions.class.getDeclaredField("selectionDialog"); dialogField.setAccessible(true);
                    AlertDialog dialog = (AlertDialog) dialogField.get(controller);
                    View root = dialog.getWindow().getDecorView();
                    for (int option : new int[] {R.string.backup_app_settings, R.string.backup_conversation_settings, R.string.backup_all, R.string.backup_include_previews})
                        check(find(root, page.getString(option)) != null, "Backup selector missing option");
                    Switch previews = root.findViewById(R.id.backup_include_previews);
                    check(previews != null && !previews.isChecked(), "Message previews must be opt-in");
                    previews.performClick(); check(previews.isChecked(), "Cannot select previews");
                    root.findViewById(android.R.id.button2).performClick();
                } catch (ReflectiveOperationException failure) { throw new AssertionError(failure); }
            });
            waitForIdleSync();
        }
    }

    private static void checkReorderActions(View handle, boolean up, boolean down) {
        check(handle.isImportantForAccessibility() && handle.getContentDescription() != null,
            "Reorder handle is hidden from accessibility services or unnamed");
        boolean hasUp = false, hasDown = false;
        for (android.view.accessibility.AccessibilityNodeInfo.AccessibilityAction action :
                handle.createAccessibilityNodeInfo().getActionList()) {
            if (action.getId() == R.id.action_move_up) hasUp = handle.getResources().getText(R.string.move_up).equals(action.getLabel());
            if (action.getId() == R.id.action_move_down) hasDown = handle.getResources().getText(R.string.move_down).equals(action.getLabel());
        }
        check(hasUp == up && hasDown == down, "Reorder handle does not advertise the available moves");
    }

    private void checkCallsPage(Activity page) {
        android.content.SharedPreferences prefs = AppState.prefs(page);
        boolean hadCalls = prefs.contains(CallAlerts.PREF), original = CallAlerts.enabled(page);
        try {
            runOnMainSync(() -> {
                check(page.findViewById(R.id.call_popups_switch) instanceof Switch, "Call pop-up switch missing");
                check(page.findViewById(R.id.call_popups_learn_more) != null, "Call pop-up details missing");
                check((page.findViewById(R.id.call_button_order) != null) == original, "Call options do not follow the switch");
                if (!original) page.findViewById(R.id.call_popups_switch).performClick();
            });
            waitForIdleSync();
            runOnMainSync(() -> {
                check(page.findViewById(R.id.call_lock_notification_option) instanceof Checkable
                    && page.findViewById(R.id.call_lock_full_screen_option) instanceof Checkable, "Lock screen choices missing");
                check(((Checkable) page.findViewById(R.id.call_lock_notification_option)).isChecked()
                    != ((Checkable) page.findViewById(R.id.call_lock_full_screen_option)).isChecked(), "Lock screen choice is ambiguous");
                check(page.findViewById(R.id.call_button_order) != null, "Button order missing");
                boolean full = CallAlerts.fullScreenChosen(page);
                int[] gestures = {R.id.call_answer_tap_option, R.id.call_answer_swipe_option, R.id.call_answer_center_option};
                String[] values = {CallRules.GESTURE_TAP, CallRules.GESTURE_UP, CallRules.GESTURE_CENTER};
                for (int i = 0; i < gestures.length; i++) {
                    View option = page.findViewById(gestures[i]);
                    check((option != null) == full, "Button gestures must follow the full-screen call screen");
                    if (full) check(((Checkable) option).isChecked() == values[i].equals(CallAlerts.gesture(page)), "Button gesture does not show the saved choice");
                }
            });
            String originalOrder = prefs.getString(CallAlerts.BUTTON_ORDER_PREF, null), before = CallAlerts.buttonOrder(page);
            try {
                dragCallButton(page, 0, 0, 1);
                check(CallAlerts.buttonOrder(page).equals(before), "Moving a call button up or down must not reorder it");
                dragCallButton(page, 0, 2, 0);
                check(CallAlerts.buttonOrder(page).equals(CallRules.move(before, 0, 2)), "Dragging the first call button to the end did not save the order");
                dragCallButton(page, 2, -2, 0);
                check(CallAlerts.buttonOrder(page).equals(before), "Dragging the last call button to the start did not save the order");
            } finally {
                if (originalOrder != null) prefs.edit().putString(CallAlerts.BUTTON_ORDER_PREF, originalOrder).commit();
                else prefs.edit().remove(CallAlerts.BUTTON_ORDER_PREF).commit();
            }
        } finally {
            if (hadCalls) prefs.edit().putBoolean(CallAlerts.PREF, original).commit();
            else prefs.edit().remove(CallAlerts.PREF).commit();
        }
    }

    /** Drags a button of the Button order row by its own width and height, times {@code right} and {@code below}. */
    private void dragCallButton(Activity page, int place, int right, int below) {
        runOnMainSync(() -> {
            View cell = ((ViewGroup) ((ViewGroup) page.findViewById(R.id.call_button_order)).getChildAt(0)).getChildAt(place);
            check(cell.getWidth() > 0, "Call buttons are not laid out");
            int[] at = new int[2];
            cell.getLocationOnScreen(at);
            long down = android.os.SystemClock.uptimeMillis();
            for (int step = 0; step <= 9; step++) {
                int action = step == 0 ? android.view.MotionEvent.ACTION_DOWN : step == 9 ? android.view.MotionEvent.ACTION_UP : android.view.MotionEvent.ACTION_MOVE;
                float part = Math.min(step, 8) / 8f;
                android.view.MotionEvent event = android.view.MotionEvent.obtain(down, down + step * 16L, action,
                    at[0] + cell.getWidth() * (0.5f + right * part), at[1] + cell.getHeight() * (0.5f + below * part), 0);
                event.offsetLocation(-at[0], -at[1]);
                cell.dispatchTouchEvent(event);
                event.recycle();
            }
        });
        waitForIdleSync();
    }

    private void checkConversationListPage(Activity page) {
        android.content.SharedPreferences prefs = AppState.prefs(page);
        boolean originalCompact = prefs.getBoolean(MainActivity.VIEW_KEY, true);
        String originalMotion = prefs.getString(ModeMenuMotions.KEY, null);
        String originalStyle = prefs.getString(ModeIcons.KEY, null);
        int originalRows = prefs.getInt(ConversationSettingsActivity.PINNED_ROWS_KEY, 0);
        try {
            checkPinnedPreview(page);
            runOnMainSync(() -> {
                check(((ViewGroup) page.findViewById(R.id.mode_icon_preview)).getChildCount() > 0, "Conversation list preview is empty");
                ViewGroup styles = page.findViewById(R.id.mode_icon_section);
                check(styles != null && styles.getChildCount() == ModeIconStyles.ALL.length, "Mode icon styles missing");
                int checked = 0;
                for (int i = 0; i < styles.getChildCount(); i++) if (((Checkable) styles.getChildAt(i)).isChecked()) checked++;
                check(checked == 1, "Mode icon style selection is ambiguous");
                for (int row : new int[] {R.id.conversation_sort_row, R.id.mode_icon_position_section, R.id.date_time_format_row})
                    check(page.findViewById(row) != null && page.findViewById(row).isClickable(), "Conversation list row missing: " + row);
                check(page.findViewById(R.id.scroll_buttons_switch) instanceof Switch, "Scroll buttons switch missing");

                // View type: two picture tiles, one selected, each saving its choice.
                check(page.findViewById(R.id.view_type_options) != null, "View type missing");
                Checkable compactTile = page.findViewById(R.id.view_type_compact), detailedTile = page.findViewById(R.id.view_type_detailed);
                check(compactTile != null && detailedTile != null && compactTile.isChecked() == originalCompact
                    && detailedTile.isChecked() != originalCompact, "View type tiles do not show the saved choice");
                ((View) detailedTile).performClick();
                check(!prefs.getBoolean(MainActivity.VIEW_KEY, true) && detailedTile.isChecked() && !compactTile.isChecked(),
                    "Detailed tile did not save");
                ((View) compactTile).performClick();
                check(prefs.getBoolean(MainActivity.VIEW_KEY, false) && compactTile.isChecked(), "Compact tile did not save");

                // Card while changing mode: three animated tiles, one selected, each saving its choice.
                int[] motionTiles = {R.id.mode_menu_motion_float, R.id.mode_menu_motion_scroll, R.id.mode_menu_motion_stay};
                int selected = 0;
                for (int i = 0; i < motionTiles.length; i++) {
                    Checkable tile = page.findViewById(motionTiles[i]);
                    check(tile != null, "Card motion tile missing: " + ModeMenuMotions.ALL[i]);
                    if (tile.isChecked()) { selected++; check(ModeMenuMotions.ALL[i].equals(ModeIcons.menuMotion(page)), "Wrong card motion tile selected"); }
                    check(((View) tile).getContentDescription() != null && ((View) tile).getContentDescription().length() > 0,
                        "Card motion tile has no description");
                }
                check(selected == 1, "Card motion selection is ambiguous");
                for (int i = 0; i < motionTiles.length; i++) {
                    page.findViewById(motionTiles[i]).performClick();
                    check(ModeMenuMotions.ALL[i].equals(ModeIcons.menuMotion(page)) && ((Checkable) page.findViewById(motionTiles[i])).isChecked(),
                        "Card motion tile did not save");
                }
            });
            checkModeMenuTry(page);
        } finally {
            android.content.SharedPreferences.Editor restore = prefs.edit().putBoolean(MainActivity.VIEW_KEY, originalCompact);
            if (originalMotion != null) restore.putString(ModeMenuMotions.KEY, originalMotion); else restore.remove(ModeMenuMotions.KEY);
            if (originalStyle != null) restore.putString(ModeIcons.KEY, originalStyle); else restore.remove(ModeIcons.KEY);
            if (originalRows > 0) restore.putInt(ConversationSettingsActivity.PINNED_ROWS_KEY, originalRows);
            else restore.remove(ConversationSettingsActivity.PINNED_ROWS_KEY);
            restore.commit();
        }
    }

    /**
     * The preview pins under the app bar once it scrolls up there, follows each change, collapses to a strip,
     * and is pushed away at Card while changing mode, so it is gone at the end of the page and at the top.
     */
    private void checkPinnedPreview(Activity page) {
        android.widget.ScrollView scroll = page.findViewById(R.id.information_scroll);
        View area = page.findViewById(R.id.information_pinned);
        runOnMainSync(() -> {
            check(area != null && area.getVisibility() != View.VISIBLE, "Preview is pinned at the top of the page");
            scroll.scrollTo(0, contentTop(scroll, page.findViewById(R.id.mode_icon_section)) - scroll.getHeight() / 2);
        });
        settle();
        runOnMainSync(() -> {
            check(area.getVisibility() == View.VISIBLE, "Preview did not pin under the app bar");
            ViewGroup rows = page.findViewById(R.id.pinned_preview_rows);
            View toggle = page.findViewById(R.id.pinned_preview_toggle);
            check(toggle.getVisibility() == View.VISIBLE && rows.getVisibility() == View.VISIBLE, "Pinned preview has no rows or button");
            // Unless resized, as many rows as fit in half the window's height, and always at least one.
            boolean automatic = !AppState.prefs(page).contains(ConversationSettingsActivity.PINNED_ROWS_KEY);
            int shown = pinnedRowsShown(rows);
            check(shown >= 1, "Pinned preview shows no row");
            if (automatic) check(shown == 1 || area.getHeight() <= scroll.getHeight() / 2,
                "Pinned preview is " + area.getHeight() + " px, more than half of " + scroll.getHeight() + " px");
            if (automatic && shown < (rows.getChildCount() + 1) / 2) {
                View next = rows.getChildAt(shown * 2);
                check(area.getHeight() + next.getMeasuredHeight() > scroll.getHeight() / 2 || next.getMeasuredHeight() == 0,
                    "Pinned preview left out a row that fits");
            }
            // The handle's actions change the size, one row at a time, and save it.
            View handle = page.findViewById(R.id.pinned_preview_handle);
            check(handle != null && handle.getVisibility() == View.VISIBLE, "Pinned preview has no resize handle");
            int action = shown > 1 ? R.id.action_show_fewer : R.id.action_show_more;
            int expected = shown > 1 ? shown - 1 : Math.min(2, (rows.getChildCount() + 1) / 2);
            check(handle.performAccessibilityAction(action, null), "Resize handle refused its action");
            check(pinnedRowsShown(rows) == expected
                && AppState.prefs(page).getInt(ConversationSettingsActivity.PINNED_ROWS_KEY, 0) == expected, "Resizing did not show or save the rows");
            handle.performAccessibilityAction(action == R.id.action_show_fewer ? R.id.action_show_more : R.id.action_show_fewer, null);
            check(pinnedRowsShown(rows) == shown, "Resizing back did not restore the rows");
            // A change below shows in the pinned copy at once.
            View before = rows.getChildAt(0);
            ViewGroup styles = page.findViewById(R.id.mode_icon_section);
            for (int i = 0; i < styles.getChildCount(); i++)
                if (!((Checkable) styles.getChildAt(i)).isChecked()) { styles.getChildAt(i).performClick(); break; }
            check(rows.getChildAt(0) != before, "Pinned preview did not follow the icon style");
            CharSequence collapse = toggle.getContentDescription();
            toggle.performClick();
            check(rows.getVisibility() == View.GONE && page.findViewById(R.id.pinned_preview_icons).getVisibility() == View.VISIBLE
                && !collapse.equals(toggle.getContentDescription()), "Pinned preview did not collapse");
            toggle.performClick();
            check(rows.getVisibility() == View.VISIBLE, "Pinned preview did not expand");
        });
        checkViewTypeKeepsPosition(page);
        runOnMainSync(() -> scroll.scrollTo(0, scroll.getChildAt(0).getHeight()));
        settle();
        runOnMainSync(() -> {
            check(area.getVisibility() != View.VISIBLE, "Pinned preview was not pushed away at the end of the page");
            scroll.scrollTo(0, 0);
        });
        settle();
        runOnMainSync(() -> check(area.getVisibility() != View.VISIBLE, "Preview stayed pinned after scrolling back"));
    }

    /** Switching between Compact and Detailed leaves the options below the preview where they were. */
    private void checkViewTypeKeepsPosition(Activity page) {
        boolean compact = AppState.prefs(page).getBoolean(MainActivity.VIEW_KEY, true);
        View marker = page.findViewById(R.id.mode_icon_section);
        int[] at = new int[2];
        int[] start = new int[1];
        runOnMainSync(() -> { marker.getLocationOnScreen(at); start[0] = at[1]; });
        for (int tile : compact ? new int[] {R.id.view_type_detailed, R.id.view_type_compact} : new int[] {R.id.view_type_compact, R.id.view_type_detailed}) {
            runOnMainSync(() -> page.findViewById(tile).performClick());
            settle();
            runOnMainSync(() -> {
                marker.getLocationOnScreen(at);
                check(Math.abs(at[1] - start[0]) <= 1, "Changing the view type moved the options by " + (at[1] - start[0]) + " px");
            });
        }
    }

    private static int pinnedRowsShown(ViewGroup rows) {
        int shown = 0;
        for (int i = 0; i < rows.getChildCount(); i += 2) if (rows.getChildAt(i).getVisibility() == View.VISIBLE) shown++;
        return shown;
    }

    private void settle() { android.os.SystemClock.sleep(400); waitForIdleSync(); }

    private static int contentTop(android.widget.ScrollView scroll, View view) {
        int top = 0;
        for (View at = view; at != null && at != scroll; at = at.getParent() instanceof View ? (View) at.getParent() : null) top += at.getTop();
        return top;
    }

    /** Try it opens the real menu on fictional conversations by itself, and choices there are not saved. */
    private void checkModeMenuTry(Activity page) {
        java.util.Set<String> before = new java.util.HashSet<>(AppState.prefs(page).getAll().keySet());
        Activity trial = openFrom(page, R.id.mode_menu_try, ModeMenuTryActivity.class);
        android.os.SystemClock.sleep(1500);
        waitForIdleSync();
        runOnMainSync(() -> {
            ModeMenu menu = (ModeMenu) tryField(trial, "menu");
            check(menu != null && menu.isOpen() && menu.view().isAttachedToWindow(), "Try it did not open the menu");
            View sheet = menu.view().findViewById(R.id.mode_menu_sheet);
            check(sheet != null, "Try it menu has no sheet");
            // Choose a mode other than the selected one.
            ViewGroup rows = (ViewGroup) sheet;
            for (int i = 0; i < rows.getChildCount(); i++)
                if (rows.getChildAt(i) instanceof Checkable && !((Checkable) rows.getChildAt(i)).isChecked()) { rows.getChildAt(i).performClick(); break; }
        });
        android.os.SystemClock.sleep(800);
        waitForIdleSync();
        runOnMainSync(() -> {
            check(tryField(trial, "menu") == null, "Try it menu did not close");
            check(!((java.util.Map<?, ?>) tryField(trial, "modes")).isEmpty(), "Try it did not show the chosen mode");
            check(before.equals(AppState.prefs(trial).getAll().keySet()), "Try it saved a setting");
            trial.finish();
        });
        waitForIdleSync();
    }

    private static Object tryField(Activity trial, String name) {
        try {
            java.lang.reflect.Field field = ModeMenuTryActivity.class.getDeclaredField(name);
            field.setAccessible(true); return field.get(trial);
        } catch (ReflectiveOperationException failure) { throw new AssertionError(failure); }
    }

    private void checkBackupStorageScopes(Activity activity) {
        runOnMainSync(() -> {
            android.content.Context isolated = new android.content.ContextWrapper(activity) {
                @Override public android.content.SharedPreferences getSharedPreferences(String name, int mode) {
                    return getBaseContext().getSharedPreferences("backup-scope-test", mode);
                }
            };
            android.content.SharedPreferences prefs = AppState.prefs(isolated);
            String id = "c".repeat(64);
            try {
                prefs.edit().clear().putString("language", "en-US").putBoolean("master", true)
                    .putBoolean("replace", false).putInt("mode:" + id, 2).apply();
                ConversationBackup.Data data = new ConversationBackup.Data();
                data.appIcon = AppIconSettings.appliedIcon(activity);
                data.appIconColor = AppIconSettings.appliedColor(activity);
                data.localPreviewStorage = PreviewStorage.local(activity);
                data.messageLimit = MessageLimitSettings.value(activity);
                data.sections = ConversationBackup.APP_SETTINGS; data.language = "zh-TW"; data.color = "blue";
                data.notificationLayout = "aligned";
                data.customLayoutStyle = "inbox";
                data.callPopups = true; data.callFullScreen = false; data.callButtonOrder = "AID"; data.stickerImages = true; data.callGesture = "center";
                data.conversationSort = 2; data.oldestMessageFirst = false; data.allowScreenshots = false; data.screenshotHint = false;
                ConversationBackup.Entry entry = new ConversationBackup.Entry(new MessageBuffer.Chat(id, "Backup scope test", false));
                entry.configured = true; entry.mode = 1; data.entries.add(entry);
                BackupStorage.merge(isolated, data);
                check(prefs.getString("language", "").equals("zh-TW")
                    && prefs.getString("notification_layout", "").equals("aligned")
                    && prefs.getString("custom_layout_style", "").equals("inbox"), "App settings were not imported");
                check(prefs.getInt("mode:" + id, -1) == 2, "App-only import overwrote conversation settings");
                check(CallAlerts.gesture(isolated).equals("center"), "Call button gesture was not imported");
                check(CallAlerts.enabled(isolated) && !CallAlerts.fullScreenChosen(isolated) && CallAlerts.buttonOrder(isolated).equals("AID")
                    && StickerImages.enabled(isolated) && prefs.getInt(MainActivity.SORT_KEY, 0) == 2
                    && prefs.getInt(MainActivity.MESSAGE_SORT_KEY, 1) == 0 && !prefs.getBoolean(ScreenshotSettings.KEY, true)
                    && !prefs.getBoolean(ScreenshotSettings.HINT_KEY, true), "Call, sticker image, sort, or screenshot settings were not imported");
                ConversationBackup.Data saved = BackupStorage.snapshot(isolated, ConversationBackup.APP_SETTINGS);
                check(saved.callGesture.equals("center"), "Call button gesture was not exported");
                check(saved.callPopups && !saved.callFullScreen && saved.callButtonOrder.equals("AID") && saved.stickerImages
                    && saved.conversationSort == 2 && !saved.oldestMessageFirst && !saved.allowScreenshots && !saved.screenshotHint,
                    "Call, sticker image, sort, or screenshot settings were not exported");
                data.hasCallGesture = false; data.callGesture = "tap";
                data.hasCallStickerSortScreenshot = false; data.callPopups = false; data.stickerImages = false; data.allowScreenshots = true;
                BackupStorage.merge(isolated, data);
                check(CallAlerts.gesture(isolated).equals("center") && CallAlerts.enabled(isolated) && StickerImages.enabled(isolated) && !prefs.getBoolean(ScreenshotSettings.KEY, true),
                    "An older backup overwrote settings it does not have");
                data.sections = ConversationBackup.CONVERSATION_SETTINGS;
                data.language = "en-US"; data.color = "yellow"; data.process = false; data.replace = true;
                BackupStorage.merge(isolated, data);
                check(prefs.getInt("mode:" + id, -1) == 1, "Conversation settings were not imported");
                check(prefs.getString("language", "").equals("zh-TW") && prefs.getBoolean("master", false)
                    && !prefs.getBoolean("replace", true) && prefs.getString("color", "").equals("blue"), "Conversation-only import overwrote app settings");
                prefs.edit().putBoolean("notification_action_configure", false).putBoolean("notification_action_open_line", false)
                    .putInt("app_icon", 7).putString("app_icon_color", "yellow").putBoolean("pinned:" + id, true)
                    .putBoolean("hidden:" + id, true).putInt("premute:" + id, 1).apply();
                data.sections = ConversationBackup.APP_SETTINGS | ConversationBackup.CONVERSATION_SETTINGS;
                data.sourceVersion = 6;
                data.process = true;
                BackupStorage.merge(isolated, ConversationBackup.select(data, data.sections));
                check(!prefs.getBoolean("notification_action_configure", true) && !prefs.getBoolean("notification_action_open_line", true)
                    && prefs.getInt("app_icon", 0) == 7 && "yellow".equals(prefs.getString("app_icon_color", "")),
                    "Legacy import changed action buttons or icon");
                check(prefs.getBoolean("pinned:" + id, false) && prefs.getBoolean("hidden:" + id, false)
                    && prefs.getInt("premute:" + id, -1) == 1, "Legacy import lost conversation controls");
                data.sourceVersion = 20;
                data.sections = ConversationBackup.CONVERSATION_SETTINGS;
                BackupStorage.merge(isolated, data);
                check(!prefs.contains("pinned:" + id) && !prefs.contains("hidden:" + id) && !prefs.contains("premute:" + id),
                    "Explicit off values in a newer backup were ignored");
                ConversationBackup.Data snapshot = BackupStorage.snapshot(isolated, ConversationBackup.CONVERSATION_SETTINGS);
                check(snapshot.sections == ConversationBackup.CONVERSATION_SETTINGS, "Snapshot ignored section selection");
                for (ConversationBackup.Entry item : snapshot.entries) check(item.chat.messages.isEmpty(), "Settings-only export leaked messages");
            } finally { prefs.edit().clear().apply(); }
        });
    }

    // ---------------------------------------------------------------- sheets and language

    /** Every list row sits in a swipe-to-delete wrapper and offers Delete conversation to screen readers. */
    private void checkSwipeToDelete(MainActivity main) {
        showConversation(main, null);
        runOnMainSync(() -> {
            ViewGroup list = main.findViewById(R.id.conversation_list);
            int rows = 0;
            for (int i = 0; i < list.getChildCount(); i++) {
                View child = list.getChildAt(i);
                if (child.getId() != R.id.conversation_swipe_row) continue;
                rows++;
                View row = ((ViewGroup) child).getChildAt(1);
                check(row.getTranslationX() == 0, "A conversation row is left swiped aside");
                android.view.accessibility.AccessibilityNodeInfo info = row.createAccessibilityNodeInfo();
                boolean offered = false;
                for (android.view.accessibility.AccessibilityNodeInfo.AccessibilityAction action : info.getActionList())
                    if (action.getId() == R.id.delete_conversation_action
                            && main.getString(R.string.delete_conversation).contentEquals(action.getLabel())) offered = true;
                check(offered, "A conversation row does not offer Delete conversation to screen readers");
            }
            check(rows > 0, "Conversation rows are not swipeable");
        });
        // Long press set to Show actions: the row says so to screen readers, and the sheet offers Pin and Delete.
        android.content.SharedPreferences prefs = AppState.prefs(main);
        String original = prefs.getString(RowGestures.LONG_PRESS_KEY, null);
        AlertDialog[] shown = new AlertDialog[1];
        try {
            prefs.edit().putString(RowGestures.LONG_PRESS_KEY, RowGestures.ACTIONS).commit();
            showConversation(main, null);
            runOnMainSync(() -> {
                ViewGroup list = main.findViewById(R.id.conversation_list);
                View row = null;
                for (int i = 0; i < list.getChildCount() && row == null; i++)
                    if (list.getChildAt(i).getId() == R.id.conversation_swipe_row) row = ((ViewGroup) list.getChildAt(i)).getChildAt(1);
                boolean labelled = false;
                for (android.view.accessibility.AccessibilityNodeInfo.AccessibilityAction action : row.createAccessibilityNodeInfo().getActionList())
                    if (action.getId() == android.view.accessibility.AccessibilityNodeInfo.ACTION_LONG_CLICK
                            && main.getString(R.string.gesture_actions).contentEquals(action.getLabel())) labelled = true;
                check(labelled, "Long press set to Show actions is not offered to screen readers");
                try {
                    java.lang.reflect.Method method = MainActivity.class.getDeclaredMethod("conversationActions", MessageBuffer.Chat.class);
                    method.setAccessible(true);
                    shown[0] = (AlertDialog) method.invoke(main, new MessageBuffer.Chat("e".repeat(64), "Actions sheet test", false));
                } catch (ReflectiveOperationException failure) { throw new AssertionError(failure); }
            });
            waitForIdleSync();
            runOnMainSync(() -> {
                View root = shown[0].getWindow().getDecorView();
                check(find(root, "Actions sheet test") != null, "Actions sheet does not name the conversation");
                check(root.findViewById(R.id.conversation_actions_pin) != null && root.findViewById(R.id.conversation_actions_delete) != null,
                    "Actions sheet needs Pin and Delete");
                check(root.findViewById(R.id.conversation_actions_open_line) != null, "Actions sheet needs Open in LINE");
                check(find(root, main.getString(R.string.pin_to_top)) != null, "Actions sheet offers Pin to top for an unpinned conversation");
                check(root.findViewById(R.id.conversation_actions_hide) != null
                    && find(root, main.getString(AppState.hidden(main, "e".repeat(64)) ? R.string.unhide : R.string.hide)) != null,
                    "Actions sheet offers Hide or Unhide to match the conversation");
                View mute = root.findViewById(R.id.conversation_actions_mute);
                check((root.findViewById(R.id.conversation_actions_mode) != null) == (mute != null),
                    "Actions sheet offers Notification mode only with Mute, while enhancement is on");
                check((mute != null) == AppState.enabled(main, "e".repeat(64)), "Actions sheet offers Mute only while enhancement is on");
                if (mute != null) check(find(root, main.getString(AppState.muted(main, "e".repeat(64)) ? R.string.unmute : R.string.mute)) != null,
                    "Actions sheet Mute row does not match the conversation's state");
            });
            runOnMainSync(() -> shown[0].dismiss());
            // Conversation options keep the Pin and Hide explanations behind their "?" buttons.
            runOnMainSync(() -> {
                try {
                    java.lang.reflect.Method method = MainActivity.class.getDeclaredMethod("optionsSheet", MessageBuffer.Chat.class);
                    method.setAccessible(true);
                    shown[0] = (AlertDialog) method.invoke(main, new MessageBuffer.Chat("e".repeat(64), "Options sheet test", false));
                } catch (ReflectiveOperationException failure) { throw new AssertionError(failure); }
            });
            int[][] rows = {{R.id.pin_conversation_switch, R.id.pin_conversation_help, R.string.pin_to_top, R.string.pin_to_top_detail},
                {R.id.hide_conversation_switch, R.id.hide_conversation_help, R.string.hide_conversation, R.string.hide_conversation_detail}};
            for (int[] row : rows) {
                check(SystemDialogs.awaitFocus(this, shown[0].getWindow()), "Conversation options did not take focus");
                runOnMainSync(() -> {
                    View root = shown[0].getWindow().getDecorView();
                    String name = main.getString(row[2]);
                    android.widget.Switch control = root.findViewById(row[0]);
                    View help = root.findViewById(row[1]);
                    check(find(root, main.getString(row[3])) == null, name + " explanation still shows in the options");
                    check(help != null && main.getString(R.string.learn_more_about, name).contentEquals(help.getContentDescription()),
                        name + " needs a labelled help button");
                    boolean before = control.isChecked();
                    help.performClick();
                    check(control.isChecked() == before, name + " help button changed the switch");
                });
                // The explanation must take focus from the options before Back is sent to it.
                long deadline = android.os.SystemClock.uptimeMillis() + 5000;
                boolean[] focused = {true};
                while (focused[0] && android.os.SystemClock.uptimeMillis() < deadline) {
                    android.os.SystemClock.sleep(50);
                    runOnMainSync(() -> focused[0] = shown[0].getWindow().getDecorView().hasWindowFocus());
                }
                check(!focused[0], "The help button did not open its explanation");
                // Back closes the explanation and returns to the options.
                sendKeyDownUpSync(android.view.KeyEvent.KEYCODE_BACK);
                waitForIdleSync();
                runOnMainSync(() -> check(shown[0].isShowing(), "Closing an explanation closed the options"));
            }
            runOnMainSync(() -> shown[0].dismiss());
            // Long press set to Change notification mode: enhanced rows announce it, others fall back to Show actions.
            prefs.edit().putString(RowGestures.LONG_PRESS_KEY, RowGestures.MODE).commit();
            showConversation(main, null);
            runOnMainSync(() -> {
                ViewGroup list = main.findViewById(R.id.conversation_list);
                String mode = main.getString(R.string.change_notification_mode), actions = main.getString(R.string.gesture_actions);
                int modes = 0;
                for (int i = 0; i < list.getChildCount(); i++) {
                    if (list.getChildAt(i).getId() != R.id.conversation_swipe_row) continue;
                    View row = ((ViewGroup) list.getChildAt(i)).getChildAt(1);
                    CharSequence label = null;
                    for (android.view.accessibility.AccessibilityNodeInfo.AccessibilityAction action : row.createAccessibilityNodeInfo().getActionList())
                        if (action.getId() == android.view.accessibility.AccessibilityNodeInfo.ACTION_LONG_CLICK) label = action.getLabel();
                    check(label != null && (mode.contentEquals(label) || actions.contentEquals(label)),
                        "Long press set to Change notification mode announces " + label);
                    if (mode.contentEquals(label)) modes++;
                }
                check(modes > 0, "No enhanced row offers Change notification mode on long press");
            });
            // Long press set to Open in LINE: every row announces it, with or without enhancement.
            prefs.edit().putString(RowGestures.LONG_PRESS_KEY, RowGestures.OPEN_LINE).commit();
            showConversation(main, null);
            runOnMainSync(() -> {
                ViewGroup list = main.findViewById(R.id.conversation_list);
                for (int i = 0; i < list.getChildCount(); i++) {
                    if (list.getChildAt(i).getId() != R.id.conversation_swipe_row) continue;
                    View row = ((ViewGroup) list.getChildAt(i)).getChildAt(1);
                    boolean offered = false;
                    for (android.view.accessibility.AccessibilityNodeInfo.AccessibilityAction action : row.createAccessibilityNodeInfo().getActionList())
                        if (action.getId() == android.view.accessibility.AccessibilityNodeInfo.ACTION_LONG_CLICK
                                && main.getString(R.string.open_line).contentEquals(action.getLabel())) offered = true;
                    check(offered, "Long press set to Open in LINE is not announced");
                }
            });
        } finally {
            runOnMainSync(() -> { if (shown[0] != null) shown[0].dismiss(); });
            if (original == null) prefs.edit().remove(RowGestures.LONG_PRESS_KEY).commit();
            else prefs.edit().putString(RowGestures.LONG_PRESS_KEY, original).commit();
            showConversation(main, null);
        }
    }

    /**
     * Swipe actions are offered to screen readers, short-swipe buttons follow the choices, Undo hides a
     * conversation until it is undone or committed, and the actions sheet offers every action.
     */
    private void checkGestureChoices(MainActivity main) {
        android.content.SharedPreferences prefs = AppState.prefs(main);
        String[] keys = {RowGestures.SWIPE_RIGHT_KEY, RowGestures.SWIPE_LEFT_KEY, RowGestures.LONG_PRESS_KEY};
        String[] originals = new String[keys.length];
        for (int i = 0; i < keys.length; i++) originals[i] = prefs.getString(keys[i], null);
        boolean hadButtons = prefs.contains(RowGestures.SHORT_BUTTONS_KEY), hadUndo = prefs.contains(RowGestures.DELETE_UNDO_KEY);
        boolean buttons = prefs.getBoolean(RowGestures.SHORT_BUTTONS_KEY, false), undo = prefs.getBoolean(RowGestures.DELETE_UNDO_KEY, RowGestures.DELETE_UNDO_DEFAULT);
        String id = "gesture-choice-test";
        long now = System.currentTimeMillis();
        AlertDialog[] shown = new AlertDialog[1];
        try {
            AppState.BUFFER.add(id, "Gesture choice test", false, new MessageBuffer.Message("Fictional sender", "Fictional message", now), now, AutoClear.NEVER);
            prefs.edit().putString(RowGestures.SWIPE_RIGHT_KEY, RowGestures.ENHANCE).putString(RowGestures.SWIPE_LEFT_KEY, RowGestures.OPEN_LINE)
                .putString(RowGestures.LONG_PRESS_KEY, RowGestures.PIN).putBoolean(RowGestures.SHORT_BUTTONS_KEY, true)
                .putBoolean(RowGestures.DELETE_UNDO_KEY, true).commit();
            showConversation(main, null);
            runOnMainSync(() -> {
                ViewGroup list = main.findViewById(R.id.conversation_list);
                int rows = 0;
                for (int i = 0; i < list.getChildCount(); i++) {
                    View child = list.getChildAt(i);
                    if (child.getId() != R.id.conversation_swipe_row) continue;
                    rows++;
                    View row = ((ViewGroup) child).getChildAt(1);
                    boolean right = false, left = false, delete = false;
                    for (android.view.accessibility.AccessibilityNodeInfo.AccessibilityAction action : row.createAccessibilityNodeInfo().getActionList()) {
                        CharSequence label = action.getLabel();
                        if (action.getId() == R.id.swipe_right_action && label != null && (main.getString(R.string.enhance_on).contentEquals(label)
                                || main.getString(R.string.enhance_off).contentEquals(label))) right = true;
                        if (action.getId() == R.id.swipe_left_action && main.getString(R.string.open_line).contentEquals(label)) left = true;
                        if (action.getId() == R.id.delete_conversation_action) delete = true;
                    }
                    check(right && left && delete, "A row does not offer both swipe actions and Delete to screen readers");
                    // Short-swipe buttons: this side's action, the other side's, then More.
                    ViewGroup behind = (ViewGroup) ((ViewGroup) child).getChildAt(0);
                    check(((ViewGroup) behind.getChildAt(1)).getChildCount() == 3 && ((ViewGroup) behind.getChildAt(2)).getChildCount() == 3,
                        "Short-swipe buttons do not follow the swipe choices");
                }
                check(rows > 0, "No conversation rows to check gestures on");
                try {
                    java.lang.reflect.Method delete = MainActivity.class.getDeclaredMethod("deleteFromGesture", MessageBuffer.Chat.class, Runnable.class);
                    delete.setAccessible(true);
                    delete.invoke(main, new MessageBuffer.Chat(id, "Gesture choice test", false), null);
                } catch (ReflectiveOperationException failure) { throw new AssertionError(failure); }
            });
            waitForIdleSync();
            runOnMainSync(() -> {
                check(main.findViewById(R.id.undo_bar) != null, "Deleting with Undo on shows no Undo bar");
                check(countTextContaining(main.findViewById(R.id.conversation_list), "Gesture choice test") == 0, "Undo hid nothing");
                check(AppState.BUFFER.snapshot(System.currentTimeMillis(), AutoClear.NEVER).stream().anyMatch(c -> c.id.equals(id)),
                    "Deleting with Undo on removed the conversation before Undo ran out");
                main.findViewById(R.id.undo_button).performClick();
            });
            waitForIdleSync();
            runOnMainSync(() -> {
                check(main.findViewById(R.id.undo_bar) == null, "Undo left its bar");
                check(countTextContaining(main.findViewById(R.id.conversation_list), "Gesture choice test") == 1, "Undo did not bring the conversation back");
                try {
                    java.lang.reflect.Method delete = MainActivity.class.getDeclaredMethod("deleteFromGesture", MessageBuffer.Chat.class, Runnable.class);
                    delete.setAccessible(true);
                    delete.invoke(main, new MessageBuffer.Chat(id, "Gesture choice test", false), null);
                    java.lang.reflect.Method commit = MainActivity.class.getDeclaredMethod("commitDeletes");
                    commit.setAccessible(true);
                    commit.invoke(main);
                } catch (ReflectiveOperationException failure) { throw new AssertionError(failure); }
                check(AppState.BUFFER.snapshot(System.currentTimeMillis(), AutoClear.NEVER).stream().noneMatch(c -> c.id.equals(id)),
                    "Letting Undo run out did not delete the conversation");
                check(main.findViewById(R.id.undo_bar) == null, "The Undo bar stayed after the delete went ahead");
                try {
                    java.lang.reflect.Method sheet = MainActivity.class.getDeclaredMethod("conversationActions", MessageBuffer.Chat.class);
                    sheet.setAccessible(true);
                    shown[0] = (AlertDialog) sheet.invoke(main, new MessageBuffer.Chat("f".repeat(64), "Sheet test", false));
                } catch (ReflectiveOperationException failure) { throw new AssertionError(failure); }
            });
            waitForIdleSync();
            runOnMainSync(() -> {
                View root = shown[0].getWindow().getDecorView();
                for (int row : new int[] {R.id.conversation_actions_pin, R.id.conversation_actions_enhance, R.id.conversation_actions_open_line,
                        R.id.conversation_actions_dismiss, R.id.conversation_actions_clear, R.id.conversation_actions_delete})
                    check(root.findViewById(row) != null, "Actions sheet lacks an action: " + main.getResources().getResourceEntryName(row));
                shown[0].dismiss();
            });
        } finally {
            AppState.deleteConversation(main, id);
            android.content.SharedPreferences.Editor restore = prefs.edit();
            for (int i = 0; i < keys.length; i++) if (originals[i] == null) restore.remove(keys[i]); else restore.putString(keys[i], originals[i]);
            if (hadButtons) restore.putBoolean(RowGestures.SHORT_BUTTONS_KEY, buttons); else restore.remove(RowGestures.SHORT_BUTTONS_KEY);
            if (hadUndo) restore.putBoolean(RowGestures.DELETE_UNDO_KEY, undo); else restore.remove(RowGestures.DELETE_UNDO_KEY);
            restore.commit();
            showConversation(main, null);
        }
    }

    private void checkDeleteAlert(MainActivity main) {
        AlertDialog[] shown = new AlertDialog[1];
        String name = "Preview conversation · 測試聊天室";
        try {
            runOnMainSync(() -> {
                try {
                    java.lang.reflect.Method method = MainActivity.class.getDeclaredMethod("confirmDeleteConversation", MessageBuffer.Chat.class, Runnable.class);
                    method.setAccessible(true);
                    shown[0] = (AlertDialog) method.invoke(main, new MessageBuffer.Chat("d".repeat(64), name, false), null);
                } catch (ReflectiveOperationException failure) { throw new AssertionError(failure); }
            });
            waitForIdleSync();
            runOnMainSync(() -> {
                AlertDialog dialog = shown[0]; View root = dialog.getWindow().getDecorView();
                check(find(root, name) != null, "Delete sheet does not show the conversation name");
                for (int text : new int[] {R.string.delete_conversation_question, R.string.delete_conversation_clears,
                        R.string.delete_conversation_unaffected, R.string.delete_conversation_future})
                    check(find(root, main.getString(text)) != null, "Delete sheet missing explanation");
                // Cancel on the left, a red Delete on the right, equal widths.
                Button delete = root.findViewById(android.R.id.button1);
                Button cancel = root.findViewById(android.R.id.button2);
                check(delete != null && cancel != null, "Delete sheet needs Cancel and Delete actions");
                android.graphics.drawable.Drawable background = delete.getBackground();
                check(background instanceof android.graphics.drawable.RippleDrawable && delete.getCurrentTextColor() == 0xffffffff,
                    "Delete action must be a filled red button");
                check(Math.abs(delete.getWidth() - cancel.getWidth()) <= 1, "Sheet actions have unequal widths");
                check(cancel.getRight() <= delete.getLeft(), "Cancel must sit before Delete");
                int[] position = new int[2]; delete.getLocationInWindow(position);
                check(delete.getHeight() > 0 && position[1] + delete.getHeight() <= root.getHeight(), "Delete action clipped by the sheet");
                cancel.performClick();
            });
            waitForIdleSync();
            runOnMainSync(() -> check(!shown[0].isShowing(), "Cancel did not dismiss the delete sheet"));
        } finally { runOnMainSync(() -> { if (shown[0] != null) shown[0].dismiss(); }); }
    }
    private void checkGlobalLanguage(MainActivity main) {
        android.content.SharedPreferences prefs = AppState.prefs(main);
        String original = prefs.getString("language", "en-US");
        String target = main.getResources().getConfiguration().getLocales().get(0).getLanguage().equals("zh") ? "en-US" : "zh-TW";
        try {
            PermissionsActivity permissions = (PermissionsActivity) open(PermissionsActivity.class);
            ActivityMonitor permissionMonitor = addMonitor(PermissionsActivity.class.getName(), null, false);
            runOnMainSync(() -> { prefs.edit().putString("language", target).apply(); permissions.recreate(); });
            Activity translated = waitForMonitorWithTimeout(permissionMonitor, 5000); removeMonitor(permissionMonitor);
            check(translated != null, "Language change did not recreate the current page");
            opened.add(translated); waitForIdleSync();
            runOnMainSync(() -> check(find(translated.getWindow().getDecorView(), AppState.localized(translated).getString(R.string.permissions)) != null,
                "Current permission page did not use global language"));
            ActivityMonitor homeMonitor = addMonitor(MainActivity.class.getName(), null, false);
            runOnMainSync(translated::finish);
            Activity home = waitForMonitorWithTimeout(homeMonitor, 5000); removeMonitor(homeMonitor);
            check(home != null, "Returning to Conversations did not refresh the previous language");
            opened.add(home); waitForIdleSync();
            runOnMainSync(() -> check(find(home.getWindow().getDecorView(), AppState.localized(home).getString(R.string.conversations_heading)) != null,
                "Conversations retained its old language after returning"));
        } finally {
            runOnMainSync(() -> prefs.edit().putString("language", original).apply());
        }
    }

    // ---------------------------------------------------------------- helpers

    private static float density(Activity activity) { return activity.getResources().getDisplayMetrics().density; }
    private static boolean isInside(View view, View ancestor) {
        for (View at = view; at != null; at = at.getParent() instanceof View ? (View) at.getParent() : null) if (at == ancestor) return true;
        return false;
    }
    private static View find(View view, String text) {
        if (view instanceof TextView && text.contentEquals(((TextView) view).getText())) return view;
        if (view instanceof ViewGroup) for (int i = 0; i < ((ViewGroup) view).getChildCount(); i++) {
            View found = find(((ViewGroup) view).getChildAt(i), text); if (found != null) return found;
        }
        return null;
    }
    private static View findImage(View view) {
        if (view instanceof android.widget.ImageView && ((android.widget.ImageView) view).getDrawable() != null) return view;
        if (view instanceof ViewGroup) for (int i = 0; i < ((ViewGroup) view).getChildCount(); i++) {
            View found = findImage(((ViewGroup) view).getChildAt(i)); if (found != null) return found;
        }
        return null;
    }
    private static int countText(View view, String text) {
        int count = view instanceof TextView && text.contentEquals(((TextView) view).getText()) ? 1 : 0;
        if (view instanceof ViewGroup) for (int i = 0; i < ((ViewGroup) view).getChildCount(); i++)
            count += countText(((ViewGroup) view).getChildAt(i), text);
        return count;
    }
    private static int countTextContaining(View view, String text) {
        int count = view instanceof TextView && ((TextView) view).getText().toString().contains(text) ? 1 : 0;
        if (view instanceof ViewGroup) for (int i = 0; i < ((ViewGroup) view).getChildCount(); i++)
            count += countTextContaining(((ViewGroup) view).getChildAt(i), text);
        return count;
    }
    private static void check(boolean value, String message) { if (!value) throw new AssertionError(message); }
    private static void checkPermissionButtons(View view, Activity activity) {
        if (view instanceof Button && (((Button) view).getText().toString().equals(activity.getString(R.string.open_settings))
                || ((Button) view).getText().toString().equals(activity.getString(R.string.review_settings)))) {
            ViewGroup card = (ViewGroup) view.getParent();
            check(view.getStateListAnimator() == null && view.getElevation() == 0 && view.getTranslationZ() == 0,
                "Permission button has a raised shadow that can be clipped");
            check(view.getWidth() == card.getWidth() - card.getPaddingLeft() - card.getPaddingRight(),
                "Permission button does not fill its column");
            check(view.getLeft() >= card.getPaddingLeft() && view.getRight() <= card.getWidth() - card.getPaddingRight()
                && view.getTop() >= card.getPaddingTop() && view.getBottom() <= card.getHeight() - card.getPaddingBottom(),
                "Permission button outside its column: button=" + view.getLeft() + "," + view.getTop() + "," + view.getRight() + "," + view.getBottom()
                    + " column=" + card.getWidth() + "x" + card.getHeight());
            TextView button = (TextView) view;
            check(button.getLayout() != null && button.getLayout().getHeight() <= button.getHeight()
                    - button.getCompoundPaddingTop() - button.getCompoundPaddingBottom(), "Permission button text clipped vertically");
        }
        if (view instanceof ViewGroup) for (int i = 0; i < ((ViewGroup) view).getChildCount(); i++)
            checkPermissionButtons(((ViewGroup) view).getChildAt(i), activity);
    }
    private static void scaleText(View view, float factor) {
        if (view instanceof TextView) {
            TextView text = (TextView) view;
            text.setTextSize(android.util.TypedValue.COMPLEX_UNIT_PX, text.getTextSize() * factor);
        }
        if (view instanceof ViewGroup) for (int i = 0; i < ((ViewGroup) view).getChildCount(); i++)
            scaleText(((ViewGroup) view).getChildAt(i), factor);
    }
}

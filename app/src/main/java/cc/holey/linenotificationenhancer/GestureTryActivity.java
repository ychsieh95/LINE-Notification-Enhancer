package cc.holey.linenotificationenhancer;

import android.view.View;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Try it, from Conversation list → Swipe and long press: fictional conversations that respond to the chosen
 * swipe, short-swipe button, and long press actions. Pins, mutes, modes, enhancement, cleared previews, and
 * deletions last only while the page is open; nothing is saved, deleted, opened, or dismissed.
 */
public final class GestureTryActivity extends InformationActivity {
    private final Set<String> pinned = new HashSet<>(), hidden = new HashSet<>(), deleted = new HashSet<>(), cleared = new HashSet<>();
    private final Map<String, Integer> modes = new HashMap<>();
    private final Map<String, Boolean> enabled = new HashMap<>();
    private LinearLayout list;
    private ModeMenu menu;
    private SwipeRow open;

    @Override protected int titleResource() { return R.string.gesture_try_title; }
    @Override protected int introductionResource() { return R.string.gesture_try_intro; }

    @Override protected void addSections(LinearLayout parent) {
        list = Ui.group(this);
        list.setId(R.id.gesture_try_list);
        list.setBackground(Ui.rounded(this, color(R.color.surface), 24));
        list.setClipToOutline(true);
        parent.addView(list, Ui.fill());
        fill();
    }

    private void fill() {
        list.removeAllViews();
        open = null;
        String locale = "zh".equals(getResources().getConfiguration().getLocales().get(0).getLanguage()) ? "zh-TW" : "en-US";
        List<MessageBuffer.Chat> chats = new ArrayList<>(DemoFixtures.conversations(locale));
        chats.removeIf(chat -> deleted.contains(chat.id));
        // Hidden rows stay here, dimmed at the end, so they can be tried again to show them.
        chats.sort((a, b) -> hidden.contains(a.id) != hidden.contains(b.id) ? Boolean.compare(hidden.contains(a.id), hidden.contains(b.id))
            : Boolean.compare(!pinned.contains(a.id), !pinned.contains(b.id)));
        long shift = ScreenshotDemo.now() - DemoFixtures.REFERENCE_TIME;
        List<Integer> counts = new ArrayList<>();
        List<String> times = new ArrayList<>();
        for (MessageBuffer.Chat chat : chats) {
            counts.add(cleared.contains(chat.id) ? 0 : chat.messages.size());
            times.add(TimestampFormatter.format(this, chat.latest() + shift));
        }
        ConversationRows.Columns columns = ConversationRows.measure(this, counts, times);
        String position = ModeIcons.position(this);
        android.content.SharedPreferences prefs = AppState.prefs(this);
        String right = RowGestures.swipeOrDefault(prefs.getString(RowGestures.SWIPE_RIGHT_KEY, null), RowGestures.SWIPE_RIGHT_DEFAULT);
        String left = RowGestures.swipeOrDefault(prefs.getString(RowGestures.SWIPE_LEFT_KEY, null), RowGestures.SWIPE_LEFT_DEFAULT);
        String longPress = RowGestures.longPressOrDefault(prefs.getString(RowGestures.LONG_PRESS_KEY, null));
        boolean buttons = prefs.getBoolean(RowGestures.SHORT_BUTTONS_KEY, false);
        for (int i = 0; i < chats.size(); i++) {
            MessageBuffer.Chat chat = chats.get(i);
            RowGestureActions.State state = state(chat);
            boolean empty = cleared.contains(chat.id);
            ConversationRows.Item item = new ConversationRows.Item();
            item.id = chat.id; item.title = chat.title; item.count = empty ? 0 : chat.messages.size();
            item.preview = empty ? getString(R.string.no_conversation_history) : chat.messages.get(chat.messages.size() - 1).text;
            item.time = empty ? "" : times.get(i);
            item.pinned = state.pinned;
            int mode = state.muted ? AppState.MODE_MUTE : state.mode;
            item.state = getString(!state.enabled ? R.string.enhancement_off : mode == AppState.MODE_MUTE ? R.string.muted
                : mode == AppState.MODE_NO_POPUP ? R.string.mode_no_popup : R.string.mode_popup);
            item.icon = !state.enabled ? R.drawable.ic_enhancement_off : ModeIcons.icon(this, mode);
            if (i > 0) list.addView(Ui.divider(this, 78));
            LinearLayout row = new LinearLayout(this);
            ConversationRows.compact(this, row, columns, position, item, null, null);
            row.setBackground(Ui.ripple(this, Ui.rounded(this, color(R.color.surface), 0), 0));
            row.setClickable(true);
            if (state.hidden) for (int c = 0; c < row.getChildCount(); c++) row.getChildAt(c).setAlpha(0.5f);
            SwipeRow[] swipe = new SwipeRow[1];
            RowGestureActions.Target target = target(chat, state);
            String held = RowGestures.forConversation(longPress, state.enabled);
            row.setOnLongClickListener(view -> {
                view.performHapticFeedback(android.view.HapticFeedbackConstants.LONG_PRESS);
                RowGestureActions.run(held, target, swipe[0], null);
                return true;
            });
            swipe[0] = new SwipeRow(this, row, RowGestureActions.swipe(this, right, state, target, swipe),
                RowGestureActions.swipe(this, left, state, target, swipe),
                RowGestureActions.buttons(this, buttons, right, left, state, target, swipe),
                RowGestureActions.buttons(this, buttons, left, right, state, target, swipe),
                opened -> { if (open != null && open != opened) open.reset(); open = opened; });
            list.addView(swipe[0], Ui.fill());
        }
        if (chats.isEmpty()) {
            TextView none = Ui.text(this, getText(R.string.no_filter_results), Ui.Type.BODY, MUTED);
            none.setPadding(dp(24), dp(36), dp(24), dp(36));
            list.addView(none, Ui.fill());
        }
    }

    private RowGestureActions.State state(MessageBuffer.Chat chat) {
        RowGestureActions.State state = new RowGestureActions.State();
        DemoFixtures.NotificationState fixture = DemoFixtures.notificationState(chat.id);
        Boolean on = enabled.get(chat.id);
        state.enabled = on != null ? on : fixture != DemoFixtures.NotificationState.OFF;
        Integer chosen = modes.get(chat.id);
        state.mode = chosen != null ? chosen : fixture == DemoFixtures.NotificationState.MUTED ? AppState.MODE_MUTE
            : fixture == DemoFixtures.NotificationState.NO_POPUP ? AppState.MODE_NO_POPUP : AppState.MODE_POPUP;
        state.muted = state.mode == AppState.MODE_MUTE;
        state.pinned = pinned.contains(chat.id);
        state.hidden = hidden.contains(chat.id);
        return state;
    }

    /** Each action changes only this page, then says what was tried. */
    private RowGestureActions.Target target(MessageBuffer.Chat chat, RowGestureActions.State state) {
        return new RowGestureActions.Target() {
            @Override public void pin(View row) {
                if (!pinned.remove(chat.id)) pinned.add(chat.id);
                done(RowGestures.PIN);
            }
            @Override public void hide(View row) {
                if (!hidden.remove(chat.id)) hidden.add(chat.id);
                done(RowGestures.HIDE);
            }
            @Override public void mute(View row) {
                modes.put(chat.id, state.muted ? AppState.MODE_POPUP : AppState.MODE_MUTE);
                done(RowGestures.MUTE);
            }
            @Override public void mode(View row) {
                if (menu != null || row == null || row.getParent() != list) return;
                ModeMenu[] opened = new ModeMenu[1];
                opened[0] = ModeMenu.show(GestureTryActivity.this, scroll, scroll, row, chat.title, state.muted ? AppState.MODE_MUTE : state.mode,
                    ModeIcons.menuMotion(GestureTryActivity.this), choice -> { modes.put(chat.id, choice); fill(); },
                    () -> { if (menu == opened[0]) menu = null; });
                menu = opened[0];
            }
            @Override public void enhance(View row) {
                enabled.put(chat.id, !state.enabled);
                done(RowGestures.ENHANCE);
            }
            @Override public void openLine() { tried(RowGestures.OPEN_LINE); }
            @Override public void dismiss() { tried(RowGestures.DISMISS); }
            @Override public void clear() { cleared.add(chat.id); done(RowGestures.CLEAR); }
            @Override public void delete(Runnable cancelled) { deleted.add(chat.id); done(RowGestures.DELETE); }
            @Override public void actions() { tried(RowGestures.ACTIONS); }

            private void done(String action) { tried(action); fill(); }

            private void tried(String action) {
                Toast.makeText(GestureTryActivity.this, getString(R.string.gesture_tried,
                    RowGestureActions.spoken(GestureTryActivity.this, action, state)), Toast.LENGTH_SHORT).show();
            }
        };
    }

    @Override protected void onPause() {
        if (menu != null) menu.remove();
        super.onPause();
    }

    @android.annotation.SuppressLint("GestureBackNavigation")
    @Override public void onBackPressed() {
        if (menu != null) menu.close(-1);
        else super.onBackPressed();
    }
}

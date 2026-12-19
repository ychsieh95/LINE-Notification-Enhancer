package cc.holey.linenotificationenhancer;

import android.view.View;
import android.widget.LinearLayout;
import android.widget.TextView;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Try it, from Conversation list → Card while changing mode: fictional conversations whose mode icons open
 * the real quick mode menu with the chosen card motion. Changes last only while the page is open; nothing
 * is saved. On arrival the menu opens once over the lowest card on screen, so the motion is seen at once.
 */
public final class ModeMenuTryActivity extends InformationActivity {
    private final Map<String, Integer> modes = new HashMap<>();
    private LinearLayout list;
    private ModeMenu menu;
    private boolean demonstrated;

    @Override protected int titleResource() { return R.string.mode_menu_try_title; }
    @Override protected int introductionResource() { return R.string.mode_menu_try_intro; }

    @Override protected void addSections(LinearLayout parent) {
        TextView choice = Ui.text(this, getString(R.string.mode_menu_try_choice,
            getString(ModeIcons.menuMotionLabel(ModeIcons.menuMotion(this)))), Ui.Type.LABEL, ACCENT);
        choice.setId(R.id.mode_menu_try_choice);
        choice.setPadding(dp(6), 0, dp(6), dp(12));
        parent.addView(choice, Ui.fill());
        list = Ui.group(this);
        list.setId(R.id.mode_menu_try_list);
        parent.addView(list, Ui.fill());
        fill();
        // Room below the last card, so the list can scroll for the Scroll choice.
        parent.addView(new View(this), new LinearLayout.LayoutParams(1, dp(160)));
        if (!demonstrated) {
            demonstrated = true;
            scroll.postDelayed(this::demonstrate, 600);
        }
    }

    /** The fictional conversations, with any mode chosen on this page. */
    private void fill() {
        list.removeAllViews();
        String locale = "zh".equals(getResources().getConfiguration().getLocales().get(0).getLanguage()) ? "zh-TW" : "en-US";
        List<MessageBuffer.Chat> chats = DemoFixtures.conversations(locale);
        long shift = ScreenshotDemo.now() - DemoFixtures.REFERENCE_TIME;
        java.util.List<Integer> counts = new java.util.ArrayList<>();
        java.util.List<String> times = new java.util.ArrayList<>();
        for (MessageBuffer.Chat chat : chats) {
            counts.add(chat.messages.size()); times.add(TimestampFormatter.format(this, chat.latest() + shift));
        }
        ConversationRows.Columns columns = ConversationRows.measure(this, counts, times);
        String style = ModeIcons.style(this), position = ModeIcons.position(this);
        for (int i = 0; i < chats.size(); i++) {
            MessageBuffer.Chat chat = chats.get(i);
            int mode = mode(chat);
            ConversationRows.Item item = new ConversationRows.Item();
            item.id = chat.id; item.title = chat.title; item.count = chat.messages.size();
            item.preview = chat.messages.get(chat.messages.size() - 1).text; item.time = times.get(i);
            item.state = getString(mode == AppState.MODE_MUTE ? R.string.muted : mode == AppState.MODE_NO_POPUP ? R.string.mode_no_popup : R.string.mode_popup);
            item.icon = ModeIcons.icon(style, mode);
            if (i > 0) list.addView(Ui.divider(this, 78));
            LinearLayout row = new LinearLayout(this);
            ConversationRows.compact(this, row, columns, position, item, anchor -> open(anchor, chat),
                getString(R.string.change_notification_mode));
            list.addView(row, Ui.fill());
        }
    }

    private int mode(MessageBuffer.Chat chat) {
        Integer chosen = modes.get(chat.id);
        if (chosen != null) return chosen;
        DemoFixtures.NotificationState state = DemoFixtures.notificationState(chat.id);
        return state == DemoFixtures.NotificationState.MUTED ? AppState.MODE_MUTE
            : state == DemoFixtures.NotificationState.NO_POPUP ? AppState.MODE_NO_POPUP : AppState.MODE_POPUP;
    }

    private void open(View anchor, MessageBuffer.Chat chat) {
        if (menu != null) return;
        View card = anchor;
        while (card.getParent() instanceof View && card.getParent() != list) card = (View) card.getParent();
        if (card.getParent() != list) return;
        ModeMenu[] opened = new ModeMenu[1];
        opened[0] = ModeMenu.show(this, scroll, scroll, card, chat.title, mode(chat), ModeIcons.menuMotion(this), choice -> {
            // Shown only on this page; the real conversation settings are untouched.
            modes.put(chat.id, choice);
            fill();
        }, () -> { if (menu == opened[0]) menu = null; });
        menu = opened[0];
    }

    /** Opens the menu over the lowest card that is fully on screen, where a menu is most likely to cover it. */
    private void demonstrate() {
        if (isFinishing() || list == null || menu != null) return;
        int[] at = new int[2];
        scroll.getLocationOnScreen(at);
        int visibleBottom = at[1] + scroll.getHeight() - scroll.getPaddingBottom();
        View lowest = null;
        for (int i = 0; i < list.getChildCount(); i++) {
            View child = list.getChildAt(i);
            if (!(child instanceof LinearLayout)) continue;
            child.getLocationOnScreen(at);
            if (at[1] + child.getHeight() <= visibleBottom) lowest = child;
        }
        View icon = lowest == null ? null : lowest.findViewById(R.id.conversation_mode_icon);
        if (icon != null) icon.performClick();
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

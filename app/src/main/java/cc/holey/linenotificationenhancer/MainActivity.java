package cc.holey.linenotificationenhancer;

import android.app.*;
import android.content.*;
import android.graphics.Color;
import android.graphics.drawable.GradientDrawable;
import android.os.*;
import android.provider.Settings;
import android.text.Editable;
import android.text.SpannableString;
import android.text.Spanned;
import android.text.TextWatcher;
import android.text.style.BackgroundColorSpan;
import android.view.*;
import android.widget.*;
import java.util.*;

/**
 * Conversations, the app's home: captured LINE conversations with search and mode filters, and the reading
 * view for one conversation. Wide screens show the list and the open conversation side by side.
 */
public final class MainActivity extends NavigationActivity {
    static final String SCROLL_BUTTONS_KEY = "conversation_scroll_buttons";
    static final String SORT_KEY = "conversation_sort", VIEW_KEY = "conversation_closer", MESSAGE_SORT_KEY = "preview_sort";
    static final int FILTER_ALL = 0, FILTER_POPUP = 1, FILTER_NO_POPUP = 2, FILTER_MUTED = 3, FILTER_OFF = 4;
    /** Messages closer together than this from the same sender share one name label. */
    private static final long GROUP_GAP = 10 * 60_000L;

    private String selected;
    private String conversationQuery = "", messageQuery = "";
    /**
     * Whether the list shows Hidden conversations instead of Conversations. It has its own search, and keeps
     * the main list's search, filter, and scroll position for the way back.
     */
    private boolean hiddenView;
    private String hiddenQuery = "";
    private int mainScrollPosition;
    private boolean messageSearchOpen;
    // The pinned rule summary: its update on scroll, and whether the reader opened the card from it.
    private Runnable rulesUpdate;
    /** Refills the rule card and its pinned summary in place after the rules change, so the page is not rebuilt. */
    private Runnable rulesRefresh;
    private boolean rulesUserExpanded;
    private int filter = FILTER_ALL;
    private boolean wide, scrollButtonsEnabled, resumed;
    private int listScrollPosition;

    private FrameLayout root;
    private LinearLayout panes;
    // Conversations
    private View listPane;
    private ScrollView listScroll;
    private LinearLayout conversationList, chipRow;
    /** The row stopped partway with its buttons showing, so opening another closes it. */
    private SwipeRow openSwipe;
    /** Conversations deleted with Undo still on offer, and the bar that offers it. */
    private final java.util.LinkedHashMap<String, MessageBuffer.Chat> pendingDeletes = new java.util.LinkedHashMap<>();
    private View undoBar;
    private final Runnable commitDeletes = this::commitDeletes;
    private Ui.Pulse statusPulse;
    private TextView statusText;
    private View statusPill;
    // The open conversation
    private View chatPane;
    private ScrollView chatScroll;
    private LinearLayout messageList;
    private View emptyMessages;
    private String previewControls;
    private final IdentityHashMap<MessageBuffer.Message, View> messageViews = new IdentityHashMap<>();
    private final Map<Long, View> dayViews = new HashMap<>();
    private Ui.Insets listInsets, chatInsets;
    private final int[] insets = new int[4];

    /** The open quick mode menu, if any; device tests check its placement through {@link ModeMenu#view()}. */
    private ModeMenu modeMenu;

    private final Handler handler = new Handler(Looper.getMainLooper());
    private final Runnable expiryRefresh = this::refresh;
    private final BroadcastReceiver updates = new BroadcastReceiver() {
        @Override public void onReceive(Context c, Intent i) { refresh(); }
    };

    @Override public void onCreate(Bundle state) {
        super.onCreate(state);
        if (Build.VERSION.SDK_INT >= 33) getOnBackInvokedDispatcher().registerOnBackInvokedCallback(
            android.window.OnBackInvokedDispatcher.PRIORITY_DEFAULT, this::onBackPressed);
        if (state != null) {
            selected = state.getString("chat");
            conversationQuery = state.getString("conversation_query", "");
            messageQuery = state.getString("message_query", "");
            messageSearchOpen = state.getBoolean("message_search");
            filter = state.getInt("filter", FILTER_ALL);
            if (filter < FILTER_ALL || filter > FILTER_OFF) filter = FILTER_ALL;
            listScrollPosition = state.getInt("list_scroll");
            hiddenView = state.getBoolean("hidden_view");
            hiddenQuery = state.getString("hidden_query", "");
            mainScrollPosition = state.getInt("main_scroll");
        } else selected = getIntent().getStringExtra(ConversationShortcuts.EXTRA_CHAT);
        render();
        if (state == null) showLatestMessage();
        if (state == null) openRequestedPage(getIntent());
    }
    @Override public void onSaveInstanceState(Bundle out) {
        super.onSaveInstanceState(out);
        out.putString("chat", selected);
        out.putString("conversation_query", conversationQuery); out.putString("message_query", messageQuery);
        out.putBoolean("message_search", messageSearchOpen); out.putInt("filter", filter);
        out.putInt("list_scroll", listScroll != null ? listScroll.getScrollY() : listScrollPosition);
        out.putBoolean("hidden_view", hiddenView); out.putString("hidden_query", hiddenQuery); out.putInt("main_scroll", mainScrollPosition);
    }
    @Override public void onResume() {
        super.onResume();
        resumed = true;
        // Reconnect the listener if Android stopped it and did not bring it back.
        if (!ScreenshotDemo.active() && PermissionChecks.notificationAccess(this)) {
            LineNotificationService.reconnectIfNeeded(this);
            ListenerWatchdog.schedule(this);
        }
        IntentFilter intentFilter = new IntentFilter(getPackageName() + ".UPDATED");
        if (Build.VERSION.SDK_INT >= 33) registerReceiver(updates, intentFilter, Context.RECEIVER_NOT_EXPORTED);
        else registerReceiver(updates, intentFilter);
        // Settings may have changed on other pages: scroll buttons, list view, or permissions.
        if (scrollButtonsEnabled != AppState.prefs(this).getBoolean(SCROLL_BUTTONS_KEY, true)) render();
        else if (listPane != null) { rebuildListHeader(); }
        refresh();
    }
    @Override public void onPause() {
        commitDeletes();
        resumed = false;
        handler.removeCallbacks(expiryRefresh);
        unregisterReceiver(updates); super.onPause();
    }
    @android.annotation.SuppressLint("GestureBackNavigation")
    @Override public void onBackPressed() {
        // An open mode menu closes first, then an open search, so Back does not leave the page.
        if (modeMenu != null) modeMenu.close(-1);
        else if (selected != null && messageSearchOpen) closeMessageSearch();
        else if (selected != null) closeConversation();
        else if (!listQuery().isEmpty()) {
            EditText field = listPane == null ? null : listPane.findViewById(R.id.search_query);
            if (field != null) { field.setText(""); field.clearFocus(); hideKeyboard(field); }
        }
        else if (hiddenView) closeHiddenConversations();
        else if (filter != FILTER_ALL) { filter = FILTER_ALL; refresh(); }
        else super.onBackPressed();
    }
    @Override protected void onNewIntent(Intent intent) {
        super.onNewIntent(intent); setIntent(intent);
        if (intent.hasExtra(ConversationShortcuts.EXTRA_CHAT)) {
            selected = intent.getStringExtra(ConversationShortcuts.EXTRA_CHAT);
            messageQuery = ""; messageSearchOpen = false;
            // A conversation opened from a notification returns to Conversations, not Hidden conversations.
            if (hiddenView) { hiddenView = false; hiddenQuery = ""; listScrollPosition = mainScrollPosition; }
        } else if (intent.hasExtra(EXTRA_PAGE)) selected = null;
        render();
        showLatestMessage();
        openRequestedPage(intent);
    }
    /** Older shortcuts and links may still ask for the settings pages that used to be tabs. */
    private void openRequestedPage(Intent intent) {
        String page = intent.getStringExtra(EXTRA_PAGE);
        if ("more".equals(page) || "home".equals(page)) startActivity(new Intent(this, ControlCenterActivity.class));
    }

    // ---------------------------------------------------------------- page structure

    private void render() {
        if (modeMenu != null) modeMenu.remove();
        if (listScroll != null) listScrollPosition = listScroll.getScrollY();
        wide = getResources().getConfiguration().screenWidthDp >= 720;
        scrollButtonsEnabled = AppState.prefs(this).getBoolean(SCROLL_BUTTONS_KEY, true);
        listPane = null; listScroll = null; conversationList = null; chipRow = null; statusPill = null;
        listInsets = null; chatInsets = null;
        clearChat();
        root = new FrameLayout(this);
        setPageBackground(root);
        // The page itself takes the first focus, so the search field does not open the keyboard on arrival.
        root.setFocusableInTouchMode(true);
        root.setDescendantFocusability(ViewGroup.FOCUS_BEFORE_DESCENDANTS);
        panes = Ui.horizontal(this);
        panes.setGravity(Gravity.TOP);
        root.addView(panes, new FrameLayout.LayoutParams(-1, -1));
        if (wide || selected == null) {
            listPane = buildListPane();
            int listWidth = wide ? Math.max(dp(340), Math.min(dp(420), getResources().getDisplayMetrics().widthPixels * 2 / 5)) : -1;
            panes.addView(listPane, wide ? new LinearLayout.LayoutParams(listWidth, -1) : new LinearLayout.LayoutParams(0, -1, 1));
        }
        if (wide) {
            View line = new View(this);
            line.setBackgroundColor(color(R.color.divider));
            panes.addView(line, new LinearLayout.LayoutParams(Math.max(1, dp(1) * 3 / 4), -1));
        }
        if (wide || selected != null) panes.addView(buildChatPane(), new LinearLayout.LayoutParams(0, -1, 1));
        setContentView(root);
        attachUndoBar();
        root.requestFocus();
        Ui.insets(root, (left, top, right, bottom) -> {
            insets[0] = left; insets[1] = top; insets[2] = right; insets[3] = bottom;
            if (listInsets != null) listInsets.apply(left, top, wide ? 0 : right, bottom);
            if (chatInsets != null) chatInsets.apply(wide ? 0 : left, top, right, bottom);
        });
        refresh();
        if (listScroll != null) {
            ScrollView current = listScroll; int position = listScrollPosition;
            current.post(() -> current.scrollTo(0, position));
        }
        ScreenshotDemo.markReady(root);
    }

    private void applyInsets() {
        if (listInsets != null) listInsets.apply(insets[0], insets[1], wide ? 0 : insets[2], insets[3]);
        if (chatInsets != null) chatInsets.apply(wide ? 0 : insets[0], insets[1], insets[2], insets[3]);
    }

    private void clearChat() {
        chatPane = null; chatScroll = null; messageList = null; emptyMessages = null; previewControls = null; rulesUpdate = null; rulesRefresh = null;
        messageViews.clear(); dayViews.clear();
    }

    private void openConversation(String id) {
        if (listScroll != null) listScrollPosition = listScroll.getScrollY();
        selected = id; messageQuery = ""; messageSearchOpen = false; rulesUserExpanded = false;
        if (wide && chatPane != null) replaceChatPane(); else render();
        showLatestMessage();
    }

    /**
     * Opens a conversation at its latest message: the bottom when the oldest message comes first,
     * the top when the latest comes first.
     */
    private void showLatestMessage() {
        ScrollView scroll = chatScroll;
        if (scroll == null || messageList == null) return;
        boolean oldestFirst = previewSort() == 1;
        scroll.getViewTreeObserver().addOnPreDrawListener(new ViewTreeObserver.OnPreDrawListener() {
            @Override public boolean onPreDraw() {
                scroll.getViewTreeObserver().removeOnPreDrawListener(this);
                if (chatScroll == scroll) scroll.scrollTo(0, oldestFirst ? scroll.getChildAt(0).getHeight() : 0);
                return true;
            }
        });
    }

    private void closeConversation() {
        selected = null; messageQuery = ""; messageSearchOpen = false;
        if (wide && chatPane != null) replaceChatPane(); else render();
    }

    /** On wide screens, swaps only the conversation side so the list keeps its place. */
    private void replaceChatPane() {
        if (modeMenu != null) modeMenu.remove();
        int index = panes.indexOfChild(chatPane);
        panes.removeView(chatPane);
        clearChat();
        panes.addView(buildChatPane(), index, new LinearLayout.LayoutParams(0, -1, 1));
        applyInsets();
        refresh();
    }

    // ---------------------------------------------------------------- Conversations

    private View buildListPane() {
        FrameLayout pane = new FrameLayout(this);
        listScroll = new ScrollView(this);
        listScroll.setId(R.id.conversation_list_scroll);
        listScroll.setClipToPadding(false);
        listScroll.setVerticalScrollBarEnabled(false);
        pane.addView(listScroll, new FrameLayout.LayoutParams(-1, -1));
        Ui.Column column = new Ui.Column(this, 760);
        int side = dp(wide ? 16 : Ui.wide(this) ? 28 : 16);
        column.setPadding(side, 0, side, 0);
        listScroll.addView(column, new FrameLayout.LayoutParams(-1, -2));
        View topSpace = new View(this);
        column.addView(topSpace, new LinearLayout.LayoutParams(1, dp(8)));

        // Title and the Control center.
        LinearLayout titleRow = Ui.horizontal(this);
        int heading = hiddenView ? R.string.hidden_conversations : R.string.conversations_heading;
        if (hiddenView) {
            // Hidden conversations: Back to Conversations beside a smaller title, without the Control center.
            ImageButton back = Ui.tonalIconButton(this, R.drawable.ic_arrow_back, getString(R.string.back_to_conversations),
                this::closeHiddenConversations);
            back.setId(R.id.hidden_conversations_back);
            titleRow.addView(back);
            titleRow.setGravity(Gravity.CENTER_VERTICAL);
        }
        TextView title = Ui.heading(this, getText(heading), hiddenView ? Ui.Type.TITLE : Ui.Type.DISPLAY, INK);
        title.setPadding(dp(hiddenView ? 12 : 4), dp(hiddenView ? 0 : 12), 0, 0);
        titleRow.addView(title, Ui.weight(1));
        if (!hiddenView) {
            ImageButton control = Ui.tonalIconButton(this, R.drawable.ic_settings, getString(R.string.control_center), this::openControlCenter);
            control.setId(R.id.open_control_center);
            titleRow.addView(control);
        }
        column.addView(titleRow, Ui.fill());

        LinearLayout header = Ui.vertical(this);
        header.setId(R.id.conversation_header);
        column.addView(header, Ui.fill());
        fillListHeader(header);

        conversationList = Ui.group(this);
        conversationList.setId(R.id.conversation_list);
        column.addView(conversationList, Ui.fill());
        View bottomSpace = new View(this);
        column.addView(bottomSpace, new LinearLayout.LayoutParams(1, dp(scrollButtonsEnabled ? 96 : 28)));

        // A compact bar with the title appears once the large title scrolls away.
        FrameLayout bar = new FrameLayout(this);
        bar.setBackgroundColor(Ui.alpha(BG, 0f));
        LinearLayout barRow = Ui.horizontal(this);
        barRow.setPadding(dp(20), 0, dp(10), 0);
        TextView compactTitle = Ui.text(this, getText(heading), Ui.Type.HEADLINE, INK);
        compactTitle.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
        barRow.addView(compactTitle, Ui.weight(1));
        bar.addView(barRow, new FrameLayout.LayoutParams(-1, dp(56), Gravity.BOTTOM));
        View barLine = new View(this);
        barLine.setBackgroundColor(color(R.color.divider));
        bar.addView(barLine, new FrameLayout.LayoutParams(-1, Math.max(1, dp(1) * 3 / 4), Gravity.BOTTOM));
        pane.addView(bar, new FrameLayout.LayoutParams(-1, dp(56), Gravity.TOP));
        bar.setVisibility(View.INVISIBLE);
        ScrollView list = listScroll;
        Runnable buttons = scrollButtons(pane, list, R.id.list_scroll_to_top, R.id.list_scroll_to_bottom, 0);
        list.setOnScrollChangeListener((view, x, y, oldX, oldY) -> {
            // The large title stays whole at the top. Once a quarter of its row has scrolled away it fades out;
            // then the bar's background turns solid, and only then does the compact title fade in. The titles
            // never show together, and content scrolling underneath never shows through the compact title.
            float row = Math.max(1, titleRow.getHeight());
            float fade = Math.max(1f, Math.min(dp(18), row * .25f));
            float start = row * .25f;
            float hidden = Math.max(0f, Math.min(1f, (y - start) / fade));
            float solid = Math.max(0f, Math.min(1f, (y - start - fade) / fade));
            float shown = Math.max(0f, Math.min(1f, (y - start - 2 * fade) / fade));
            titleRow.setAlpha(1f - hidden); titleRow.setVisibility(hidden < 1f ? View.VISIBLE : View.INVISIBLE);
            bar.setBackgroundColor(Ui.alpha(BG, solid)); barLine.setAlpha(solid); barRow.setAlpha(shown);
            bar.setVisibility(solid > 0 ? View.VISIBLE : View.INVISIBLE);
            if (buttons != null) buttons.run();
        });
        listInsets = (left, top, right, bottom) -> {
            topSpace.getLayoutParams().height = top + dp(8);
            topSpace.requestLayout();
            bar.getLayoutParams().height = top + dp(56);
            bar.setPadding(left, top, right, 0);
            bar.requestLayout();
            list.setPadding(left, 0, right, bottom);
            View jumps = pane.findViewById(R.id.list_scroll_to_top);
            if (jumps != null && jumps.getParent() instanceof View) ((View) jumps.getParent()).setPadding(dp(16), dp(16), dp(16) + right, dp(16) + bottom);
        };
        applyInsets();
        return listPane = pane;
    }

    /** Status, setup, search, and filters above the list. */
    private void fillListHeader(LinearLayout header) {
        header.removeAllViews();
        statusPill = null;
        if (hiddenView) { fillSearch(header); return; }
        // One card or pill says whether LINE notifications are being processed. Without notification access, the
        // setup card says so in the pill's place, since both would lead to Permissions. Otherwise the pill resumes
        // a paused listener in place and is a plain label while listening; the settings button beside the title
        // opens the Control center.
        boolean demo = ScreenshotDemo.active();
        boolean processing = AppState.prefs(this).getBoolean("master", true);
        boolean access = demo || PermissionChecks.notificationAccess(this);
        boolean accessRequired = !demo && processing && !access;
        if (accessRequired) header.addView(setupCard(true), margins(Ui.fill(), 0, 10, 0, 14));
        else {
            header.addView(statusPill = statusPill(demo || processing), margins(new LinearLayout.LayoutParams(-2, -2), 0, 10, 0, 16));
            if (!demo && PermissionChecks.completed(this) < 3)
                header.addView(setupCard(false), margins(Ui.fill(), 0, 0, 0, 14));
        }
        fillSearch(header);

        // Mode filters, filled in by refreshList with their counts. Hidden conversations have none.
        HorizontalScrollView chips = new HorizontalScrollView(this);
        chips.setHorizontalScrollBarEnabled(false);
        chips.setClipToPadding(false);
        chipRow = Ui.horizontal(this);
        chipRow.setId(R.id.filter_chips);
        chipRow.setPadding(0, dp(12), 0, dp(14));
        chips.addView(chipRow);
        header.addView(chips, Ui.fill());
    }

    /** The search field and Sort and view, searching Conversations or Hidden conversations. */
    private void fillSearch(LinearLayout header) {
        if (hiddenView) chipRow = null;
        String query = listQuery();
        LinearLayout searchRow = Ui.horizontal(this);
        LinearLayout search = Ui.horizontal(this);
        search.setId(R.id.search_input);
        search.setBackground(Ui.rounded(this, color(R.color.surface), 24));
        search.setPadding(dp(14), 0, dp(4), 0);
        ImageView glass = Ui.icon(this, R.drawable.ic_search, MUTED);
        search.addView(glass, Ui.size(this, 20, 20));
        EditText field = new EditText(this);
        field.setId(R.id.search_query);
        Ui.style(field, Ui.Type.BODY, INK);
        field.setHintTextColor(MUTED);
        field.setHint(hiddenView ? R.string.search_hidden_conversations : R.string.search_conversations);
        field.setBackground(null);
        field.setSingleLine(true);
        field.setInputType(android.text.InputType.TYPE_CLASS_TEXT);
        field.setImeOptions(android.view.inputmethod.EditorInfo.IME_ACTION_SEARCH);
        field.setText(query);
        field.setPadding(dp(10), 0, dp(4), 0);
        search.addView(field, new LinearLayout.LayoutParams(0, dp(48), 1));
        ImageButton clear = Ui.iconButton(this, R.drawable.ic_close, getString(R.string.clear_search), MUTED,
            () -> { field.setText(""); field.requestFocus(); });
        clear.setId(R.id.search_clear);
        clear.setVisibility(query.isEmpty() ? View.GONE : View.VISIBLE);
        search.addView(clear, Ui.size(this, 44, 44));
        field.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int start, int count, int after) { }
            @Override public void onTextChanged(CharSequence s, int start, int before, int count) {
                if (hiddenView) hiddenQuery = s.toString(); else conversationQuery = s.toString();
                clear.setVisibility(s.length() > 0 ? View.VISIBLE : View.GONE);
                refreshList();
            }
            @Override public void afterTextChanged(Editable value) { }
        });
        field.setOnEditorActionListener((view, action, event) -> { hideKeyboard(field); return true; });
        searchRow.addView(search, new LinearLayout.LayoutParams(0, dp(48), 1));
        ImageButton arrange = Ui.tonalIconButton(this, R.drawable.ic_tune, getString(R.string.arrange_conversations), this::arrangeSheet);
        arrange.setId(R.id.arrange_conversations);
        LinearLayout.LayoutParams arrangeLayout = Ui.size(this, 48, 48); arrangeLayout.setMarginStart(dp(8));
        searchRow.addView(arrange, arrangeLayout);
        header.addView(searchRow, hiddenView ? margins(Ui.fill(), 0, 16, 0, 14) : Ui.fill());
    }

    /** The search text of the list shown: Conversations or Hidden conversations. */
    private String listQuery() { return hiddenView ? hiddenQuery : conversationQuery; }

    /** Shows Hidden conversations in the list's place, from its row at the end of the list or Sort and view. */
    private void openHiddenConversations() {
        if (hiddenView) return;
        mainScrollPosition = listScroll != null ? listScroll.getScrollY() : listScrollPosition;
        hiddenView = true; hiddenQuery = ""; listScrollPosition = 0;
        // render() keeps the current list's scroll position; this list starts at the top instead.
        listScroll = null;
        render();
    }

    /** Returns to Conversations with its search, filter, and scroll position as they were. */
    private void closeHiddenConversations() {
        if (!hiddenView) return;
        hiddenView = false; hiddenQuery = ""; listScrollPosition = mainScrollPosition;
        if (listScroll != null) hideKeyboard(listScroll);
        listScroll = null;
        render();
    }

    private void rebuildListHeader() {
        View header = listPane == null ? null : listPane.findViewById(R.id.conversation_header);
        if (!(header instanceof LinearLayout)) return;
        boolean focused = header.findFocus() != null;
        fillListHeader((LinearLayout) header);
        if (focused) { View field = header.findViewById(R.id.search_query); if (field != null) field.requestFocus(); }
    }

    private LinearLayout.LayoutParams margins(LinearLayout.LayoutParams layout, float start, float top, float end, float bottom) {
        return Ui.margins(layout, this, start, top, end, bottom);
    }

    /** Whether the app is listening for LINE: a plain label while it is, or a way to resume while paused. */
    private View statusPill(boolean listening) {
        int tint = listening ? ACCENT : color(R.color.paused_text);
        LinearLayout pill = Ui.horizontal(this);
        pill.setId(R.id.status_pill);
        pill.setPadding(dp(8), 0, dp(listening ? 16 : 14), 0);
        pill.setMinimumHeight(dp(40));
        android.graphics.drawable.Drawable pillSurface = Ui.rounded(this,
            color(listening ? R.color.accent_surface : R.color.paused_surface), 20);
        pill.setBackground(listening ? pillSurface : Ui.ripple(this, pillSurface, 20));
        statusPulse = new Ui.Pulse(this, tint, listening);
        pill.addView(statusPulse, Ui.size(this, 28, 28));
        statusText = Ui.text(this, getText(listening ? R.string.listening : R.string.listener_paused), Ui.Type.LABEL, tint);
        statusText.setSingleLine(true);
        LinearLayout.LayoutParams statusLayout = new LinearLayout.LayoutParams(-2, -2); statusLayout.setMarginStart(dp(6));
        pill.addView(statusText, statusLayout);
        if (listening) pill.setContentDescription(statusText.getText());
        else {
            TextView resume = Ui.text(this, getText(R.string.listener_resume), Ui.Type.LABEL, tint);
            resume.setTypeface(resume.getTypeface(), android.graphics.Typeface.BOLD);
            resume.setSingleLine(true);
            LinearLayout.LayoutParams resumeLayout = new LinearLayout.LayoutParams(-2, -2); resumeLayout.setMarginStart(dp(10));
            pill.addView(resume, resumeLayout);
            pill.setContentDescription(getString(R.string.listener_paused_resume_description));
            pill.setOnClickListener(view -> {
                ControlCenterActivity.setProcessing(this, true);
                rebuildListHeader();
                refresh();
            });
            Ui.announceAs(pill, Button.class);
        }
        pill.setFocusable(!listening);
        return pill;
    }

    /**
     * Shown until the required permissions are allowed: progress and a way to finish setup. While notification
     * access is what stops the app from processing LINE notifications, it says so in red.
     */
    private View setupCard(boolean accessRequired) {
        int done = PermissionChecks.completed(this);
        int danger = color(R.color.danger_text);
        CharSequence title = getText(accessRequired ? R.string.listener_access_alert : R.string.finish_setup);
        LinearLayout card = Ui.horizontal(this);
        card.setId(R.id.setup_card);
        card.setPadding(dp(16), dp(14), dp(14), dp(14));
        Ui.surface(card, color(accessRequired ? R.color.danger_surface : R.color.surface), 24);
        Ui.Ring ring = new Ui.Ring(this, done, 3, accessRequired ? danger : ACCENT);
        card.addView(ring, Ui.size(this, 48, 48));
        LinearLayout texts = Ui.vertical(this);
        texts.setPadding(dp(14), 0, dp(8), 0);
        texts.addView(Ui.text(this, title, Ui.Type.HEADLINE, accessRequired ? danger : INK));
        TextView progress = Ui.text(this, getString(R.string.permission_progress, done), Ui.Type.BODY_SMALL, accessRequired ? danger : MUTED);
        texts.addView(progress);
        card.addView(texts, Ui.weight(1));
        card.addView(Ui.icon(this, R.drawable.ic_arrow_forward, accessRequired ? danger : MUTED), Ui.size(this, 20, 20));
        card.setFocusable(true);
        card.setContentDescription(title + ", " + progress.getText());
        Ui.announceAs(card, Button.class);
        card.setOnClickListener(view -> startActivity(new Intent(this, PermissionsActivity.class)));
        return card;
    }

    private void openControlCenter() { startActivity(new Intent(this, ControlCenterActivity.class)); }

    private static int modeFilter(Context context, String id) {
        if (!AppState.enabled(context, id)) return FILTER_OFF;
        if (AppState.muted(context, id)) return FILTER_MUTED;
        return AppState.notificationMode(context, id) == AppState.MODE_NO_POPUP ? FILTER_NO_POPUP : FILTER_POPUP;
    }

    private void refreshList() { if (conversationList != null) updateConversationList(AppState.conversations(this, ScreenshotDemo.now())); }

    private void updateConversationList(List<MessageBuffer.Chat> listed) {
        // Conversations waiting for Undo are already gone from the list.
        List<MessageBuffer.Chat> all = new ArrayList<>(listed);
        all.removeIf(chat -> pendingDeletes.containsKey(chat.id));
        int sort = sortChoice();
        Comparator<MessageBuffer.Chat> byTime = Comparator.comparingLong(MessageBuffer.Chat::latest);
        java.text.Collator collator = java.text.Collator.getInstance(getResources().getConfiguration().getLocales().get(0));
        collator.setStrength(java.text.Collator.SECONDARY);
        Comparator<MessageBuffer.Chat> byName = (a, b) -> collator.compare(a.title, b.title);
        Comparator<MessageBuffer.Chat> order = sort == 1 ? byTime : sort == 2 ? byName : sort == 3 ? byName.reversed() : byTime.reversed();
        List<MessageBuffer.Chat> chats = new ArrayList<>(all);
        Comparator<MessageBuffer.Chat> pinnedFirst = Comparator.comparing(chat -> !AppState.pinned(this, chat.id));
        chats.sort(pinnedFirst.thenComparing(order).thenComparing(chat -> chat.id));
        // Hidden conversations leave Conversations and its counts, and are all that Hidden conversations lists.
        int hiddenCount = 0;
        for (MessageBuffer.Chat chat : all) if (AppState.hidden(this, chat.id)) hiddenCount++;
        String query = listQuery();
        chats.removeIf(chat -> AppState.hidden(this, chat.id) != hiddenView || !matches(chat.title, query));
        int[] counts = new int[5];
        if (!hiddenView) {
            for (MessageBuffer.Chat chat : chats) { counts[FILTER_ALL]++; counts[modeFilter(this, chat.id)]++; }
            updateChips(counts);
            if (filter != FILTER_ALL) chats.removeIf(chat -> modeFilter(this, chat.id) != filter);
        }

        conversationList.removeAllViews();
        conversationList.setBackground(Ui.rounded(this, color(R.color.surface), 24));
        conversationList.setClipToOutline(true);
        if (chipRow != null && chipRow.getParent() instanceof View)
            ((View) chipRow.getParent()).setVisibility(all.isEmpty() ? View.GONE : View.VISIBLE);
        if (hiddenView && chats.isEmpty()) {
            TextView none = Ui.text(this, getText(query.isEmpty() ? R.string.no_hidden_conversations : R.string.no_search_results),
                Ui.Type.BODY, MUTED);
            none.setId(R.id.hidden_conversations_empty);
            none.setGravity(Gravity.CENTER);
            none.setPadding(dp(24), dp(36), dp(24), dp(36));
            conversationList.addView(none, Ui.fill());
            return;
        }
        if (all.isEmpty()) {
            conversationList.setBackground(null);
            conversationList.addView(emptyState(), Ui.fill());
            return;
        }
        if (chats.isEmpty()) {
            int message = !query.isEmpty() ? R.string.no_search_results
                : filter == FILTER_ALL && hiddenCount > 0 ? R.string.all_conversations_hidden : R.string.no_filter_results;
            TextView none = Ui.text(this, getText(message), Ui.Type.BODY, MUTED);
            none.setGravity(Gravity.CENTER);
            none.setPadding(dp(24), dp(36), dp(24), dp(36));
            conversationList.addView(none, Ui.fill());
            if (hiddenCount > 0) addHiddenRow(hiddenCount);
            return;
        }
        boolean compact = AppState.prefs(this).getBoolean(VIEW_KEY, true);
        String position = ModeIcons.position(this);
        ConversationRows.Columns columns = null;
        if (compact) {
            List<Integer> messageCounts = new ArrayList<>(); List<String> times = new ArrayList<>();
            for (MessageBuffer.Chat chat : chats) {
                messageCounts.add(chat.messages.size());
                if (!chat.messages.isEmpty()) times.add(time(chat.latest()));
            }
            columns = ConversationRows.measure(this, messageCounts, times);
        }
        android.content.SharedPreferences prefs = AppState.prefs(this);
        String swipeRight = RowGestures.swipeOrDefault(prefs.getString(RowGestures.SWIPE_RIGHT_KEY, null), RowGestures.SWIPE_RIGHT_DEFAULT);
        String swipeLeft = RowGestures.swipeOrDefault(prefs.getString(RowGestures.SWIPE_LEFT_KEY, null), RowGestures.SWIPE_LEFT_DEFAULT);
        String longPress = RowGestures.longPressOrDefault(prefs.getString(RowGestures.LONG_PRESS_KEY, null));
        boolean shortButtons = prefs.getBoolean(RowGestures.SHORT_BUTTONS_KEY, false);
        openSwipe = null;
        for (int i = 0; i < chats.size(); i++) {
            MessageBuffer.Chat chat = chats.get(i);
            if (i > 0) conversationList.addView(Ui.divider(this, compact ? 78 : 82));
            LinearLayout row = new LinearLayout(this);
            ConversationRows.Item item = item(chat);
            // Modes apply only while enhancement is on; demo modes are fixed fixtures.
            java.util.function.Consumer<View> onMode = !ScreenshotDemo.active() && AppState.enabled(this, chat.id)
                ? anchor -> showModeMenu(anchor, chat) : null;
            if (compact) ConversationRows.compact(this, row, columns, position, item, onMode, getString(R.string.change_notification_mode));
            else ConversationRows.detailed(this, row, item, onMode, getString(R.string.change_notification_mode));
            boolean open = wide && chat.id.equals(selected);
            // Rows are opaque so the action layer behind them shows only while one is swiped aside.
            row.setBackground(Ui.ripple(this, Ui.rounded(this, color(open ? R.color.selected_surface : R.color.surface), 0), 0));
            row.setSelected(open);
            row.setFocusable(true);
            row.setContentDescription(item.pinned ? getString(R.string.read_from_pinned, chat.title) : getString(R.string.read_from, chat.title));
            row.setOnClickListener(view -> openConversation(chat.id));
            RowGestureActions.State state = state(chat);
            RowGestureActions.Target target = target(chat);
            SwipeRow[] swipe = new SwipeRow[1];
            // A long press set to change modes shows actions instead while enhancement is off.
            String held = RowGestures.forConversation(longPress, state.enabled);
            row.setOnLongClickListener(view -> {
                if (!RowGestures.PIN.equals(held) && !RowGestures.HIDE.equals(held)) view.performHapticFeedback(android.view.HapticFeedbackConstants.LONG_PRESS);
                RowGestureActions.run(held, target, swipe[0], null);
                return true;
            });
            // Screen readers cannot swipe, so Delete and both swipe actions are offered on the row as well,
            // each once and not again when the long press already does it.
            java.util.LinkedHashMap<Integer, String> spoken = new java.util.LinkedHashMap<>();
            java.util.Set<String> offered = new java.util.HashSet<>();
            offered.add(held);
            if (offered.add(RowGestures.DELETE)) spoken.put(R.id.delete_conversation_action, RowGestures.DELETE);
            if (RowGestureActions.available(swipeRight, state) && offered.add(swipeRight)) spoken.put(R.id.swipe_right_action, swipeRight);
            if (RowGestureActions.available(swipeLeft, state) && offered.add(swipeLeft)) spoken.put(R.id.swipe_left_action, swipeLeft);
            CharSequence heldLabel = RowGestureActions.spoken(this, held, state);
            row.setAccessibilityDelegate(new View.AccessibilityDelegate() {
                @Override public void onInitializeAccessibilityNodeInfo(View host, android.view.accessibility.AccessibilityNodeInfo info) {
                    super.onInitializeAccessibilityNodeInfo(host, info);
                    info.addAction(new android.view.accessibility.AccessibilityNodeInfo.AccessibilityAction(
                        android.view.accessibility.AccessibilityNodeInfo.ACTION_LONG_CLICK, heldLabel));
                    for (java.util.Map.Entry<Integer, String> entry : spoken.entrySet())
                        info.addAction(new android.view.accessibility.AccessibilityNodeInfo.AccessibilityAction(
                            entry.getKey(), RowGestureActions.spoken(MainActivity.this, entry.getValue(), state)));
                }
                @Override public boolean performAccessibilityAction(View host, int action, android.os.Bundle args) {
                    String chosen = spoken.get(action);
                    if (chosen == null) return super.performAccessibilityAction(host, action, args);
                    RowGestureActions.run(chosen, target, swipe[0], null);
                    return true;
                }
            });
            // Each swipe direction runs the action chosen under Swipe and long press; by default right pins
            // or unpins and left deletes. With short-swipe buttons on, a shorter swipe stops to show them.
            swipe[0] = new SwipeRow(this, row, RowGestureActions.swipe(this, swipeRight, state, target, swipe),
                RowGestureActions.swipe(this, swipeLeft, state, target, swipe),
                RowGestureActions.buttons(this, shortButtons, swipeRight, swipeLeft, state, target, swipe),
                RowGestureActions.buttons(this, shortButtons, swipeLeft, swipeRight, state, target, swipe),
                opened -> { if (openSwipe != null && openSwipe != opened) openSwipe.reset(); openSwipe = opened; });
            swipe[0].setId(R.id.conversation_swipe_row);
            conversationList.addView(swipe[0], Ui.fill());
        }
        if (!hiddenView && hiddenCount > 0) addHiddenRow(hiddenCount);
    }

    /**
     * The row at the end of Conversations that leads to Hidden conversations, shown only while any conversation
     * is hidden, whatever the search or filter.
     */
    private void addHiddenRow(int count) {
        boolean compact = AppState.prefs(this).getBoolean(VIEW_KEY, true);
        if (conversationList.getChildCount() > 0) conversationList.addView(Ui.divider(this, compact ? 78 : 82));
        LinearLayout row = Ui.horizontal(this);
        row.setId(R.id.hidden_conversations_row);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setPadding(dp(16), dp(compact ? 12 : 16), dp(16), dp(compact ? 12 : 16));
        row.setMinimumHeight(dp(64));
        row.setBackground(Ui.ripple(this, Ui.rounded(this, color(R.color.surface), 0), 0));
        FrameLayout badge = new FrameLayout(this);
        badge.setBackground(Ui.rounded(this, color(R.color.neutral_surface), 24));
        ImageView eye = Ui.icon(this, R.drawable.ic_hide, MUTED);
        badge.addView(eye, new FrameLayout.LayoutParams(dp(22), dp(22), Gravity.CENTER));
        row.addView(badge, Ui.size(this, 48, 48));
        TextView label = Ui.text(this, getText(R.string.hidden_conversations), Ui.Type.HEADLINE, INK);
        label.setSingleLine(true);
        label.setEllipsize(android.text.TextUtils.TruncateAt.END);
        label.setPadding(dp(14), 0, dp(8), 0);
        row.addView(label, Ui.weight(1));
        TextView number = Ui.text(this, String.valueOf(count), Ui.Type.LABEL, ACCENT);
        number.setGravity(Gravity.CENTER);
        number.setMinWidth(dp(28));
        number.setPadding(dp(8), dp(2), dp(8), dp(2));
        number.setBackground(Ui.rounded(this, color(R.color.accent_surface), 14));
        row.addView(number, new LinearLayout.LayoutParams(-2, -2));
        LinearLayout.LayoutParams arrowLayout = Ui.size(this, 20, 20); arrowLayout.setMarginStart(dp(8));
        row.addView(Ui.icon(this, R.drawable.ic_arrow_forward, MUTED), arrowLayout);
        row.setFocusable(true);
        row.setContentDescription(getResources().getQuantityString(R.plurals.hidden_conversations_count, count, count));
        Ui.announceAs(row, Button.class);
        row.setOnClickListener(view -> openHiddenConversations());
        conversationList.addView(row, Ui.fill());
    }

    /** The conversation's pin, mute, mode, and enhancement, as gesture icons and labels show them. */
    private RowGestureActions.State state(MessageBuffer.Chat chat) {
        RowGestureActions.State state = new RowGestureActions.State();
        state.pinned = AppState.pinned(this, chat.id);
        state.hidden = AppState.hidden(this, chat.id);
        state.muted = AppState.muted(this, chat.id);
        state.enabled = AppState.enabled(this, chat.id);
        state.mode = AppState.notificationMode(this, chat.id);
        return state;
    }

    /** What each gesture action does to a conversation in this list. */
    private RowGestureActions.Target target(MessageBuffer.Chat chat) {
        return new RowGestureActions.Target() {
            @Override public void pin(View row) { togglePin(row, chat); }
            @Override public void hide(View row) { toggleHidden(row, chat); }
            @Override public void mute(View row) { toggleMute(row, chat); }
            @Override public void mode(View row) { showModeMenu(row, chat); }
            @Override public void enhance(View row) { toggleEnhancement(row, chat); }
            @Override public void openLine() { confirmOpenLine(chat.id); }
            @Override public void dismiss() { dismissNotification(chat); }
            @Override public void clear() { confirmClearPreviews(chat); }
            @Override public void delete(Runnable cancelled) { deleteFromGesture(chat, cancelled); }
            @Override public void actions() { conversationActions(chat); }
        };
    }

    /** Refreshes what shows a conversation after its settings change: the open view as well as the list. */
    private void conversationChanged(MessageBuffer.Chat chat) {
        if (chat.id.equals(selected)) rebuildChat(); else refreshList();
    }

    private void toast(int text, MessageBuffer.Chat chat) {
        android.widget.Toast.makeText(this, getString(text, chat.title), android.widget.Toast.LENGTH_SHORT).show();
    }

    /** Sets a conversation's notification mode from the actions sheet or the conversation's rule card. */
    private void setMode(MessageBuffer.Chat chat, int mode) {
        if (!ScreenshotDemo.active()) AppState.rememberConversation(this, chat);
        AppState.setNotificationMode(this, chat.id, mode);
        apply(chat.id);
        conversationChanged(chat);
    }

    /** Mutes or unmutes a conversation; its mode icon updates and a toast names the change. */
    private void toggleMute(View row, MessageBuffer.Chat chat) {
        boolean muted = AppState.toggleMute(this, chat);
        row.performHapticFeedback(android.view.HapticFeedbackConstants.LONG_PRESS);
        apply(chat.id);
        conversationChanged(chat);
        toast(muted ? R.string.muted_conversation : R.string.unmuted_conversation, chat);
    }

    /** Mutes for a set time from the actions sheet; the mode returns by itself when it ends. */
    private void muteFor(MessageBuffer.Chat chat, long duration) {
        AppState.muteUntil(this, chat, System.currentTimeMillis() + duration);
        apply(chat.id);
        conversationChanged(chat);
        refresh();
        toast(R.string.muted_conversation, chat);
    }

    private void toggleEnhancement(View row, MessageBuffer.Chat chat) {
        boolean on = !AppState.enabled(this, chat.id);
        row.performHapticFeedback(android.view.HapticFeedbackConstants.LONG_PRESS);
        AppState.setEnabled(this, chat, on);
        apply(chat.id);
        conversationChanged(chat);
        toast(on ? R.string.enhancement_on_toast : R.string.enhancement_off_toast, chat);
    }

    /** Removes the conversation's enhanced notification, if one is showing; nothing else changes. */
    private void dismissNotification(MessageBuffer.Chat chat) {
        NotificationManager manager = getSystemService(NotificationManager.class);
        boolean showing = false;
        if (!ScreenshotDemo.active()) for (android.service.notification.StatusBarNotification posted : manager.getActiveNotifications())
            if (posted.getId() == 1 && chat.id.equals(posted.getTag())) showing = true;
        if (showing) manager.cancel(chat.id, 1);
        toast(showing ? R.string.dismissed_notification : R.string.no_notification_to_dismiss, chat);
    }

    private AlertDialog confirmClearPreviews(MessageBuffer.Chat chat) {
        return StyledDialogs.confirm(this, R.drawable.ic_clear_all, R.string.clear_previews_question,
            getString(R.string.clear_previews_message, chat.title), null, R.string.cancel, R.string.clear, true, () -> {
                AppState.clearConversationPreviews(this, chat.id);
                if (chat.id.equals(selected) && !AppState.configured(this, chat.id)) closeConversation();
                else { conversationChanged(chat); refresh(); }
                toast(R.string.cleared_previews, chat);
            }, null);
    }

    /** Deletes from a swipe, long press, or button: with Undo when that is on, otherwise after asking. */
    private void deleteFromGesture(MessageBuffer.Chat chat, Runnable cancelled) {
        if (AppState.prefs(this).getBoolean(RowGestures.DELETE_UNDO_KEY, RowGestures.DELETE_UNDO_DEFAULT)) deleteWithUndo(chat);
        else confirmDeleteConversation(chat, cancelled);
    }

    /** Hides the conversation at once and deletes it after a few seconds unless Undo is chosen. */
    private void deleteWithUndo(MessageBuffer.Chat chat) {
        commitDeletes();
        pendingDeletes.put(chat.id, chat);
        if (chat.id.equals(selected)) closeConversation(); else refreshList();
        LinearLayout bar = Ui.horizontal(this);
        bar.setId(R.id.undo_bar);
        bar.setGravity(Gravity.CENTER_VERTICAL);
        bar.setPadding(dp(20), dp(6), dp(8), dp(6));
        bar.setBackground(Ui.rounded(this, INK, 16));
        bar.setElevation(dp(6));
        TextView text = Ui.text(this, getString(R.string.deleted_conversation, chat.title), Ui.Type.BODY, BG);
        text.setMaxLines(2);
        bar.addView(text, Ui.weight(1));
        TextView undo = Ui.text(this, getText(R.string.undo), Ui.Type.LABEL, color(R.color.accent_surface));
        undo.setId(R.id.undo_button);
        undo.setTypeface(Ui.MEDIUM);
        undo.setGravity(Gravity.CENTER);
        undo.setPadding(dp(16), dp(12), dp(16), dp(12));
        undo.setMinWidth(dp(64));
        undo.setBackground(Ui.ripple(this, null, 12));
        Ui.announceAs(undo, Button.class);
        undo.setOnClickListener(view -> undoDeletes());
        bar.addView(undo, new LinearLayout.LayoutParams(-2, -2));
        undoBar = bar;
        attachUndoBar();
        bar.announceForAccessibility(text.getText());
        // Five seconds, or longer when Accessibility asks for more time to act.
        int wait = Build.VERSION.SDK_INT >= 29 ? getSystemService(android.view.accessibility.AccessibilityManager.class)
            .getRecommendedTimeoutMillis(5000, android.view.accessibility.AccessibilityManager.FLAG_CONTENT_TEXT
                | android.view.accessibility.AccessibilityManager.FLAG_CONTENT_CONTROLS) : 5000;
        handler.postDelayed(commitDeletes, wait);
    }

    /** Places the Undo bar at the bottom of the current page, above the navigation bar. */
    private void attachUndoBar() {
        if (undoBar == null || root == null) return;
        if (undoBar.getParent() instanceof ViewGroup) ((ViewGroup) undoBar.getParent()).removeView(undoBar);
        FrameLayout.LayoutParams layout = new FrameLayout.LayoutParams(-1, -2, Gravity.BOTTOM);
        layout.setMargins(dp(16), 0, dp(16), dp(16) + insets[3]);
        root.addView(undoBar, layout);
    }

    private void removeUndoBar() {
        handler.removeCallbacks(commitDeletes);
        if (undoBar != null && undoBar.getParent() instanceof ViewGroup) ((ViewGroup) undoBar.getParent()).removeView(undoBar);
        undoBar = null;
    }

    private void undoDeletes() {
        removeUndoBar();
        pendingDeletes.clear();
        refreshList();
    }

    /** Deletes any conversation still waiting for Undo; also run when the page is left. */
    private void commitDeletes() {
        removeUndoBar();
        if (pendingDeletes.isEmpty()) return;
        List<String> ids = new ArrayList<>(pendingDeletes.keySet());
        pendingDeletes.clear();
        for (String id : ids) AppState.deleteConversation(this, id);
        refreshList();
    }

    /** A sheet naming the conversation with every action, for a long press, swipe, or button set to Show actions. */
    private AlertDialog conversationActions(MessageBuffer.Chat chat) {
        AlertDialog[] shown = new AlertDialog[1];
        LinearLayout content = StyledDialogs.content(this, R.drawable.ic_more, R.string.conversation_actions, (CharSequence) null, false, null);
        content.addView(nameCard(chat), Ui.fill());
        boolean pinned = AppState.pinned(this, chat.id);
        boolean enabled = AppState.enabled(this, chat.id);
        LinearLayout pin = Ui.group(this);
        pin.setBackground(Ui.rounded(this, color(R.color.neutral_surface), 20));
        Rows.link(pin, R.id.conversation_actions_pin, R.drawable.ic_pin, getText(pinned ? R.string.unpin : R.string.pin_to_top), null,
            () -> { shown[0].dismiss(); togglePin(content, chat); });
        boolean hidden = AppState.hidden(this, chat.id);
        Rows.link(pin, R.id.conversation_actions_hide, hidden ? R.drawable.ic_unhide : R.drawable.ic_hide,
            getText(hidden ? R.string.unhide : R.string.hide), null, () -> { shown[0].dismiss(); toggleHidden(content, chat); });
        // Modes apply only while enhancement is on, so the sheet offers them only then.
        if (enabled) {
            int current = AppState.muted(this, chat.id) ? AppState.MODE_MUTE : AppState.notificationMode(this, chat.id);
            int[] modeLabels = {R.string.mode_popup, R.string.mode_no_popup, R.string.mode_mute};
            String style = ModeIcons.style(this);
            Rows.value(pin, R.id.conversation_actions_mode, ModeIcons.icon(style, current), getText(R.string.notification_mode),
                getText(modeLabels[current]), () -> {
                    shown[0].dismiss();
                    CharSequence[] labels = new CharSequence[modeLabels.length];
                    int[] icons = new int[modeLabels.length];
                    for (int mode = 0; mode < labels.length; mode++) { labels[mode] = getText(modeLabels[mode]); icons[mode] = ModeIcons.icon(style, mode); }
                    StyledDialogs.choice(this, ModeIcons.icon(style, current), R.string.notification_mode, null, labels, null, icons, current,
                        choice -> setMode(chat, choice));
                });
            boolean muted = current == AppState.MODE_MUTE;
            long until = AppState.mutedUntil(this, chat.id);
            CharSequence mutedDetail = muted && until > 0 && AppState.notificationMode(this, chat.id) != AppState.MODE_MUTE
                ? getString(R.string.muted_until_time, time(until)) : null;
            Rows.link(pin, R.id.conversation_actions_mute, muted ? R.drawable.ic_mode_popup_bell : R.drawable.ic_mode_mute,
                getText(muted ? R.string.unmute : R.string.mute), mutedDetail, () -> {
                    shown[0].dismiss();
                    if (muted) { toggleMute(content, chat); return; }
                    // Muting from the sheet can last a set time; the mode comes back by itself when it ends.
                    long hour = 60 * 60 * 1000L;
                    long[] durations = {0, hour, 8 * hour, 24 * hour};
                    int[] durationLabels = {R.string.mute_until_off, R.string.mute_one_hour, R.string.mute_eight_hours, R.string.mute_one_day};
                    CharSequence[] labels = new CharSequence[durations.length];
                    for (int i = 0; i < labels.length; i++) labels[i] = getText(durationLabels[i]);
                    StyledDialogs.choice(this, R.drawable.ic_mode_mute, R.string.mute, null, labels, null, null, -1, which -> {
                        if (durations[which] == 0) toggleMute(content, chat); else muteFor(chat, durations[which]);
                    });
                });
        }
        Rows.link(pin, R.id.conversation_actions_enhance, enabled ? R.drawable.ic_enhancement_off : R.drawable.ic_enhancement_on,
            getText(enabled ? R.string.enhance_off : R.string.enhance_on), null, () -> { shown[0].dismiss(); toggleEnhancement(content, chat); });
        Rows.link(pin, R.id.conversation_actions_open_line, R.drawable.ic_open_external, getText(R.string.open_line), null,
            () -> { shown[0].dismiss(); confirmOpenLine(chat.id); });
        Rows.link(pin, R.id.conversation_actions_dismiss, R.drawable.ic_close, getText(R.string.dismiss_notification), null,
            () -> { shown[0].dismiss(); dismissNotification(chat); });
        content.addView(pin, margins(Ui.fill(), 0, 18, 0, 0));
        LinearLayout danger = Ui.group(this);
        danger.setBackground(Ui.rounded(this, color(R.color.neutral_surface), 20));
        Rows.danger(danger, R.id.conversation_actions_clear, R.drawable.ic_clear_all, getText(R.string.clear_previews), null,
            () -> { shown[0].dismiss(); confirmClearPreviews(chat); });
        Rows.danger(danger, R.id.conversation_actions_delete, R.drawable.ic_delete, getText(R.string.delete_conversation),
            getText(R.string.delete_conversation_clears), () -> { shown[0].dismiss(); confirmDeleteConversation(chat, null); });
        content.addView(danger, margins(Ui.fill(), 0, 12, 0, 0));
        LinearLayout actions = StyledDialogs.actions(this);
        StyledDialogs.action(this, actions, R.string.cancel, () -> shown[0].cancel()).setId(android.R.id.button2);
        content.addView(actions, Ui.fill());
        shown[0] = StyledDialogs.presentMenu(this, content);
        return shown[0];
    }

    /** Pins or unpins a row from a long press, swipe, or the actions sheet; the list reorders at once and a toast names the change. */
    private void togglePin(View row, MessageBuffer.Chat chat) {
        boolean pin = !AppState.pinned(this, chat.id);
        row.performHapticFeedback(android.view.HapticFeedbackConstants.LONG_PRESS);
        AppState.setPinned(this, chat, pin);
        refreshList();
        toast(pin ? R.string.pinned_conversation : R.string.unpinned_conversation, chat);
    }

    /**
     * Hides a row from the main list or shows it there again, from a long press, swipe, or the actions sheet;
     * the list updates at once and a toast names the change.
     */
    private void toggleHidden(View row, MessageBuffer.Chat chat) {
        boolean hide = !AppState.hidden(this, chat.id);
        row.performHapticFeedback(android.view.HapticFeedbackConstants.LONG_PRESS);
        AppState.setHidden(this, chat, hide);
        refreshList();
        toast(hide ? R.string.hidden_conversation : R.string.unhidden_conversation, chat);
    }

    private ConversationRows.Item item(MessageBuffer.Chat chat) {
        ConversationRows.Item item = new ConversationRows.Item();
        item.id = chat.id; item.title = chat.title; item.count = chat.messages.size();
        item.preview = chat.messages.isEmpty() ? getString(R.string.no_conversation_history) : chat.messages.get(chat.messages.size() - 1).text;
        item.time = chat.messages.isEmpty() ? "" : time(chat.latest());
        item.pinned = AppState.pinned(this, chat.id);
        boolean enabled = AppState.enabled(this, chat.id);
        int mode = AppState.muted(this, chat.id) ? AppState.MODE_MUTE : AppState.notificationMode(this, chat.id);
        item.state = getString(!enabled ? R.string.enhancement_off : mode == AppState.MODE_MUTE ? R.string.muted
            : mode == AppState.MODE_NO_POPUP ? R.string.mode_no_popup : R.string.mode_popup);
        item.icon = !enabled ? R.drawable.ic_enhancement_off : ModeIcons.icon(this, mode);
        return item;
    }

    private void updateChips(int[] counts) {
        if (chipRow == null) return;
        int[] labels = {R.string.filter_all, R.string.filter_popup, R.string.filter_no_popup, R.string.filter_muted, R.string.filter_off};
        int[] ids = {R.id.filter_all, R.id.filter_popup, R.id.filter_no_popup, R.id.filter_muted, R.id.filter_off};
        chipRow.removeAllViews();
        for (int i = 0; i < labels.length; i++) {
            if (i != FILTER_ALL && counts[i] == 0 && filter != i) continue;
            int choice = i;
            Ui.Chip chip = new Ui.Chip(this, "");
            chip.setId(ids[i]);
            chip.setText(getString(R.string.filter_count, getString(labels[i]), counts[i]));
            chip.setChecked(filter == i);
            chip.setOnClickListener(view -> {
                filter = filter == choice ? FILTER_ALL : choice;
                refreshList();
                if (listScroll != null && conversationList != null) {
                    View header = listPane.findViewById(R.id.conversation_header);
                    if (listScroll.getScrollY() > header.getBottom()) listScroll.smoothScrollTo(0, header.getTop());
                }
            });
            LinearLayout.LayoutParams layout = new LinearLayout.LayoutParams(-2, -2);
            if (chipRow.getChildCount() > 0) layout.setMarginStart(dp(8));
            chipRow.addView(chip, layout);
        }
    }

    private View emptyState() {
        LinearLayout empty = Ui.vertical(this);
        empty.setId(R.id.empty_state);
        empty.setGravity(Gravity.CENTER_HORIZONTAL);
        empty.setPadding(dp(12), dp(8), dp(12), dp(24));
        View artwork = ThemePreset.current(this) == ThemePreset.LOVEBIRDS ? ThemePreset.birds(this) : new Ui.Bubbles(this);
        empty.addView(artwork, new LinearLayout.LayoutParams(-1, dp(180)));
        TextView heading = Ui.heading(this, getText(R.string.empty_heading), Ui.Type.TITLE, INK);
        heading.setGravity(Gravity.CENTER);
        empty.addView(heading, margins(Ui.fill(), 0, 8, 0, 0));
        TextView detail = Ui.text(this, getText(R.string.empty_detail), Ui.Type.BODY, MUTED);
        detail.setGravity(Gravity.CENTER);
        empty.addView(detail, margins(Ui.fill(), 0, 10, 0, 0));
        TextView limit = Ui.text(this, getText(R.string.empty_limit), Ui.Type.BODY_SMALL, MUTED);
        limit.setGravity(Gravity.CENTER);
        limit.setPadding(dp(16), dp(14), dp(16), dp(14));
        limit.setBackground(Ui.rounded(this, color(R.color.neutral_surface), 18));
        empty.addView(limit, margins(Ui.fill(), 0, 18, 0, 0));
        Button features = Ui.button(this, getText(R.string.view_features), R.drawable.ic_features, Ui.Kind.TEXT,
            () -> startActivity(new Intent(this, FeaturesActivity.class)));
        empty.addView(features, margins(new LinearLayout.LayoutParams(-2, -2), 0, 8, 0, 0));
        return empty;
    }

    private int sortChoice() {
        int sort = AppState.prefs(this).getInt(SORT_KEY, 0);
        return sort < 0 || sort > 3 ? 0 : sort;
    }

    /** Sort order and view type for the list, applied as they are chosen. */
    private void arrangeSheet() {
        AlertDialog[] shown = new AlertDialog[1];
        LinearLayout content = StyledDialogs.content(this, R.drawable.ic_tune, R.string.arrange_conversations, null, false, null);
        content.addView(Ui.text(this, getText(R.string.view_type), Ui.Type.OVERLINE, ACCENT), margins(Ui.fill(), 2, 4, 0, 10));
        boolean compact = AppState.prefs(this).getBoolean(VIEW_KEY, true);
        LinearLayout views = Ui.segmented(this, new CharSequence[] {getText(R.string.view_normal), getText(R.string.view_detail)},
            new int[] {R.drawable.ic_view_compact, R.drawable.ic_view_detailed}, compact ? 0 : 1, which -> {
                AppState.prefs(this).edit().putBoolean(VIEW_KEY, which == 0).apply();
                refreshList();
            });
        views.setId(R.id.arrange_view);
        content.addView(views, Ui.fill());
        content.addView(Ui.text(this, getText(R.string.sort_by), Ui.Type.OVERLINE, ACCENT), margins(Ui.fill(), 2, 22, 0, 6));
        int[] labels = {R.string.sort_latest_default, R.string.sort_oldest, R.string.sort_name_ascending, R.string.sort_name_descending};
        int[] icons = {R.drawable.ic_sort_time_up, R.drawable.ic_sort_time_down, R.drawable.ic_sort_name_up, R.drawable.ic_sort_name_down};
        LinearLayout sorts = Ui.vertical(this);
        sorts.setId(R.id.arrange_sort);
        for (int i = 0; i < labels.length; i++) {
            int choice = i;
            Ui.ChoiceRow row = new Ui.ChoiceRow(this, getText(labels[i]), null, icons[i]);
            row.setChecked(i == sortChoice());
            row.setOnClickListener(view -> {
                AppState.prefs(this).edit().putInt(SORT_KEY, choice).apply();
                for (int j = 0; j < sorts.getChildCount(); j++) ((Checkable) sorts.getChildAt(j)).setChecked(j == choice);
                refreshList();
            });
            sorts.addView(row, Ui.fill());
        }
        content.addView(sorts, margins(Ui.fill(), -8, 0, -8, 0));
        LinearLayout more = Ui.group(this);
        more.setBackground(Ui.rounded(this, color(R.color.neutral_surface), 20));
        // Hidden conversations is always reachable here, even with nothing hidden.
        if (!hiddenView) {
            int hidden = 0;
            for (MessageBuffer.Chat chat : AppState.conversations(this, ScreenshotDemo.now())) if (AppState.hidden(this, chat.id)) hidden++;
            Rows.link(more, R.id.arrange_hidden_conversations, R.drawable.ic_hide, getText(R.string.hidden_conversations),
                hidden == 0 ? getText(R.string.no_hidden_conversations)
                    : getResources().getQuantityString(R.plurals.hidden_count, hidden, hidden), () -> {
                    shown[0].dismiss();
                    openHiddenConversations();
                });
        }
        Rows.link(more, R.id.arrange_more, R.drawable.ic_chat, getText(R.string.category_conversation_list),
            getText(R.string.arrange_more_detail), () -> {
                shown[0].dismiss();
                startActivity(new Intent(this, ConversationSettingsActivity.class));
            });
        content.addView(more, margins(Ui.fill(), 0, 14, 0, 0));
        LinearLayout actions = StyledDialogs.actions(this);
        StyledDialogs.primary(this, actions, R.string.done, false, () -> shown[0].dismiss()).setId(android.R.id.button1);
        content.addView(actions, Ui.fill());
        shown[0] = StyledDialogs.presentMenu(this, content);
    }

    // ---------------------------------------------------------------- one conversation

    private View buildChatPane() {
        clearChat();
        MessageBuffer.Chat chat = null;
        if (selected != null) for (MessageBuffer.Chat c : AppState.conversations(this, ScreenshotDemo.now()))
            if (c.id.equals(selected)) chat = c;
        LinearLayout pane = Ui.vertical(this);
        pane.setId(R.id.conversation_pane);
        chatPane = pane;
        if (selected == null) {
            // Wide screens with nothing open: an invitation to choose a conversation.
            LinearLayout placeholder = Ui.vertical(this);
            placeholder.setGravity(Gravity.CENTER);
            placeholder.setPadding(dp(40), dp(40), dp(40), dp(40));
            placeholder.addView(new Ui.Bubbles(this), new LinearLayout.LayoutParams(-1, dp(200)));
            TextView hint = Ui.text(this, getText(R.string.select_conversation), Ui.Type.BODY, MUTED);
            hint.setGravity(Gravity.CENTER);
            placeholder.addView(hint, margins(Ui.fill(), 0, 12, 0, 0));
            pane.addView(placeholder, new LinearLayout.LayoutParams(-1, -1));
            chatInsets = (left, top, right, bottom) -> placeholder.setPadding(dp(40) + left, dp(40) + top, dp(40) + right, dp(40) + bottom);
            return pane;
        }
        MessageBuffer.Chat found = chat;
        String title = found != null ? found.title : getString(R.string.preview_cleared);

        // The app bar: back, avatar and name, search, and the conversation's options.
        FrameLayout barFrame = new FrameLayout(this);
        LinearLayout bar = Ui.horizontal(this);
        bar.setId(R.id.conversation_bar);
        bar.setPadding(dp(wide ? 16 : 6), 0, dp(6), 0);
        barFrame.addView(bar, new FrameLayout.LayoutParams(-1, dp(64), Gravity.BOTTOM));
        pane.addView(barFrame, new LinearLayout.LayoutParams(-1, dp(64)));
        fillChatBar(bar, found, title);

        FrameLayout body = new FrameLayout(this);
        pane.addView(body, new LinearLayout.LayoutParams(-1, 0, 1));
        chatScroll = new ScrollView(this);
        chatScroll.setId(R.id.conversation_scroll);
        chatScroll.setClipToPadding(false);
        body.addView(chatScroll, new FrameLayout.LayoutParams(-1, -1));
        Ui.Column column = new Ui.Column(this, 760);
        int side = dp(Ui.wide(this) ? 24 : 14);
        column.setPadding(side, dp(4), side, dp(scrollButtonsEnabled ? 88 : 20));
        chatScroll.addView(column, new FrameLayout.LayoutParams(-1, -2));

        LinearLayout bottomBar = null;
        View rulePanel = null;
        if (found == null) {
            LinearLayout cleared = Ui.group(this);
            cleared.setPadding(dp(20), dp(18), dp(20), dp(18));
            cleared.addView(Ui.heading(this, getText(R.string.preview_cleared), Ui.Type.HEADLINE, INK));
            TextView detail = Ui.text(this, getText(R.string.preview_cleared_detail), Ui.Type.BODY_SMALL, MUTED);
            detail.setPadding(0, dp(6), 0, 0);
            cleared.addView(detail);
            column.addView(cleared, margins(Ui.fill(), 0, 8, 0, 0));
        } else {
            column.setPadding(side, dp(8), side, dp(scrollButtonsEnabled ? 88 : 20));
            // The card scrolls with the messages; once it has gone under the app bar, a pinned summary
            // overlays the messages instead. The overlay never changes the scroll view's size, so folding
            // or opening it cannot move the messages and refold itself.
            View card = ruleCard(found);
            column.addView(card, margins(Ui.fill(), 0, 0, 0, 12));
            rulePanel = rulePanel(found, side, card);
            body.addView(rulePanel, new FrameLayout.LayoutParams(-1, -2, Gravity.TOP));
            TextView note = Ui.text(this, getText(R.string.retention_notice), Ui.Type.CAPTION, ChatBubbles.pillText(this));
            note.setId(R.id.retention_note);
            note.setGravity(Gravity.CENTER);
            note.setPadding(dp(14), dp(8), dp(14), dp(8));
            note.setBackground(Ui.rounded(this, ChatBubbles.pillColor(this), 14));
            column.addView(note, margins(Ui.fill(), 20, 0, 20, 6));
            messageList = Ui.vertical(this);
            messageList.setId(R.id.message_list);
            column.addView(messageList, Ui.fill());
            previewControls = controlsState(found);

            // Opening LINE is the main action, so it stays in reach at the bottom.
            bottomBar = Ui.horizontal(this);
            bottomBar.setId(R.id.conversation_actions);
            // While searching, the keyboard needs the room; the bar returns when search closes.
            bottomBar.setVisibility(messageSearchOpen ? View.GONE : View.VISIBLE);
            bottomBar.setPadding(dp(16), dp(10), dp(16), dp(12));
            bottomBar.setBackgroundColor(BG);
            Button open = Ui.button(this, getText(R.string.open_chat_line), R.drawable.ic_open_external, Ui.Kind.FILLED,
                () -> confirmOpenLine(found.id));
            open.setId(R.id.open_chat_line_button);
            // The button keeps to the reading column's width on wide screens.
            Ui.Column cap = new Ui.Column(this, 728);
            cap.addView(open, Ui.fill());
            bottomBar.addView(cap, Ui.weight(1));
            pane.addView(bottomBar, Ui.fill());
        }
        Runnable buttons = scrollButtons(body, chatScroll, R.id.scroll_to_top, R.id.scroll_to_bottom, 0);
        View cover = rulePanel;
        Runnable floatingDate = found == null ? null : floatingDate(body, cover);
        ScrollView current = chatScroll;
        current.setOnScrollChangeListener((view, x, y, oldX, oldY) -> {
            if (chatScroll == current && rulesUpdate != null) rulesUpdate.run();
            // The pinned summary casts its own shadow; otherwise the app bar does once the messages scroll.
            barFrame.setElevation(y > 0 && (cover == null || cover.getVisibility() != View.VISIBLE) ? dp(2) : 0);
            if (buttons != null) buttons.run();
            if (floatingDate != null) floatingDate.run();
        });
        barFrame.setBackgroundColor(BG);
        LinearLayout finalBottom = bottomBar;
        chatInsets = (left, top, right, bottom) -> {
            barFrame.getLayoutParams().height = top + dp(64);
            barFrame.setPadding(left, top, right, 0);
            barFrame.requestLayout();
            current.setPadding(left, 0, right, finalBottom == null ? bottom : 0);
            if (finalBottom != null) finalBottom.setPadding(dp(16) + left, dp(10), dp(16) + right, dp(12) + bottom);
        };
        applyInsets();
        return pane;
    }

    private void fillChatBar(LinearLayout bar, MessageBuffer.Chat chat, String title) {
        bar.removeAllViews();
        View actions = chatPane == null ? null : chatPane.findViewById(R.id.conversation_actions);
        if (actions != null) actions.setVisibility(messageSearchOpen ? View.GONE : View.VISIBLE);
        if (messageSearchOpen && chat != null) {
            ImageButton close = Ui.iconButton(this, R.drawable.ic_arrow_back, getString(R.string.close_search), INK, this::closeMessageSearch);
            close.setId(R.id.search_close);
            bar.addView(close);
            EditText field = new EditText(this);
            field.setId(R.id.search_query);
            Ui.style(field, Ui.Type.BODY, INK);
            field.setHintTextColor(MUTED); field.setHint(R.string.search_messages);
            field.setBackground(Ui.rounded(this, color(R.color.surface), 22));
            field.setPadding(dp(16), 0, dp(16), 0);
            field.setSingleLine(true); field.setInputType(android.text.InputType.TYPE_CLASS_TEXT);
            field.setImeOptions(android.view.inputmethod.EditorInfo.IME_ACTION_SEARCH);
            field.setText(messageQuery); field.setSelection(field.length());
            bar.addView(field, new LinearLayout.LayoutParams(0, dp(44), 1));
            ImageButton clear = Ui.iconButton(this, R.drawable.ic_close, getString(R.string.clear_search), MUTED,
                () -> { field.setText(""); field.requestFocus(); });
            clear.setId(R.id.search_clear);
            clear.setVisibility(messageQuery.isEmpty() ? View.INVISIBLE : View.VISIBLE);
            bar.addView(clear);
            field.addTextChangedListener(new TextWatcher() {
                @Override public void beforeTextChanged(CharSequence s, int start, int count, int after) { }
                @Override public void onTextChanged(CharSequence s, int start, int before, int count) {
                    messageQuery = s.toString();
                    clear.setVisibility(s.length() > 0 ? View.VISIBLE : View.INVISIBLE);
                    refresh();
                }
                @Override public void afterTextChanged(Editable value) { }
            });
            field.setOnEditorActionListener((view, action, event) -> { hideKeyboard(field); return true; });
            field.post(() -> {
                field.requestFocus();
                getSystemService(android.view.inputmethod.InputMethodManager.class).showSoftInput(field, 0);
            });
            return;
        }
        if (!wide) {
            ImageButton back = Ui.iconButton(this, R.drawable.ic_arrow_back, getString(R.string.all_conversations), INK, this::closeConversation);
            back.setId(R.id.conversation_back);
            bar.addView(back);
        }
        ImageView avatar = Ui.avatar(this, chat == null ? null : chat.id, title, 40);
        LinearLayout.LayoutParams avatarLayout = Ui.size(this, 40, 40);
        avatarLayout.setMarginStart(dp(wide ? 0 : 2)); avatarLayout.setMarginEnd(dp(12));
        bar.addView(avatar, avatarLayout);
        LinearLayout names = Ui.vertical(this);
        TextView name = Ui.heading(this, title, Ui.Type.HEADLINE, INK);
        name.setId(R.id.conversation_title);
        name.setSingleLine(true); name.setEllipsize(android.text.TextUtils.TruncateAt.END);
        names.addView(name);
        TextView subtitle = Ui.text(this, getText(R.string.preview_subtitle), Ui.Type.CAPTION, MUTED);
        subtitle.setId(R.id.conversation_sender);
        subtitle.setSingleLine(true); subtitle.setEllipsize(android.text.TextUtils.TruncateAt.END);
        names.addView(subtitle);
        bar.addView(names, Ui.weight(1));
        if (chat == null) return;
        ImageButton search = Ui.iconButton(this, R.drawable.ic_search, getString(R.string.search_messages), INK, () -> {
            messageSearchOpen = true;
            fillChatBar(bar, chat, title);
        });
        search.setId(R.id.search_open);
        bar.addView(search);
        ImageButton more = Ui.iconButton(this, R.drawable.ic_more, getString(R.string.conversation_options), INK, () -> optionsSheet(chat));
        more.setId(R.id.conversation_more);
        bar.addView(more);
    }

    private void closeMessageSearch() {
        View focused = getCurrentFocus();
        if (focused != null) { hideKeyboard(focused); focused.clearFocus(); }
        messageSearchOpen = false; messageQuery = "";
        if (chatPane != null) {
            LinearLayout bar = chatPane.findViewById(R.id.conversation_bar);
            MessageBuffer.Chat chat = currentChat();
            if (bar != null) fillChatBar(bar, chat, chat == null ? getString(R.string.preview_cleared) : chat.title);
        }
        refresh();
    }

    private MessageBuffer.Chat currentChat() {
        if (selected == null) return null;
        for (MessageBuffer.Chat chat : AppState.conversations(this, ScreenshotDemo.now())) if (chat.id.equals(selected)) return chat;
        return null;
    }

    /**
     * The pinned side of the conversation's rules. The full card scrolls with the messages, so at the top it is
     * simply open. Once it has scrolled under the app bar, this overlay pins a one-line summary there; tapping it
     * opens a copy of the card over the messages, and a handle under that copy folds it. Back at the top the
     * overlay hides because the card itself is in view. The overlay floats over the scroll view instead of
     * pushing it, so folding never changes how far the messages can scroll, and a conversation too short to
     * scroll the card away never folds it.
     */
    private View rulePanel(MessageBuffer.Chat chat, int side, View inline) {
        LinearLayout panel = Ui.vertical(this);
        panel.setId(R.id.rule_panel);
        panel.setPadding(side, dp(6), side, dp(6));
        panel.setBackgroundColor(BG);
        panel.setElevation(dp(2));
        // Touches on the panel's margins must not reach the messages underneath.
        panel.setClickable(true);
        panel.setVisibility(View.GONE);
        int maxHeight = getResources().getDisplayMetrics().heightPixels / 2;
        ScrollView holder = new ScrollView(this) {
            @Override protected void onMeasure(int widthSpec, int heightSpec) {
                int size = MeasureSpec.getSize(heightSpec);
                int limit = MeasureSpec.getMode(heightSpec) == MeasureSpec.UNSPECIFIED ? maxHeight : Math.min(size, maxHeight);
                super.onMeasure(widthSpec, MeasureSpec.makeMeasureSpec(limit, MeasureSpec.AT_MOST));
            }
        };
        holder.setId(R.id.rule_card_holder);
        holder.setVerticalScrollBarEnabled(false);
        Ui.Column holderColumn = new Ui.Column(this, 760);
        holderColumn.addView(holder, Ui.fill());
        holderColumn.setVisibility(View.GONE);
        panel.addView(holderColumn, Ui.fill());

        LinearLayout summary = Ui.horizontal(this);
        summary.setId(R.id.rule_summary);
        summary.setGravity(Gravity.CENTER_VERTICAL);
        summary.setMinimumHeight(dp(48));
        summary.setPadding(dp(16), dp(6), dp(10), dp(6));
        ImageView icon = new ImageView(this);
        LinearLayout.LayoutParams iconLayout = Ui.size(this, 20, 20); iconLayout.setMarginEnd(dp(12));
        summary.addView(icon, iconLayout);
        TextView summaryText = Ui.text(this, "", Ui.Type.BODY, INK);
        summaryText.setSingleLine(true); summaryText.setEllipsize(android.text.TextUtils.TruncateAt.END);
        summary.addView(summaryText, Ui.weight(1));
        ImageView expand = new ImageView(this);
        expand.setImageResource(R.drawable.ic_expand_more);
        expand.setColorFilter(MUTED);
        summary.addView(expand, Ui.size(this, 24, 24));
        Runnable fillSummary = () -> {
            boolean enabled = AppState.enabled(this, chat.id);
            int mode = AppState.muted(this, chat.id) ? AppState.MODE_MUTE : AppState.notificationMode(this, chat.id);
            CharSequence state = !enabled ? getText(R.string.enhancement_off) : getString(R.string.rules_summary,
                getString(R.string.notification_mode), getString(mode == AppState.MODE_MUTE ? R.string.mode_mute
                    : mode == AppState.MODE_NO_POPUP ? R.string.mode_no_popup_short : R.string.mode_popup_short));
            icon.setImageResource(enabled ? ModeIcons.icon(this, mode) : R.drawable.ic_enhancement_off);
            icon.setColorFilter(enabled ? ACCENT : MUTED);
            summaryText.setText(state);
            summary.setContentDescription(state + ". " + getString(R.string.show_conversation_rules));
        };
        fillSummary.run();
        Ui.announceAs(summary, Button.class);
        Ui.surface(summary, color(R.color.surface), 24);
        Ui.Column summaryColumn = new Ui.Column(this, 760);
        summaryColumn.addView(summary, Ui.fill());
        panel.addView(summaryColumn, Ui.fill());

        ImageView handle = new ImageView(this);
        handle.setId(R.id.rule_collapse);
        handle.setImageResource(R.drawable.ic_expand_more);
        handle.setRotation(180);
        handle.setColorFilter(MUTED);
        handle.setScaleType(ImageView.ScaleType.CENTER);
        handle.setContentDescription(getString(R.string.hide_conversation_rules));
        Ui.announceAs(handle, Button.class);
        Ui.pressable(handle, 16);
        handle.setVisibility(View.GONE);
        LinearLayout.LayoutParams handleLayout = new LinearLayout.LayoutParams(dp(72), dp(32)); handleLayout.gravity = Gravity.CENTER_HORIZONTAL;
        panel.addView(handle, handleLayout);

        boolean[] open = {false};
        java.util.function.Consumer<Boolean> show = expanded -> {
            if (open[0] == expanded) return;
            if (Ui.motion() && panel.isLaidOut() && panel.getParent() instanceof ViewGroup)
                android.transition.TransitionManager.beginDelayedTransition((ViewGroup) panel.getParent(),
                    new android.transition.ChangeBounds().setDuration(180));
            open[0] = expanded;
            // The copy exists only while open, so the scrolling card's controls are not duplicated otherwise.
            holder.removeAllViews();
            if (expanded) holder.addView(ruleCard(chat), new FrameLayout.LayoutParams(-1, -2));
            holderColumn.setVisibility(expanded ? View.VISIBLE : View.GONE);
            summaryColumn.setVisibility(expanded ? View.GONE : View.VISIBLE);
            handle.setVisibility(expanded ? View.VISIBLE : View.GONE);
        };
        Runnable update = () -> {
            ScrollView scroll = chatScroll;
            if (scroll == null || !inline.isLaidOut()) return;
            // Pin once the card's bottom has scrolled up behind where the summary sits.
            View content = (View) inline.getParent();
            boolean pinned = scroll.getScrollY() > content.getTop() + inline.getBottom() - dp(60);
            if (!pinned) rulesUserExpanded = false;
            show.accept(pinned && rulesUserExpanded);
            int visibility = pinned ? View.VISIBLE : View.GONE;
            if (panel.getVisibility() != visibility) {
                panel.setVisibility(visibility);
                if (pinned && Ui.motion()) { panel.setAlpha(0f); panel.animate().alpha(1f).setDuration(120).start(); }
            }
        };
        summary.setOnClickListener(view -> { rulesUserExpanded = true; update.run(); });
        handle.setOnClickListener(view -> { rulesUserExpanded = false; update.run(); });
        rulesUpdate = update;
        rulesRefresh = () -> {
            fillRuleCard((LinearLayout) inline, chat);
            if (holder.getChildCount() > 0) fillRuleCard((LinearLayout) holder.getChildAt(0), chat);
            fillSummary.run();
            // A hint appearing or going changes the card's height, so check again whether it is pinned.
            inline.post(update);
        };
        return panel;
    }

    /** The conversation's own rules: enhancement, then its notification mode as a segmented control. */
    private View ruleCard(MessageBuffer.Chat chat) {
        LinearLayout card = Ui.group(this);
        card.setId(R.id.rule_card);
        card.setPadding(dp(18), dp(8), dp(14), dp(16));
        fillRuleCard(card, chat);
        return card;
    }

    private void fillRuleCard(LinearLayout card, MessageBuffer.Chat chat) {
        card.removeAllViews();
        boolean enabled = AppState.enabled(this, chat.id);
        LinearLayout titleRow = Ui.horizontal(this);
        titleRow.setMinimumHeight(dp(56));
        LinearLayout texts = Ui.vertical(this);
        texts.addView(Ui.text(this, getText(R.string.enhance_conversation), Ui.Type.HEADLINE, INK));
        if (!enabled) {
            TextView off = Ui.text(this, getText(R.string.enhancement_off_detail), Ui.Type.BODY_SMALL, MUTED);
            off.setPadding(0, dp(2), 0, 0);
            texts.addView(off);
        }
        titleRow.addView(texts, Ui.weight(1));
        Switch enhancement = Ui.toggle(this);
        enhancement.setId(R.id.conversation_enhancement_switch);
        enhancement.setChecked(enabled);
        enhancement.setContentDescription(getString(R.string.enhance_conversation));
        LinearLayout.LayoutParams switchLayout = new LinearLayout.LayoutParams(-2, -2); switchLayout.setMarginStart(dp(12));
        titleRow.addView(enhancement, switchLayout);
        titleRow.setOnClickListener(view -> enhancement.toggle());
        titleRow.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
        card.addView(titleRow, Ui.fill());
        enhancement.setOnCheckedChangeListener((view, on) -> {
            AppState.setEnabled(this, chat, on); apply(chat.id);
            rebuildChat();
        });
        if (enabled) {
            LinearLayout modeSection = Ui.vertical(this);
            modeSection.setId(R.id.notification_mode_section);
            TextView label = Ui.heading(this, getText(R.string.notification_mode), Ui.Type.OVERLINE, ACCENT);
            label.setPadding(dp(2), dp(4), 0, dp(10));
            modeSection.addView(label);
            int current = AppState.muted(this, chat.id) ? AppState.MODE_MUTE : AppState.notificationMode(this, chat.id);
            LinearLayout modes = Ui.segmented(this,
                new CharSequence[] {getText(R.string.mode_popup_short), getText(R.string.mode_no_popup_short), getText(R.string.mode_mute)},
                new int[] {ModeIcons.icon(this, AppState.MODE_POPUP), ModeIcons.icon(this, AppState.MODE_NO_POPUP), ModeIcons.icon(this, AppState.MODE_MUTE)},
                current, mode -> setMode(chat, mode));
            modes.setId(R.id.notification_mode_options);
            int[] full = {R.string.mode_popup, R.string.mode_no_popup, R.string.mode_mute};
            for (int i = 0; i < modes.getChildCount(); i++) modes.getChildAt(i).setContentDescription(getString(full[i]));
            modeSection.addView(modes, Ui.fill());
            if (current == AppState.MODE_NO_POPUP) {
                LinearLayout hint = Banners.suggestion(this, R.string.banner_suggested);
                hint.setId(R.id.no_popup_hint);
                Banners.text(hint, getString("samsung".equalsIgnoreCase(Build.MANUFACTURER)
                    ? R.string.no_popup_line_hint_samsung : R.string.no_popup_line_hint));
                Banners.action(hint, R.string.banner_open_settings, this::openLineNotificationSettings);
                modeSection.addView(hint, margins(Ui.fill(), 0, 12, 0, 0));
            }
            card.addView(modeSection, margins(Ui.fill(), 0, 0, 4, 0));
        }
    }

    /** Rebuilds the open conversation after its rules change, keeping the reading position. */
    private void rebuildChat() {
        MessageBuffer.Chat chat = currentChat();
        if (rulesRefresh != null && chat != null) {
            // Only the rules changed: refill the card where it is, so the page does not flash. The messages are
            // left alone, so they do not re-anchor and scroll while the card above them changes height.
            previewControls = controlsState(chat);
            rulesRefresh.run();
            refreshList();
            return;
        }
        int position = chatScroll == null ? 0 : chatScroll.getScrollY();
        if (wide) {
            replaceChatPane();
            refreshList();
        } else render();
        ScrollView current = chatScroll;
        if (current != null) current.post(() -> current.scrollTo(0, position));
    }

    /** Message order, pinning, hiding, and deleting the conversation. */
    private AlertDialog optionsSheet(MessageBuffer.Chat chat) {
        AlertDialog[] shown = new AlertDialog[1];
        LinearLayout content = StyledDialogs.content(this, R.drawable.ic_more, R.string.conversation_options, null, false, null);
        content.addView(Ui.text(this, getText(R.string.message_order), Ui.Type.OVERLINE, ACCENT), margins(Ui.fill(), 2, 4, 0, 10));
        LinearLayout order = Ui.segmented(this, new CharSequence[] {getText(R.string.sort_oldest_default), getText(R.string.sort_latest)},
            new int[] {R.drawable.ic_sort_time_down, R.drawable.ic_sort_time_up}, previewSort() == 1 ? 0 : 1, which -> {
                AppState.prefs(this).edit().putInt(MESSAGE_SORT_KEY, which == 0 ? 1 : 0).apply();
                refresh();
            });
        order.setId(R.id.message_order);
        content.addView(order, Ui.fill());
        LinearLayout pin = Ui.group(this);
        pin.setBackground(Ui.rounded(this, color(R.color.neutral_surface), 20));
        Switch pinned = Rows.toggle(pin, R.id.pin_conversation_switch, R.drawable.ic_pin, getText(R.string.pin_to_top),
            null, AppState.pinned(this, chat.id), on -> {
                AppState.setPinned(this, chat, on);
                refreshList();
            });
        Rows.help(pinned, R.id.pin_conversation_help,
            () -> StyledDialogs.info(this, R.drawable.ic_pin, R.string.pin_to_top, R.string.pin_to_top_detail));
        Switch hidden = Rows.toggle(pin, R.id.hide_conversation_switch, R.drawable.ic_hide, getText(R.string.hide_conversation),
            null, AppState.hidden(this, chat.id), on -> {
                AppState.setHidden(this, chat, on);
                refreshList();
            });
        Rows.help(hidden, R.id.hide_conversation_help,
            () -> StyledDialogs.info(this, R.drawable.ic_hide, R.string.hide_conversation, R.string.hide_conversation_detail));
        content.addView(pin, margins(Ui.fill(), 0, 18, 0, 0));
        LinearLayout danger = Ui.group(this);
        danger.setBackground(Ui.rounded(this, color(R.color.neutral_surface), 20));
        Rows.danger(danger, R.id.delete_conversation_row, R.drawable.ic_delete, getText(R.string.delete_conversation),
            getText(R.string.delete_conversation_clears), () -> { shown[0].dismiss(); confirmDeleteConversation(chat, null); });
        content.addView(danger, margins(Ui.fill(), 0, 18, 0, 0));
        LinearLayout actions = StyledDialogs.actions(this);
        StyledDialogs.primary(this, actions, R.string.done, false, () -> shown[0].dismiss()).setId(android.R.id.button1);
        content.addView(actions, Ui.fill());
        shown[0] = StyledDialogs.presentMenu(this, content);
        return shown[0];
    }

    private String controlsState(MessageBuffer.Chat chat) {
        return chat.id + ":" + chat.title + ":" + AppState.enabled(this, chat.id) + ":"
            + AppState.notificationMode(this, chat.id) + ":" + AppState.muted(this, chat.id);
    }
    private int previewSort() {
        return AppState.prefs(this).getInt(MESSAGE_SORT_KEY, 1) == 0 ? 0 : 1;
    }

    // ---------------------------------------------------------------- refresh

    private void refresh() {
        List<MessageBuffer.Chat> chats = AppState.conversations(this, ScreenshotDemo.now());
        scheduleExpiry(chats);
        if (conversationList != null) updateConversationList(chats);
        if (selected != null && chatPane != null) {
            MessageBuffer.Chat found = null;
            for (MessageBuffer.Chat chat : chats) if (selected.equals(chat.id)) found = chat;
            boolean showing = messageList != null;
            if (found != null && showing && controlsState(found).equals(previewControls)) updateMessages(found);
            else if (found != null || showing) {
                // The rules or name changed elsewhere, or the conversation was cleared: rebuild its side.
                if (wide) replaceChatPaneKeepingScroll(); else renderKeepingChatScroll();
            }
        }
    }

    private void replaceChatPaneKeepingScroll() {
        int position = chatScroll == null ? 0 : chatScroll.getScrollY();
        int index = panes.indexOfChild(chatPane);
        panes.removeView(chatPane);
        clearChat();
        panes.addView(buildChatPane(), index, new LinearLayout.LayoutParams(0, -1, 1));
        applyInsets();
        MessageBuffer.Chat chat = currentChat();
        if (chat != null && messageList != null) updateMessages(chat);
        ScrollView current = chatScroll;
        if (current != null) current.post(() -> current.scrollTo(0, position));
    }

    private void renderKeepingChatScroll() {
        int position = chatScroll == null ? 0 : chatScroll.getScrollY();
        render();
        ScrollView current = chatScroll;
        if (current != null) current.post(() -> current.scrollTo(0, position));
    }

    private void scheduleExpiry(List<MessageBuffer.Chat> chats) {
        handler.removeCallbacks(expiryRefresh);
        if (!resumed) return;
        long nextExpiry = Long.MAX_VALUE;
        long now = ScreenshotDemo.now();
        long retention = RetentionSettings.previewValue(this);
        for (MessageBuffer.Chat chat : chats) {
            long muteUntil = AppState.prefs(this).getLong("mute:" + chat.id, 0);
            if (muteUntil > now) nextExpiry = Math.min(nextExpiry, muteUntil);
            if (retention != AutoClear.NEVER) for (MessageBuffer.Message message : chat.messages)
                nextExpiry = Math.min(nextExpiry, AutoClear.expiry(message.time, retention));
        }
        if (nextExpiry != Long.MAX_VALUE) handler.postDelayed(expiryRefresh, Math.max(1, nextExpiry - ScreenshotDemo.now()));
    }

    /**
     * Brings the message list up to date while keeping the window, controls, unchanged messages, and the
     * reading position in place, including when older messages expire above the visible area.
     */
    private void updateMessages(MessageBuffer.Chat chat) {
        int position = chatScroll.getScrollY();
        View anchor = null;
        for (int i = 0; i < messageList.getChildCount(); i++) {
            View row = messageList.getChildAt(i);
            if (messageList.getTop() + row.getBottom() > position) { anchor = row; break; }
        }
        final View retainedAnchor = anchor;
        final int anchorOffset = anchor == null ? 0 : messageList.getTop() + anchor.getTop() - position;
        List<MessageBuffer.Message> messages = new ArrayList<>(chat.messages);
        messages.removeIf(message -> !matches(message.text, messageQuery) && !matches(message.sender, messageQuery));
        Comparator<MessageBuffer.Message> byTime = Comparator.comparingLong(message -> message.time);
        messages.sort(previewSort() == 0 ? byTime.reversed() : byTime);

        // The views the list should hold, in order: day labels and message bubbles.
        List<View> wanted = new ArrayList<>();
        IdentityHashMap<MessageBuffer.Message, View> keptMessages = new IdentityHashMap<>();
        Map<Long, View> keptDays = new HashMap<>();
        long previousDay = Long.MIN_VALUE;
        int count = messages.size();
        for (int i = 0; i < count; i++) {
            MessageBuffer.Message message = messages.get(i);
            long day = dayStart(message.time);
            if (day != previousDay) {
                View label = dayViews.get(day);
                if (label == null) label = dayLabel(day);
                keptDays.put(day, label); wanted.add(label);
                previousDay = day;
            }
            // Runs: consecutive messages from one sender on one day, no more than GROUP_GAP apart.
            boolean first = i == 0 || !sameRun(messages.get(i - 1), message);
            boolean last = i == count - 1 || !sameRun(message, messages.get(i + 1));
            String variant = first + "|" + last + "|" + messageQuery + "|" + chat.group
                + "|" + (message.sticker != null && StickerImages.shown(this, message) != null);
            View bubble = messageViews.get(message);
            if (bubble == null || !variant.equals(bubble.getTag(R.id.message_variant))) {
                bubble = bubble(chat, message, first, last);
                bubble.setTag(R.id.message_variant, variant);
            }
            bubble.setTag(R.id.message_day, day);
            keptMessages.put(message, bubble); wanted.add(bubble);
        }
        Set<View> wantedSet = Collections.newSetFromMap(new IdentityHashMap<>());
        wantedSet.addAll(wanted);
        boolean changed = false;
        if (emptyMessages != null && !messages.isEmpty()) { messageList.removeView(emptyMessages); emptyMessages = null; changed = true; }
        for (int i = messageList.getChildCount() - 1; i >= 0; i--) {
            View child = messageList.getChildAt(i);
            if (child != emptyMessages && !wantedSet.contains(child)) { messageList.removeViewAt(i); changed = true; }
        }
        messageViews.clear(); messageViews.putAll(keptMessages);
        dayViews.clear(); dayViews.putAll(keptDays);
        if (messages.isEmpty() && emptyMessages == null) {
            TextView empty = Ui.text(this, getText(messageQuery.isEmpty() ? R.string.no_conversation_history : R.string.no_search_results),
                Ui.Type.BODY, MUTED);
            empty.setGravity(Gravity.CENTER);
            empty.setPadding(dp(24), dp(32), dp(24), dp(32));
            messageList.addView(empty, Ui.fill());
            emptyMessages = empty; changed = true;
        }
        for (int i = 0; i < wanted.size(); i++) {
            View view = wanted.get(i);
            if (messageList.indexOfChild(view) != i) {
                if (view.getParent() != null) messageList.removeView(view);
                messageList.addView(view, i, Ui.fill()); changed = true;
            }
        }
        if (changed) {
            ScrollView currentScroll = chatScroll;
            LinearLayout currentList = messageList;
            currentScroll.getViewTreeObserver().addOnPreDrawListener(new ViewTreeObserver.OnPreDrawListener() {
                @Override public boolean onPreDraw() {
                    currentScroll.getViewTreeObserver().removeOnPreDrawListener(this);
                    if (chatScroll == currentScroll && messageList == currentList) {
                        int target = retainedAnchor != null && retainedAnchor.getParent() == currentList
                            ? currentList.getTop() + retainedAnchor.getTop() - anchorOffset : position;
                        currentScroll.scrollTo(0, target);
                    }
                    return true;
                }
            });
        }
    }

    private static boolean sameRun(MessageBuffer.Message a, MessageBuffer.Message b) {
        return a.sender.equals(b.sender) && Math.abs(a.time - b.time) <= GROUP_GAP && dayStart(a.time) == dayStart(b.time);
    }

    private static long dayStart(long time) {
        Calendar day = Calendar.getInstance(); day.setTimeInMillis(time);
        day.set(Calendar.HOUR_OF_DAY, 0); day.set(Calendar.MINUTE, 0); day.set(Calendar.SECOND, 0); day.set(Calendar.MILLISECOND, 0);
        return day.getTimeInMillis();
    }

    private View dayLabel(long day) {
        String text = dayText(day);
        FrameLayout frame = new FrameLayout(this);
        TextView label = Ui.text(this, text, Ui.Type.CAPTION, ChatBubbles.pillText(this));
        label.setTypeface(Ui.MEDIUM);
        label.setPadding(dp(10), dp(3), dp(10), dp(4));
        label.setBackground(Ui.rounded(this, ChatBubbles.pillColor(this), 12));
        if (Build.VERSION.SDK_INT >= 28) label.setAccessibilityHeading(true);
        frame.addView(label, new FrameLayout.LayoutParams(-2, -2, Gravity.CENTER));
        frame.setPadding(0, dp(14), 0, dp(6));
        frame.setTag(R.id.message_day, day);
        frame.setTag(R.id.day_label, label);
        return frame;
    }

    /** Today, Yesterday, or the date, with the year only when it is not this year. */
    private String dayText(long day) {
        long today = dayStart(ScreenshotDemo.now());
        if (day == today) return getString(R.string.today);
        if (day == dayStart(today - 12 * 3_600_000L)) return getString(R.string.yesterday);
        Locale locale = getResources().getConfiguration().getLocales().get(0);
        Calendar then = Calendar.getInstance(); then.setTimeInMillis(day);
        Calendar now = Calendar.getInstance(); now.setTimeInMillis(today);
        String skeleton = then.get(Calendar.YEAR) == now.get(Calendar.YEAR) ? "MMMMdEEEE" : "yMMMMd";
        return new java.text.SimpleDateFormat(android.text.format.DateFormat.getBestDateTimePattern(locale, skeleton), locale).format(new Date(day));
    }

    /**
     * A date pill that floats at the top of the messages while they scroll, naming the day of the topmost
     * message once that day's own label has scrolled away, and fading out shortly after scrolling stops.
     * Returns the updater for the scroll listener. While {@code cover} (the pinned rule summary) shows, the pill
     * sits below it.
     */
    private Runnable floatingDate(FrameLayout body, View cover) {
        TextView pill = Ui.text(this, "", Ui.Type.CAPTION, ChatBubbles.pillText(this));
        pill.setId(R.id.floating_date);
        pill.setTypeface(Ui.MEDIUM);
        pill.setPadding(dp(10), dp(3), dp(10), dp(4));
        pill.setBackground(Ui.rounded(this, ChatBubbles.pillColor(this), 12));
        pill.setElevation(dp(1));
        // The day labels in the list already speak each date; this copy is only visual.
        pill.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
        pill.setVisibility(View.INVISIBLE);
        FrameLayout.LayoutParams layout = new FrameLayout.LayoutParams(-2, -2, Gravity.TOP | Gravity.CENTER_HORIZONTAL);
        layout.topMargin = dp(8);
        body.addView(pill, layout);
        Runnable hide = () -> {
            if (Ui.motion()) pill.animate().alpha(0f).setDuration(220).withEndAction(() -> pill.setVisibility(View.INVISIBLE)).start();
            else pill.setVisibility(View.INVISIBLE);
        };
        return () -> {
            ScrollView scroll = chatScroll; LinearLayout list = messageList;
            if (scroll == null || list == null) return;
            int offset = cover == null || cover.getVisibility() != View.VISIBLE ? 0 : Math.max(cover.getHeight(), dp(60));
            pill.setTranslationY(offset);
            // The line just below the pill, in the scrolled content's coordinates.
            int line = scroll.getScrollY() + offset + dp(8) + Math.max(pill.getHeight(), dp(24));
            Long day = null; View label = null;
            for (int i = 0; i < list.getChildCount(); i++) {
                View child = list.getChildAt(i);
                Object tag = child.getTag(R.id.message_day);
                if (!(tag instanceof Long)) continue;
                if (child.getTag(R.id.day_label) != null) label = child;
                if (list.getTop() + child.getBottom() > line) { day = (Long) tag; break; }
            }
            boolean labelGone = label != null && day != null && day.equals(label.getTag(R.id.message_day))
                && list.getTop() + label.getBottom() <= line;
            pill.removeCallbacks(hide);
            if (day == null || !labelGone) {
                pill.animate().cancel(); pill.setVisibility(View.INVISIBLE);
                return;
            }
            pill.setText(dayText(day));
            pill.animate().cancel();
            pill.setAlpha(1f); pill.setVisibility(View.VISIBLE);
            pill.postDelayed(hide, 1200);
        };
    }

    /**
     * One message as a chat bubble. In a run from one sender, the first bubble shows the sender's name in a
     * group, the last has the tail and, in a group, the sender's avatar beside it.
     */
    private View bubble(MessageBuffer.Chat chat, MessageBuffer.Message message, boolean first, boolean last) {
        LinearLayout row = Ui.horizontal(this);
        row.setGravity(Gravity.BOTTOM);
        row.setPadding(0, dp(first ? 6 : 2), dp(44), 0);
        boolean group = chat.group;
        boolean named = group && first && !message.sender.isEmpty();
        if (group) {
            if (last) {
                ImageView avatar = Ui.memberAvatar(this, chat.id, message.sender.isEmpty() ? chat.title : message.sender, 34);
                LinearLayout.LayoutParams layout = Ui.size(this, 34, 34); layout.setMarginEnd(dp(2));
                row.addView(avatar, layout);
            } else row.addView(new View(this), new LinearLayout.LayoutParams(dp(36), 1));
        }
        TextView sender = null;
        if (named) {
            sender = Ui.text(this, message.sender, Ui.Type.LABEL, Ui.nameColor(this, message.sender));
            sender.setTextSize(14);
            sender.setSingleLine(true);
            sender.setEllipsize(android.text.TextUtils.TruncateAt.END);
            sender.setPadding(0, 0, 0, dp(1));
        }
        View sticker = sticker(message, sender);
        if (sticker != null) { row.addView(sticker, new LinearLayout.LayoutParams(-2, -2)); return row; }
        boolean cut = TruncatedMessages.truncated(message.text);
        CharSequence shown = highlight(message.text);
        if (cut) shown = new android.text.SpannableStringBuilder(shown).append(TruncatedMessages.ELLIPSIS);
        TextView body = Ui.text(this, shown, Ui.Type.BODY, INK);
        body.setTextSize(16);
        body.setTextIsSelectable(true);
        // Bubbles show only the time; the date is on the day label above and on the floating date.
        TextView stamp = Ui.text(this, TimestampFormatter.format(this, TimestampStyles.TIME, message.time, ScreenshotDemo.now()),
            Ui.Type.CAPTION, MUTED);
        stamp.setTextSize(12);
        int tail = Math.round(ChatBubbles.Shape.TAIL_DP * getResources().getDisplayMetrics().density);
        ChatBubbles.Content bubble = new ChatBubbles.Content(this, sender, body, stamp, dp(560));
        if (cut) bubble.setFooter(truncatedLink(chat));
        bubble.setPadding(tail + dp(11), dp(6), dp(10), dp(6));
        bubble.setBackground(new ChatBubbles.Shape(this, color(R.color.surface), first, last));
        row.addView(bubble, new LinearLayout.LayoutParams(-2, -2));
        bubble.setContentDescription((message.sender.isEmpty() ? "" : message.sender + ", ") + message.text
            + (cut ? TruncatedMessages.ELLIPSIS : "") + ", " + stamp.getText());
        return row;
    }

    /**
     * A sticker message as its image, without a bubble, with the time beside it, once Sticker images has
     * cached it. Otherwise null, so LINE's text shows instead; a missing image is downloaded and then shown.
     */
    private View sticker(MessageBuffer.Message message, TextView sender) {
        if (message.sticker == null) return null;
        android.graphics.Bitmap image = StickerImages.bitmap(StickerImages.shown(this, message), dp(132));
        if (image == null) {
            StickerImages.fetch(this, message.sticker, this, () -> handler.post(() -> { if (!isDestroyed()) refresh(); }));
            return null;
        }
        LinearLayout column = Ui.vertical(this);
        int start = Math.round(ChatBubbles.Shape.TAIL_DP * getResources().getDisplayMetrics().density);
        column.setPadding(start, 0, 0, 0);
        if (sender != null) column.addView(sender);
        LinearLayout line = Ui.horizontal(this);
        line.setGravity(Gravity.BOTTOM);
        ImageView view = new ImageView(this);
        view.setImageBitmap(image);
        view.setAdjustViewBounds(true);
        line.addView(view, new LinearLayout.LayoutParams(-2, -2));
        TextView stamp = Ui.text(this, TimestampFormatter.format(this, TimestampStyles.TIME, message.time, ScreenshotDemo.now()),
            Ui.Type.CAPTION, MUTED);
        stamp.setTextSize(12);
        LinearLayout.LayoutParams stampLayout = new LinearLayout.LayoutParams(-2, -2);
        stampLayout.setMarginStart(dp(6));
        line.addView(stamp, stampLayout);
        column.addView(line);
        column.setContentDescription((message.sender.isEmpty() ? "" : message.sender + ", ") + message.text + ", " + stamp.getText());
        return column;
    }

    /** A link under a message that LINE cut short: only LINE has the rest, so it opens the chat there. */
    private TextView truncatedLink(MessageBuffer.Chat chat) {
        TextView link = Ui.text(this, getText(R.string.message_truncated_hint), Ui.Type.LABEL, ACCENT);
        android.graphics.drawable.Drawable icon = getDrawable(R.drawable.ic_open_external).mutate();
        icon.setTint(ACCENT);
        icon.setBounds(0, 0, dp(16), dp(16));
        link.setCompoundDrawablesRelative(icon, null, null, null);
        link.setCompoundDrawablePadding(dp(6));
        link.setGravity(Gravity.CENTER_VERTICAL);
        link.setMinHeight(dp(40));
        link.setPadding(dp(4), dp(4), dp(8), dp(4));
        link.setBackground(Ui.ripple(this, null, 8));
        link.setOnClickListener(v -> StyledDialogs.confirm(this, R.drawable.ic_open_external, R.string.open_line_title,
            R.string.open_line_message, R.string.stay_here, R.string.open_line, false, () -> openLine(chat.id)));
        return link;
    }

    private CharSequence highlight(String text) {
        if (messageQuery.isEmpty()) return text;
        SpannableString styled = new SpannableString(text);
        String lower = text.toLowerCase(Locale.ROOT), query = messageQuery.toLowerCase(Locale.ROOT);
        for (int at = lower.indexOf(query); at >= 0 && !query.isEmpty(); at = lower.indexOf(query, at + query.length()))
            styled.setSpan(new BackgroundColorSpan(color(R.color.selected_surface)), at, at + query.length(), Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
        return styled;
    }

    // ---------------------------------------------------------------- floating scroll buttons

    /**
     * Adds Go to top and Go to bottom to {@code frame} for {@code scroll}. Only the buttons that lead
     * somewhere show, and they hide while the list moves so they never cover what is being read.
     * Returns the updater, or null when the buttons are turned off.
     */
    private Runnable scrollButtons(FrameLayout frame, ScrollView scroll, int topId, int bottomId, int extraBottom) {
        if (!scrollButtonsEnabled) return null;
        LinearLayout jumps = Ui.vertical(this);
        jumps.setPadding(dp(16), dp(16), dp(16), dp(16) + extraBottom);
        jumps.setClipChildren(false); jumps.setClipToPadding(false);
        ImageButton goTop = floating(jumps, topId, R.drawable.ic_arrow_up, R.string.scroll_to_top, () -> scroll.smoothScrollTo(0, 0));
        View space = Ui.space(this, 10); jumps.addView(space);
        ImageButton goBottom = floating(jumps, bottomId, R.drawable.ic_arrow_down, R.string.scroll_to_bottom,
            () -> scroll.smoothScrollTo(0, scroll.getChildAt(0).getHeight()));
        frame.addView(jumps, new FrameLayout.LayoutParams(-2, -2, Gravity.END | Gravity.BOTTOM));
        boolean[] scrolling = {false};
        int[] lastY = {scroll.getScrollY()};
        Runnable[] settledHolder = new Runnable[1];
        Runnable update = () -> {
            boolean up = scroll.canScrollVertically(-1), down = scroll.canScrollVertically(1);
            goTop.setVisibility(up ? View.VISIBLE : View.GONE);
            goBottom.setVisibility(down ? View.VISIBLE : View.GONE);
            space.setVisibility(up && down ? View.VISIBLE : View.GONE);
            int visibility = !scrolling[0] && (up || down) ? View.VISIBLE : View.GONE;
            if (jumps.getVisibility() != visibility) {
                jumps.setVisibility(visibility);
                if (visibility == View.VISIBLE && Ui.motion()) {
                    jumps.setAlpha(0f); jumps.setScaleX(.9f); jumps.setScaleY(.9f);
                    jumps.animate().alpha(1f).scaleX(1f).scaleY(1f).setDuration(160).start();
                }
            }
        };
        settledHolder[0] = () -> { scrolling[0] = false; update.run(); };
        Runnable onScroll = () -> {
            if (scroll.getScrollY() != lastY[0]) {
                lastY[0] = scroll.getScrollY();
                scrolling[0] = true;
                handler.removeCallbacks(settledHolder[0]);
                handler.postDelayed(settledHolder[0], 700);
            }
            update.run();
        };
        // Recheck after layout too: incoming messages and resizing can change the edges.
        scroll.getViewTreeObserver().addOnPreDrawListener(() -> { update.run(); return true; });
        update.run();
        return onScroll;
    }

    private ImageButton floating(LinearLayout parent, int id, int icon, int description, Runnable action) {
        ImageButton button = Ui.iconButton(this, icon, getString(description), ColorSettings.dark(this) ? ACCENT : INK, action);
        button.setId(id);
        button.setBackground(new android.graphics.drawable.RippleDrawable(
            android.content.res.ColorStateList.valueOf(Ui.alpha(INK, .14f)), Ui.rounded(this, color(R.color.accent_surface), 18), null));
        button.setPadding(dp(14), dp(14), dp(14), dp(14));
        button.setElevation(dp(4));
        button.setOutlineProvider(ViewOutlineProvider.BACKGROUND);
        parent.addView(button, Ui.size(this, 52, 52));
        return button;
    }

    // ---------------------------------------------------------------- quick mode menu

    /**
     * Quick mode switch from the conversation list: the row lifts above a dimmed page and the menu opens
     * from the bottom. Conversation list settings choose what happens when the menu would cover the row.
     */
    private void showModeMenu(View anchor, MessageBuffer.Chat chat) {
        if (modeMenu != null) return;
        View found = anchor;
        while (found.getParent() instanceof View && found.getParent() != conversationList) found = (View) found.getParent();
        if (found.getParent() != conversationList || listScroll == null) return;
        int current = AppState.muted(this, chat.id) ? AppState.MODE_MUTE : AppState.notificationMode(this, chat.id);
        ModeMenu[] opened = new ModeMenu[1];
        opened[0] = ModeMenu.show(this, root, listScroll, found, chat.title, current, ModeIcons.menuMotion(this), choice -> {
            AppState.rememberConversation(this, chat);
            AppState.setNotificationMode(this, chat.id, choice); apply(chat.id);
            refresh();
        }, () -> { if (modeMenu == opened[0]) modeMenu = null; });
        modeMenu = opened[0];
    }

    // ---------------------------------------------------------------- actions

    /** {@code cancelled} runs when the sheet closes without deleting, such as to slide back a swiped row. */
    private AlertDialog confirmDeleteConversation(MessageBuffer.Chat chat, Runnable cancelled) {
        // The conversation's name and what deleting it changes sit between the title and the actions.
        LinearLayout details = Ui.vertical(this);
        details.addView(nameCard(chat), Ui.fill());
        details.addView(Ui.text(this, getText(R.string.delete_conversation_clears), Ui.Type.BODY, MUTED), margins(Ui.fill(), 0, 16, 0, 0));
        TextView safe = Ui.text(this, getText(R.string.delete_conversation_unaffected), Ui.Type.BODY, ACCENT);
        safe.setTypeface(Ui.MEDIUM);
        details.addView(safe, margins(Ui.fill(), 0, 12, 0, 0));
        details.addView(Ui.text(this, getText(R.string.delete_conversation_future), Ui.Type.BODY_SMALL, MUTED), margins(Ui.fill(), 0, 10, 0, 8));
        return StyledDialogs.confirm(this, R.drawable.ic_delete, R.string.delete_conversation_question, null, details,
            R.string.cancel, R.string.delete, true, () -> {
                AppState.deleteConversation(this, chat.id);
                // From the list, another conversation may be open beside it on wide screens; keep that one.
                if (selected == null || chat.id.equals(selected)) closeConversation(); else refreshList();
            }, cancelled);
    }

    /** The conversation's picture and name in a rounded box, as sheets about one conversation show it. */
    private LinearLayout nameCard(MessageBuffer.Chat chat) {
        LinearLayout name = Ui.horizontal(this);
        name.setPadding(dp(12), dp(10), dp(16), dp(10));
        name.setBackground(Ui.rounded(this, color(R.color.neutral_surface), 16));
        name.addView(Ui.avatar(this, chat.id, chat.title, 36));
        TextView title = Ui.text(this, chat.title, Ui.Type.HEADLINE, INK);
        title.setPadding(dp(12), 0, 0, 0);
        name.addView(title, Ui.weight(1));
        return name;
    }

    private void apply(String id) { if (LineNotificationService.instance != null) LineNotificationService.instance.applyChatSettings(id); }

    private void openLineNotificationSettings() {
        startActivity(new Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS)
            .putExtra(Settings.EXTRA_APP_PACKAGE, LineNotificationService.LINE_PACKAGE));
    }

    /** Asks before leaving for the conversation in LINE, from its Open in LINE button or a swipe. */
    private AlertDialog confirmOpenLine(String id) {
        return StyledDialogs.confirm(this, R.drawable.ic_open_external, R.string.open_line_title, R.string.open_line_message,
            R.string.stay_here, R.string.open_line, false, () -> openLine(id));
    }

    private void openLine(String id) {
        PendingIntent link = AppState.LINKS.get(id);
        if (link != null) try { link.send(); return; } catch (PendingIntent.CanceledException ignored) { }
        StyledDialogs.info(this, R.drawable.ic_warning, R.string.chat_link_expired, R.string.chat_link_expired_message);
    }

    private void hideKeyboard(View view) {
        getSystemService(android.view.inputmethod.InputMethodManager.class).hideSoftInputFromWindow(view.getWindowToken(), 0);
    }

    private static boolean matches(String text, String query) {
        return text.toLowerCase(Locale.ROOT).contains(query.toLowerCase(Locale.ROOT));
    }
    private String time(long stamp) { return TimestampFormatter.format(this, stamp); }

    /** Removes the app's notifications and conversation shortcuts, keeping every preview. */
    static void withdrawNotifications(Context context) {
        context.getSystemService(NotificationManager.class).cancelAll();
        ConversationShortcuts.clear(context);
    }

    static void clearPreviews(Context context) {
        if (LineNotificationService.instance != null) LineNotificationService.instance.clearSession();
        else {
            AppState.clearPreviews(context); AppState.LINKS.clear(); AvatarStore.clear(context);
            context.getSystemService(NotificationManager.class).cancelAll(); ConversationShortcuts.clear(context);
        }
    }
    static void resetChatControls(Context context, LineNotificationService service) {
        android.content.SharedPreferences preferences = AppState.prefs(context);
        resetChatControls(context, service, preferences.getAll().keySet());
    }
    static void resetChatControls(Context context, LineNotificationService service, Collection<String> keys) {
        android.content.SharedPreferences preferences = AppState.prefs(context);
        android.content.SharedPreferences.Editor edit = preferences.edit();
        LinkedHashSet<String> affected = new LinkedHashSet<>();
        for (String key : keys) {
            if (key.startsWith("enabled:") || key.startsWith("mute:") || key.startsWith("mode:"))
                affected.add(key.substring(key.indexOf(':') + 1));
            if (key.startsWith("enabled:") || key.startsWith("mute:") || key.startsWith("mode:") || key.startsWith("pinned:")
                    || key.startsWith("hidden:") || key.startsWith("premute:") || key.startsWith("title:") || key.startsWith("group:")) edit.remove(key);
        }
        edit.apply();
        if (service != null) for (String id : affected) service.applyChatSettings(id);
    }
    @Override public void onRequestPermissionsResult(int request, String[] permissions, int[] results) {
        super.onRequestPermissionsResult(request, permissions, results); render();
    }
}

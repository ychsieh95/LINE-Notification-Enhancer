package cc.holey.linenotificationenhancer;

import java.util.ArrayList;
import java.util.List;

/** Deterministic, fictional records shared by debug screenshot mode and unit tests. */
final class DemoFixtures {
    static final long REFERENCE_TIME = 1_781_487_660_000L; // 2026-06-15 09:41:00 Asia/Taipei
    static final String DETAIL_ID = "demo-weekend";

    enum NotificationState { POPUP, NO_POPUP, MUTED, OFF }

    static NotificationState notificationState(String id) {
        if ("demo-baking".equals(id)) return NotificationState.NO_POPUP;
        if ("demo-library".equals(id)) return NotificationState.MUTED;
        if ("demo-hiking".equals(id)) return NotificationState.OFF;
        if ("demo-books".equals(id) || "demo-studio".equals(id)) return NotificationState.NO_POPUP;
        if ("demo-garden".equals(id)) return NotificationState.MUTED;
        return NotificationState.POPUP;
    }

    private DemoFixtures() {}

    static List<MessageBuffer.Chat> conversations() { return conversations("zh-TW"); }

    static List<MessageBuffer.Chat> conversations(String locale) {
        boolean english = "en-US".equals(locale);
        List<MessageBuffer.Chat> chats = new ArrayList<>();
        chats.add(chat(DETAIL_ID, english ? "Weekend Walk" : "週末散步團", true,
            message(english ? "Mia" : "子晴", english ? "Let’s go for a walk on Saturday!" : "週六一起去走走吧！", -51),
            message(english ? "Noah" : "柏宇", english ? "Meet at the station at nine." : "早上九點在車站見。", -34),
            message(english ? "Avery" : "若安", english ? "Great, I’ll bring my camera." : "好，我會帶相機。", -8)));
        chats.add(chat("demo-baking", english ? "Baking Club" : "烘焙研究室", true, earlier(english, 10, -80,
                new String[] {"Ivy", "Emma", "Ruby"}, new String[] {"小禾", "品妍", "語彤"}),
            message(english ? "Ivy" : "小禾", english ? "The lemon tart is ready 🍋" : "檸檬塔已經出爐囉 🍋", -76),
            message(english ? "Emma" : "品妍", english ? "It looks delicious! Let’s bake together next time." : "看起來好香！下次一起做。", -23)));
        chats.add(chat("demo-library", english ? "Leo Lin" : "林書宇", false,
            message("", english ? "I finished your novel. I’ll bring it tomorrow." : "借你的小說我看完了，明天帶給你。", -47)));
        chats.add(chat("demo-hiking", english ? "City Hiking Club" : "城市健行社", true, earlier(english, 6, -100,
                new String[] {"Claire", "Ethan"}, new String[] {"可晴", "承恩"}),
            message(english ? "Claire" : "可晴", english ? "The route map is updated. Remember to bring water." : "路線圖已更新，記得帶水。", -95)));
        chats.add(chat("demo-music", english ? "Alex Chen" : "陳樂安", false, earlier(english, 99, -136,
                new String[] {""}, new String[] {""}),
            message("", english ? "The new playlist is ready. I’ll share it later." : "新歌單整理好了，晚點分享給你。", -132)));
        // A long name shows how the Compact view and the icon previews shorten names.
        chats.add(longNameConversation(english));
        // Older conversations cover the Smart date format: earlier today, yesterday, this week, and older dates.
        chats.add(chat("demo-coffee", english ? "Morning Coffee" : "晨間咖啡", true,
            message(english ? "Olivia" : "語晴", english ? "Anyone want a latte? I’m ordering now." : "有人要拿鐵嗎？我現在點。", -160),
            message(english ? "Lucas" : "冠廷", english ? "Me, please. Thank you!" : "我要一杯，謝謝！", -156)));
        chats.add(chat("demo-books", english ? "Book Club" : "讀書會", true, earlier(english, 4, -770,
                new String[] {"Hannah", "Owen"}, new String[] {"欣妤", "宥廷"}),
            message(english ? "Hannah" : "欣妤", english ? "Next month we’ll read a mystery novel." : "下個月我們來讀推理小說。", -746)));
        chats.add(chat("demo-family", english ? "Family" : "家人", true,
            message(english ? "Mom" : "媽媽", english ? "Dinner at grandma’s on Sunday." : "週日去阿嬤家吃晚餐。", -3815),
            message(english ? "Dad" : "爸爸", english ? "I’ll pick everyone up at five." : "我五點去接大家。", -3801)));
        chats.add(chat("demo-studio", english ? "Studio Team" : "工作室夥伴", true, earlier(english, 15, -19920,
                new String[] {"Zoe", "Ryan", "Chloe"}, new String[] {"芷若", "睿恩", "心妍"}),
            message(english ? "Zoe" : "芷若", english ? "The poster draft is in the shared folder." : "海報草稿放在共用資料夾了。", -19896)));
        chats.add(chat("demo-garden", english ? "Grace Wu" : "吳若晴", false,
            message("", english ? "The basil seedlings finally sprouted!" : "九層塔終於發芽了！", -36851)));
        return chats;
    }

    static final String LONG_NAME_ID = "demo-long-name";

    /** A fictional conversation with a long name, so demo lists and previews show how names are shortened. */
    private static MessageBuffer.Chat longNameConversation(boolean english) {
        return chat(LONG_NAME_ID, english ? "Riverside Picnic Planning Committee and Friends" : "河濱野餐活動規劃委員會與好朋友們的週末聚會", true,
            earlier(english, 5, -320, new String[] {"Lily", "Jack"}, new String[] {"若綺", "家豪"}),
            message(english ? "Lily" : "若綺", english ? "I booked the spot under the big tree." : "大樹下的位置我訂好了。", -305));
    }

    private static final String[] CHATTER_EN = {"Sounds good!", "See you then.", "Thanks for sharing.", "Haha, nice one.",
        "I’ll check and reply later.", "Count me in.", "Good morning!", "Did everyone see the photos?"};
    private static final String[] CHATTER_ZH = {"聽起來不錯！", "到時見。", "謝謝分享。", "哈哈，好有趣。",
        "我晚點確認再回覆。", "算我一份。", "早安！", "大家看到照片了嗎？"};

    /** Fictional earlier messages that give demo conversations varied message counts. */
    private static MessageBuffer.Message[] earlier(boolean english, int count, int newestMinutesBefore,
            String[] englishSenders, String[] chineseSenders) {
        String[] senders = english ? englishSenders : chineseSenders;
        String[] texts = english ? CHATTER_EN : CHATTER_ZH;
        MessageBuffer.Message[] messages = new MessageBuffer.Message[count];
        for (int i = 0; i < count; i++) {
            messages[i] = message(senders[i % senders.length], texts[i % texts.length], newestMinutesBefore - (count - 1 - i) * 7);
        }
        return messages;
    }

    private static MessageBuffer.Chat chat(String id, String title, boolean group, MessageBuffer.Message[] history,
            MessageBuffer.Message... messages) {
        MessageBuffer.Chat chat = chat(id, title, group, history);
        for (MessageBuffer.Message message : messages) chat.messages.add(message);
        return chat;
    }

    private static MessageBuffer.Chat chat(String id, String title, boolean group, MessageBuffer.Message... messages) {
        MessageBuffer.Chat chat = new MessageBuffer.Chat(id, title, group);
        for (MessageBuffer.Message message : messages) chat.messages.add(message);
        return chat;
    }

    private static MessageBuffer.Message message(String sender, String text, int minutesBefore) {
        return new MessageBuffer.Message(sender, text, REFERENCE_TIME + minutesBefore * 60_000L);
    }
}

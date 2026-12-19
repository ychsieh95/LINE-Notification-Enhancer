package cc.holey.linenotificationenhancer;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

public final class DemoFixturesTest {
    public static void main(String[] args) {
        List<MessageBuffer.Chat> first = DemoFixtures.conversations();
        List<MessageBuffer.Chat> second = DemoFixtures.conversations();
        assert first.size() >= 4 && first.size() <= 11;
        assert first != second;
        Set<String> ids = new HashSet<>();
        Set<DemoFixtures.NotificationState> notificationStates = new HashSet<>();
        MessageBuffer.Chat detail = null;
        for (MessageBuffer.Chat chat : first) {
            notificationStates.add(DemoFixtures.notificationState(chat.id));
            assert ids.add(chat.id) : "Fixture IDs must be unique";
            assert !chat.title.isBlank() && !chat.messages.isEmpty();
            assert chat.latest() <= DemoFixtures.REFERENCE_TIME;
            if (DemoFixtures.DETAIL_ID.equals(chat.id)) detail = chat;
        }
        assert notificationStates.equals(Set.of(DemoFixtures.NotificationState.values()))
            : "Preview conversations must cover all notification states";
        assert DemoFixtures.notificationState(DemoFixtures.DETAIL_ID) == DemoFixtures.NotificationState.POPUP;
        assert detail != null : "Detail scenario must resolve to a list item";
        assert detail.messages.get(detail.messages.size() - 1).text.equals("好，我會帶相機。");
        List<MessageBuffer.Chat> english = DemoFixtures.conversations("en-US");
        assert english.size() == first.size();
        for (int i = 0; i < english.size(); i++) {
            assert english.get(i).id.equals(first.get(i).id);
            assert DemoFixtures.notificationState(english.get(i).id) == DemoFixtures.notificationState(first.get(i).id);
        }
        assert english.get(0).id.equals(first.get(0).id) : "Locale variants must keep coherent IDs";
        assert english.get(0).title.equals("Weekend Walk");
        assert english.get(0).messages.get(english.get(0).messages.size() - 1).text.equals("Great, I’ll bring my camera.");
        for (String locale : new String[] {"zh-TW", "en-US"}) {
            MessageBuffer.Chat longName = null;
            for (MessageBuffer.Chat chat : DemoFixtures.conversations(locale))
                if (chat.id.equals(DemoFixtures.LONG_NAME_ID)) longName = chat;
            assert longName != null && !longName.messages.isEmpty() : "The demo list includes a long conversation name";
            for (MessageBuffer.Chat chat : DemoFixtures.conversations(locale))
                assert chat.id.equals(longName.id) || chat.title.length() < longName.title.length() : "The long-name sample has the longest name";
        }
        first.get(0).messages.clear();
        assert !DemoFixtures.conversations().get(0).messages.isEmpty() : "Fixtures must be fresh and isolated";
        System.out.println("PASS: deterministic fictional demo fixtures, unique IDs, coherent detail, isolated copies, all notification states");
    }
}

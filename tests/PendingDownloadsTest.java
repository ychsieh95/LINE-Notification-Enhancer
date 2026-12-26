package cc.holey.linenotificationenhancer;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

public final class PendingDownloadsTest {
    public static void main(String[] args) {
        PendingDownloads pending = new PendingDownloads();
        List<String> updated = new ArrayList<>();
        PendingDownloads.Request first = pending.add("sticker", "chat 1", () -> updated.add("old 1"));
        assert first != null : "The first request starts the download";
        assert pending.add("sticker", "chat 2", () -> updated.add("2")) == null : "A second conversation joins the same download";
        assert pending.add("sticker", "chat 1", () -> updated.add("1")) == null : "The same conversation does not start another";
        PendingDownloads.Request other = pending.add("other", "chat 1", () -> updated.add("other"));
        assert other != null : "Another address has its own download";
        pending.finish(first).forEach(Runnable::run);
        assert updated.equals(Arrays.asList("1", "2")) : "Every waiting conversation updates once: " + updated;
        assert pending.finish(first).isEmpty() : "Finished actions do not run again";
        PendingDownloads.Request old = pending.add("sticker", "chat 1", () -> { });
        assert old != null : "A failed download can be tried again";
        assert pending.finish(other).size() == 1 : "Other downloads keep waiting";
        pending.clear();
        assert !pending.current(old) : "Clearing invalidates both queued and in-flight saves";
        PendingDownloads.Request fresh = pending.add("sticker", "chat 1", () -> updated.add("fresh"));
        assert fresh != null && pending.current(fresh);
        assert pending.finish(old).isEmpty() && pending.current(fresh) : "Late completion stole the new callbacks";
        pending.finish(fresh).forEach(Runnable::run);
        assert updated.equals(Arrays.asList("1", "2", "fresh"));
        System.out.println("PendingDownloadsTest passed");
    }
}

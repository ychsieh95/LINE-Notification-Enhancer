package cc.holey.linenotificationenhancer;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

public final class PendingDownloadsTest {
    public static void main(String[] args) {
        PendingDownloads pending = new PendingDownloads();
        List<String> updated = new ArrayList<>();
        assert pending.add("sticker", "chat 1", () -> updated.add("old 1")) : "The first request starts the download";
        assert !pending.add("sticker", "chat 2", () -> updated.add("2")) : "A second conversation joins the same download";
        assert !pending.add("sticker", "chat 1", () -> updated.add("1")) : "The same conversation does not start another";
        assert pending.add("other", "chat 1", () -> updated.add("other")) : "Another address has its own download";
        pending.finish("sticker").forEach(Runnable::run);
        assert updated.equals(Arrays.asList("1", "2")) : "Every waiting conversation updates once: " + updated;
        assert pending.finish("sticker").isEmpty() : "Finished actions do not run again";
        assert pending.add("sticker", "chat 1", () -> { }) : "A failed download can be tried again";
        assert pending.finish("other").size() == 1 : "Other downloads keep waiting";
        System.out.println("PendingDownloadsTest passed");
    }
}

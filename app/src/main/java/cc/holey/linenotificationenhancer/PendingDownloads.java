package cc.holey.linenotificationenhancer;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Who waits for each address being downloaded, so one download updates every conversation that shows the image. */
final class PendingDownloads {
    private final Map<String, Map<Object, Runnable>> waiting = new HashMap<>();

    /**
     * Adds {@code done} for {@code url} and returns whether the download must be started. Each {@code owner}
     * waits once per address: asking again replaces its earlier action.
     */
    synchronized boolean add(String url, Object owner, Runnable done) {
        Map<Object, Runnable> actions = waiting.get(url);
        boolean start = actions == null;
        if (start) waiting.put(url, actions = new LinkedHashMap<>());
        actions.put(owner, done);
        return start;
    }

    /** Ends the download of {@code url} and returns the actions that waited for it, in order. */
    synchronized List<Runnable> finish(String url) {
        Map<Object, Runnable> actions = waiting.remove(url);
        return actions == null ? new ArrayList<>() : new ArrayList<>(actions.values());
    }
}

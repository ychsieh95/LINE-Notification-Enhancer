package cc.holey.linenotificationenhancer;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Who waits for each address being downloaded, so one download updates every conversation that shows the image. */
final class PendingDownloads {
    static final class Request {
        final String url;
        private final Map<Object, Runnable> actions = new LinkedHashMap<>();
        Request(String url) { this.url = url; }
    }
    private final Map<String, Request> waiting = new HashMap<>();

    /**
     * Adds {@code done} for {@code url} and returns a new download to start, or null if already pending. Each {@code owner}
     * waits once per address: asking again replaces its earlier action.
     */
    synchronized Request add(String url, Object owner, Runnable done) {
        Request request = waiting.get(url);
        boolean start = request == null;
        if (start) waiting.put(url, request = new Request(url));
        request.actions.put(owner, done);
        return start ? request : null;
    }

    /** A later request for the same address after clearing belongs to a different download. */
    synchronized void clear() { waiting.clear(); }
    synchronized boolean current(Request request) { return waiting.get(request.url) == request; }

    /** Ends the download and returns the actions that waited for it, in order. */
    synchronized List<Runnable> finish(Request request) {
        if (!current(request)) return new ArrayList<>();
        waiting.remove(request.url);
        return new ArrayList<>(request.actions.values());
    }
}

package cc.holey.linenotificationenhancer;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.Reader;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.HashSet;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Reads the documented Markdown subset in the language-specific history READMEs. */
public final class UpdateHistory {
    private static final Pattern RELEASE = Pattern.compile(
            "((?:(?:alpha|beta|rc) )?[0-9]+(?:\\.[0-9]+)+(?:-[0-9A-Za-z.-]+)?) \\((\\d{4}-\\d{2}-\\d{2}|Unreleased|未發行)\\)");
    public static final class Entry {
        public final String heading;
        public final String version;
        public final LocalDate releaseDate;
        public final List<Change> changes = new ArrayList<>();
        private Entry(String version, LocalDate releaseDate, String heading) {
            this.version = version;
            this.releaseDate = releaseDate;
            this.heading = heading;
        }
    }

    public static final class Change {
        public final String title;
        public String body = "";
        private Change(String title) { this.title = title; }
    }

    private UpdateHistory() { }

    public static String assetName(String languageTag) {
        return Locale.forLanguageTag(languageTag).getLanguage().equals("zh")
                ? "README.zh-TW.md" : "README.en-US.md";
    }

    /** Builds before the first Play Store release, shown together in one collapsed group. */
    public static boolean closedTesting(Entry entry) { return entry.version.startsWith("alpha "); }

    /** The versions to show: an upcoming version appears only in debug builds. */
    public static List<Entry> shown(List<Entry> entries, boolean debugBuild) {
        List<Entry> result = new ArrayList<>();
        for (Entry entry : entries) if (debugBuild || entry.releaseDate != null) result.add(entry);
        return result;
    }

    /** Only the upcoming version and the newest release start expanded. */
    public static boolean expandedByDefault(List<Entry> shown, Entry entry) {
        if (entry.releaseDate == null) return true;
        for (Entry item : shown) if (item.releaseDate != null) return item == entry;
        return false;
    }

    public static List<Entry> read(Reader source) throws IOException {
        List<Entry> entries = new ArrayList<>();
        Set<String> versions = new HashSet<>();
        Entry entry = null;
        Change change = null;
        boolean paragraphBreak = false;
        BufferedReader reader = new BufferedReader(source);
        String line;
        while ((line = reader.readLine()) != null) {
            line = line.trim();
            if (line.startsWith("## ")) {
                String heading = line.substring(3).trim();
                Matcher release = RELEASE.matcher(heading);
                if (!release.matches()) throw new IOException("Expected VERSION (YYYY-MM-DD) or VERSION (Unreleased): " + heading);
                boolean upcoming = release.group(2).equals("Unreleased") || release.group(2).equals("未發行");
                LocalDate date;
                try { date = upcoming ? null : LocalDate.parse(release.group(2)); }
                catch (DateTimeParseException invalid) {
                    throw new IOException("Invalid release date: " + heading, invalid);
                }
                if (!versions.add(release.group(1))) throw new IOException("Duplicate version: " + release.group(1));
                if (upcoming && !entries.isEmpty()) throw new IOException("Only the first version may be unreleased");
                if (entry != null && entry.releaseDate != null && date != null && date.isAfter(entry.releaseDate))
                    throw new IOException("Releases must be newest first: " + heading);
                entry = new Entry(release.group(1), date, heading);
                entries.add(entry);
                change = null;
            } else if (line.startsWith("### ")) {
                if (entry == null) throw new IOException("Change needs a version heading");
                String title = line.substring(4).trim();
                if (title.isEmpty()) throw new IOException("Change title is empty");
                change = new Change(title);
                entry.changes.add(change);
                paragraphBreak = false;
            } else if (line.isEmpty()) {
                paragraphBreak = true;
            } else if (entry == null) {
                // Ignore the document title, language link, and editing instructions.
                continue;
            } else {
                if (change == null) throw new IOException("Text needs a change heading: " + line);
                change.body += (change.body.isEmpty() ? "" : paragraphBreak ? "\n\n" : " ") + line;
                paragraphBreak = false;
            }
        }
        if (entries.isEmpty()) throw new IOException("History has no releases");
        for (Entry item : entries) {
            if (item.changes.isEmpty()) throw new IOException("Release has no changes: " + item.heading);
            for (Change note : item.changes) if (note.body.isEmpty()) throw new IOException("Change has no text: " + note.title);
        }
        return entries;
    }
}

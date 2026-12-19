package cc.holey.linenotificationenhancer;

import java.io.IOException;
import java.io.StringReader;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

public final class UpdateHistoryTest {
    public static void main(String[] args) throws Exception {
        List<UpdateHistory.Entry> english = readFile("en-US");
        List<UpdateHistory.Entry> chinese = readFile("zh-TW");
        assert english.size() == chinese.size() && !english.isEmpty();
        for (int i = 0; i < english.size(); i++) {
            assert english.get(i).version.equals(chinese.get(i).version);
            assert java.util.Objects.equals(english.get(i).releaseDate, chinese.get(i).releaseDate);
            assert english.get(i).changes.size() == chinese.get(i).changes.size();
            List<UpdateHistory.Change> changes = english.get(i).changes;
            for (int j = 1; j < changes.size(); j++) {
                assert changes.get(j - 1).title.compareToIgnoreCase(changes.get(j).title) <= 0
                        : "History sections must be alphabetical within each version";
            }
        }
        List<UpdateHistory.Entry> projectEnglish = readProjectFile("en-US");
        List<UpdateHistory.Entry> projectChinese = readProjectFile("zh-TW");
        assert projectEnglish.size() == projectChinese.size() && !projectEnglish.isEmpty();
        for (int i = 0; i < projectEnglish.size(); i++) {
            assert projectEnglish.get(i).version.equals(projectChinese.get(i).version);
            assert java.util.Objects.equals(projectEnglish.get(i).releaseDate, projectChinese.get(i).releaseDate);
            assert projectEnglish.get(i).changes.size() == projectChinese.get(i).changes.size();
            List<UpdateHistory.Change> changes = projectEnglish.get(i).changes;
            for (int j = 1; j < changes.size(); j++)
                assert changes.get(j - 1).title.compareToIgnoreCase(changes.get(j).title) <= 0
                    : "Project history sections must be alphabetical within each version";
        }
        List<String> projectOnlyTitles = List.of("Agent instruction formatting", "Coding agent instructions",
            "Documentation folders", "Gradle installation guide", "Gradle lint cleanup", "Gradle lint report",
            "Gradle toolchain compatibility", "Ignore full build directories", "Ignore private files",
            "Local development build", "Project risk review", "README formatting");
        for (String title : projectOnlyTitles) {
            assert projectEnglish.stream().flatMap(entry -> entry.changes.stream()).anyMatch(change -> change.title.equals(title));
            assert english.stream().flatMap(entry -> entry.changes.stream()).noneMatch(change -> change.title.equals(title))
                : "Project-only change leaked into app history: " + title;
        }
        java.util.Properties version = new java.util.Properties();
        try (java.io.Reader reader = Files.newBufferedReader(Path.of("version.properties"))) { version.load(reader); }
        UpdateHistory.Entry installed = english.stream()
                .filter(entry -> entry.version.equals(version.getProperty("versionName"))).findFirst().orElseThrow();
        assert (installed.releaseDate == null ? "Unreleased" : installed.releaseDate.toString())
                .equals(version.getProperty("releaseDate"));
        assert Integer.parseInt(version.getProperty("versionCode")) > 0;
        UpdateHistory.Entry alpha12 = english.stream().filter(entry -> entry.version.equals("alpha 1.2")).findFirst().orElseThrow();
        UpdateHistory.Entry alpha11 = english.stream().filter(entry -> entry.version.equals("alpha 1.1")).findFirst().orElseThrow();
        UpdateHistory.Entry alpha10 = english.stream().filter(entry -> entry.version.equals("alpha 1.0")).findFirst().orElseThrow();
        assert alpha12.heading.equals("alpha 1.2 (2026-11-01)");
        assert alpha12.changes.size() == 3;
        for (String title : new String[] {"Optimized layouts", "History maintained in Markdown", "Official website and privacy links"}) {
            assert alpha12.changes.stream().anyMatch(change -> change.title.equals(title));
            assert alpha11.changes.stream().noneMatch(change -> change.title.equals(title));
        }
        for (String title : new String[] {"Updated app icons", "Cleaner More pages", "About and official links", "Selective backups on one page"}) {
            assert alpha11.changes.stream().anyMatch(change -> change.title.equals(title));
        }
        assert alpha12.changes.stream().anyMatch(change -> change.body.contains("https://holey.cc/Tools/LineNotificationEnhancer/Privacy"));
        assert alpha10.changes.stream().anyMatch(change -> change.title.equals("Permissions"));
        assert alpha10.changes.stream().anyMatch(change -> change.title.equals("Conversations"));
        assert english.stream().flatMap(entry -> entry.changes.stream())
                .noneMatch(change -> change.title.contains("Faster cleanup of old messages"));
        assert chinese.stream().flatMap(entry -> entry.changes.stream())
                .noneMatch(change -> change.title.contains("加快舊訊息清理"));
        assert UpdateHistory.assetName("en-US").equals("README.en-US.md");
        assert UpdateHistory.assetName("zh-TW").equals("README.zh-TW.md");
        assert UpdateHistory.assetName("zh-Hant-TW").equals("README.zh-TW.md");
        assert UpdateHistory.assetName("fr-FR").equals("README.en-US.md");
        String sample = "# Notes\nInstructions ignored.\n## 1.0 (2026-11-01)\n### Title\nFirst line\nsecond line\n\nNext paragraph.\n";
        assert UpdateHistory.read(new StringReader(sample)).get(0).changes.get(0).body
                .equals("First line second line\n\nNext paragraph.");
        for (String name : new String[] {"alpha 1.1", "beta 1.2", "rc 2.0", "1.1-alpha.1"}) {
            List<UpdateHistory.Entry> prerelease = UpdateHistory.read(new StringReader(
                    "## " + name + " (2026-10-31)\n### Changes\nRelease notes.\n"));
            assert prerelease.get(0).version.equals(name);
        }
        rejects(sample + "## alpha 1.2 (Unreleased)\n### Upcoming\nNotes");
        rejects("## alpha 1.2 (Unreleased)\n### Upcoming\nNotes\n## alpha 1.3 (Unreleased)\n### Later\nNotes");
        rejects("# No languages");
        rejects("## 1.0 (2026-02-30)\n### Title\nBody");
        rejects("## 1.0 (2026-11-01)");
        rejects("## 1.0 (2026-11-01)\n### No body");
        rejects("### No date\nBody");
        rejects(sample + "## 0.9 (2026-11-02)\n### Title\nBody");
        rejects(sample + "## 1.0 (2026-10-31)\n### Title\nBody");
        rejects(sample + "## Invalid version\n");
        rejects("## 2026-11-01 · Old date format\n### Title\nBody");
        rejects("## 1 (2026-11-01)\n### Title\nBody");
        List<UpdateHistory.Entry> releases = UpdateHistory.read(new StringReader(
                sample + "## 0.9 (2026-11-01)\n### Earlier release\nSame-day release.\n"
                + "## 0.8 (2026-10-31)\n### Previous release\nOlder changes.\n"));
        assert releases.size() == 3;
        assert releases.get(1).version.equals("0.9");
        assert releases.get(2).releaseDate.toString().equals("2026-10-31");
        List<UpdateHistory.Entry> timeline = UpdateHistory.read(new StringReader(
                "## 1.1 (Unreleased)\n### Next\nUpcoming.\n## 1.0 (2026-11-28)\n### First\nRelease.\n"
                + "## alpha 1.1 (2026-11-01)\n### Test\nBuild.\n## alpha 1.0 (2026-10-31)\n### Test\nBuild.\n"));
        List<UpdateHistory.Entry> release = UpdateHistory.shown(timeline, false);
        assert release.size() == 3 && release.get(0).version.equals("1.0") : "Release builds hide the upcoming version";
        assert UpdateHistory.expandedByDefault(release, release.get(0));
        assert !UpdateHistory.expandedByDefault(release, release.get(1));
        List<UpdateHistory.Entry> debug = UpdateHistory.shown(timeline, true);
        assert debug.size() == 4;
        assert UpdateHistory.expandedByDefault(debug, debug.get(0)) && UpdateHistory.expandedByDefault(debug, debug.get(1));
        assert !UpdateHistory.expandedByDefault(debug, debug.get(2));
        assert !UpdateHistory.closedTesting(debug.get(1)) && UpdateHistory.closedTesting(debug.get(2));
        System.out.println("PASS: separated bilingual app/project history, release dates, locale fallback, paragraphs, duplicate versions, release ordering and timeline grouping");
    }

    private static List<UpdateHistory.Entry> readFile(String languageTag) throws Exception {
        return UpdateHistory.read(new StringReader(Files.readString(
                Path.of("docs", "update-history", "app", UpdateHistory.assetName(languageTag)))));
    }

    private static List<UpdateHistory.Entry> readProjectFile(String languageTag) throws Exception {
        return UpdateHistory.read(new StringReader(Files.readString(Path.of("docs", "update-history", "project",
            languageTag.equals("zh-TW") ? "README.zh-TW.md" : "README.en-US.md"))));
    }

    private static void rejects(String markdown) throws Exception {
        try {
            UpdateHistory.read(new StringReader(markdown));
            throw new AssertionError("Malformed history was accepted");
        } catch (IOException expected) { }
    }
}

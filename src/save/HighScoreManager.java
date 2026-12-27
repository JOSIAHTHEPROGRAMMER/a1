package save;

import java.io.*;
import java.nio.file.*;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;

// Keeps the top 10 scores across sessions. One line per entry in the save file,
// format is name pipe score pipe timestamp, since none of those three should ever
// contain a pipe character themselves once the name is sanitized on entry.
public class HighScoreManager {

    public static class ScoreEntry {
        public final String name;
        public final int score;
        public final long timestamp; // epoch millis, formatted for display when needed

        public ScoreEntry(String name, int score, long timestamp) {
            this.name = name;
            this.score = score;
            this.timestamp = timestamp;
        }

        public String getFormattedDate() {
            return new SimpleDateFormat("MMM d, yyyy").format(new Date(timestamp));
        }
    }

    private static final String SCORE_FILE = "data/scores.dat";
    private static final int MAX_ENTRIES = 10;

    private final List<ScoreEntry> entries = new ArrayList<>();

    public HighScoreManager() {
        load();
    }

    public List<ScoreEntry> getEntries() {
        return entries;
    }

    // A score qualifies if the board isn't full yet, or it beats the current lowest entry.
    // Call this before showing the name entry screen so we don't ask for a name that won't make the cut.
    public boolean qualifies(int score) {
        if (entries.size() < MAX_ENTRIES)
            return true;
        return score > entries.get(entries.size() - 1).score;
    }

    public void addScore(String rawName, int score) {
        String cleanName = sanitizeName(rawName);
        entries.add(new ScoreEntry(cleanName, score, System.currentTimeMillis()));
        entries.sort((a, b) -> b.score - a.score);
        while (entries.size() > MAX_ENTRIES)
            entries.remove(entries.size() - 1);
        save();
    }

    // Strips anything that would break the save file's format, and caps the length
    // so long names don't wreck the leaderboard layout on screen.
    private String sanitizeName(String rawName) {
        String cleaned = rawName == null ? "" : rawName.replace("|", "").trim();
        if (cleaned.isEmpty())
            cleaned = "Player";
        if (cleaned.length() > 12)
            cleaned = cleaned.substring(0, 12);
        return cleaned;
    }

    private void load() {
        entries.clear();
        Path path = Path.of(SCORE_FILE);
        if (!Files.exists(path))
            return;

        try {
            List<String> lines = Files.readAllLines(path);
            for (String line : lines) {
                String[] parts = line.split("\\|", 3);
                if (parts.length != 3)
                    continue;
                String name = parts[0];
                int score = Integer.parseInt(parts[1].trim());
                long timestamp = Long.parseLong(parts[2].trim());
                entries.add(new ScoreEntry(name, score, timestamp));
            }
            entries.sort((a, b) -> b.score - a.score);
        } catch (IOException | NumberFormatException e) {
            // A corrupt or missing save file just means an empty leaderboard, not a crash.
            System.out.println("Could not load high scores: " + e);
        }
    }

    private void save() {
        try {
            File file = new File(SCORE_FILE);
            file.getParentFile().mkdirs();
            try (PrintWriter pw = new PrintWriter(new FileWriter(file))) {
                for (ScoreEntry entry : entries)
                    pw.println(entry.name + "|" + entry.score + "|" + entry.timestamp);
            }
        } catch (IOException e) {
            System.out.println("Could not save high scores: " + e);
        }
    }
}

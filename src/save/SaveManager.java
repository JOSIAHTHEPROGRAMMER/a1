package save;

import entities.DamagePack;
import java.io.File;
import java.io.FileWriter;
import java.io.IOException;
import java.io.PrintWriter;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.EnumSet;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;
import world.Mode;
import world.WaveManager;

// Reads and writes the save file, one value per line
public final class SaveManager {

    // wave is the last one finished, so Continue starts the one after it
    public record SaveData(int wave, int score, Mode mode,
            int coins, int treasureHp, Set<DamagePack.Tier> upgrades) {
    }

    private static final String SAVE_FILE = "data/save.dat";

    public void save(SaveData data) {
        try {
            File file = new File(SAVE_FILE);
            file.getParentFile().mkdirs();
            try (PrintWriter pw = new PrintWriter(new FileWriter(file))) {
                pw.println(data.wave());
                pw.println(data.score());
                pw.println(WaveManager.levelOf(data.wave())); // not read back
                pw.println(data.mode().name());
                pw.println(data.coins());
                pw.println(data.treasureHp());
                pw.println(data.upgrades().stream().map(Enum::name).collect(Collectors.joining(",")));
            }
        } catch (IOException e) {
            e.printStackTrace();
        }
    }

    // null when there is no usable save
    public SaveData load() {
        try {
            List<String> lines = Files.readAllLines(Path.of(SAVE_FILE));
            Mode mode = readMode(lines);
            return new SaveData(readInt(lines, 0),
                    readInt(lines, 1),
                    mode,
                    lines.size() > 4 ? readInt(lines, 4) : 0,
                    lines.size() > 5 ? readInt(lines, 5) : mode.treasureHp,
                    readUpgrades(lines));
        } catch (Exception e) {
            return null;
        }
    }

    private int readInt(List<String> lines, int line) {
        return Integer.parseInt(lines.get(line).trim());
    }

    private Set<DamagePack.Tier> readUpgrades(List<String> lines) {
        Set<DamagePack.Tier> upgrades = EnumSet.noneOf(DamagePack.Tier.class);
        if (lines.size() > 6) {
            for (String name : lines.get(6).split(",")) {
                if (!name.isBlank())
                    upgrades.add(DamagePack.Tier.valueOf(name.trim()));
            }
        }
        return upgrades;
    }

    private Mode readMode(List<String> lines) {
        try {
            return Mode.valueOf(lines.get(3).trim());
        } catch (Exception e) {
            return Mode.MEDIUM; // old save files have no mode line
        }
    }
}

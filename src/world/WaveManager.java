package world;

import entities.bullets.BulletType;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Random;

// Handles wave progression and unlocks
public class WaveManager {

    public static final int WAVES_PER_LEVEL = 3;
    private static final int MAX_LEVEL = 5;
    private static final int TOTAL_WAVES = WAVES_PER_LEVEL * MAX_LEVEL;

    // bullets gained at the start of each level
    private static final List<List<BulletType>> BULLET_UNLOCKS = List.of(
            List.of(BulletType.BASIC, BulletType.FIRE),
            List.of(BulletType.FREEZE, BulletType.ELECTRIC),
            List.of(BulletType.SPIRIT, BulletType.EXPLOSIVE),
            List.of(BulletType.PIERCING, BulletType.RAPID),
            List.of(BulletType.TELEPORT));

    private int currentWave = 0;
    private boolean endless = false;
    private final Random random = new Random();

    public int getCurrentWave() {
        return currentWave;
    }

    public int getCurrentLevel() {
        return levelOf(currentWave);
    }

    public static int levelOf(int wave) {
        return Math.max(1, (wave + WAVES_PER_LEVEL - 1) / WAVES_PER_LEVEL);
    }

    public boolean isFinished() {
        return !endless && currentWave >= TOTAL_WAVES;
    }

    // worked out from the current level so it can never fall out of step
    public List<BulletType> getUnlockedBullets() {
        return BULLET_UNLOCKS.stream()
                .limit(getCurrentLevel())
                .flatMap(List::stream)
                .toList();
    }

    public List<MonsterType> getUnlockedMonsters() {
        return Arrays.stream(MonsterType.values())
                .filter(type -> type.getUnlockWave() <= currentWave)
                .toList();
    }

    public void setEndless(boolean endless) {
        this.endless = endless;
    }

    // Jump to a specific wave
    public void skipToWave(int targetWave) {
        currentWave = targetWave;
    }

    // Waves grow each level and stop growing after the last one
    private int getWaveSize() {
        int level = Math.min(getCurrentLevel(), MAX_LEVEL);
        return random.nextInt(4, 5 + level) + level;
    }

    // Generate next wave
    public SpawnData nextWave() {
        currentWave++;

        int size = getWaveSize();
        List<MonsterType> pool = getUnlockedMonsters();
        List<MonsterType> nonHealers = pool.stream()
                .filter(type -> type != MonsterType.HEALER)
                .toList();
        List<MonsterType> selected = new ArrayList<>();

        for (int i = 0; i < size; i++) {
            MonsterType pick = pool.get(random.nextInt(pool.size()));

            // Prevent all-healer waves
            boolean onlyHealers = selected.stream().allMatch(type -> type == MonsterType.HEALER);
            if (pick == MonsterType.HEALER && onlyHealers)
                pick = nonHealers.get(random.nextInt(nonHealers.size()));

            selected.add(pick);
        }

        return new SpawnData(currentWave, getCurrentLevel(), selected);
    }
}

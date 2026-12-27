package game;

import entities.Player;
import entities.Portal;
import entities.Treasure;
import entities.monsters.Monster;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedList;
import java.util.List;
import java.util.Random;
import javax.swing.JPanel;
import world.Mode;
import world.MonsterType;
import world.SolidObjectManager;
import world.SolidObjectManager.PortalSpawn;
import world.SpawnData;
import world.WaveManager;
import world.WorldConfig;

// Brings monsters into the game, through the portals and from the sky
public class MonsterSpawner {

    private static final int SKY_DROP_BASE_INTERVAL = 100;
    private static final int SKY_DROP_MIN_INTERVAL = 60;

    private final Mode mode;
    private final JPanel panel;
    private final Player player;
    private final Treasure treasure;
    private final SolidObjectManager solidObjects;
    private final WaveManager waveManager;
    private final List<Monster> activeMonsters; // shared with the session
    private final Random random = new Random();

    private final LinkedList<Monster> spawnQueue = new LinkedList<>();
    private final ArrayList<Portal> portals = new ArrayList<>();
    private int spawnTickTimer;
    private int skyDropTimer;
    private SpawnData currentSpawnData;

    MonsterSpawner(Mode mode, JPanel panel, Player player, Treasure treasure,
            SolidObjectManager solidObjects, WaveManager waveManager, List<Monster> activeMonsters) {
        this.mode = mode;
        this.panel = panel;
        this.player = player;
        this.treasure = treasure;
        this.solidObjects = solidObjects;
        this.waveManager = waveManager;
        this.activeMonsters = activeMonsters;
    }

    // true while monsters are still waiting to come out
    boolean hasQueued() {
        return !spawnQueue.isEmpty();
    }

    List<Portal> portals() {
        return portals;
    }

    // lets the next queued monster out when its turn comes
    void tickQueue() {
        if (spawnQueue.isEmpty())
            return;
        spawnTickTimer++;
        if (spawnTickTimer >= mode.spawnInterval) {
            spawnTickTimer = 0;
            Monster m = spawnQueue.poll();
            m.collideWithMonster(activeMonsters);
            activeMonsters.add(m);
        }
    }

    void spawnWave() {
        if (waveManager.isFinished())
            return;

        currentSpawnData = waveManager.nextWave();

        solidObjects.loadLevel(currentSpawnData.level());
        rebuildPortals();

        List<PortalSpawn> portalData = solidObjects.getPortalSpawnData();

        spawnQueue.clear();
        spawnTickTimer = mode.spawnInterval; // fire first monster immediately

        for (MonsterType type : pickLineup()) {
            PortalSpawn pt = portalData.get(random.nextInt(portalData.size()));
            int xPos = pt.x() + pt.width() / 2 - 20; // centre of portal minus half monster width
            int yPos = pt.y() - 58;

            spawnQueue.add(createFacingTreasure(type, xPos, yPos));
        }
    }

    private void rebuildPortals() {
        portals.clear();
        for (PortalSpawn pt : solidObjects.getPortalSpawnData())
            portals.add(new Portal(pt.x(), pt.y(), pt.width(), pt.ground()));
    }

    // the wave's monsters, shuffled so portal assignment is random, then sized for the mode
    private List<MonsterType> pickLineup() {
        List<MonsterType> lineup = new ArrayList<>(currentSpawnData.monsterTypes());
        Collections.shuffle(lineup, random);

        int count = (int) Math.max(1, Math.round(lineup.size() * mode.waveSize));
        if (mode == Mode.ENDLESS)
            count += Math.max(0, currentSpawnData.wave() - 15) / 3; // keeps growing
        for (int i = 0; lineup.size() < count; i++)
            lineup.add(lineup.get(i));
        return lineup.subList(0, count);
    }

    // extra slimes from level 3 on, only while a wave is being fought
    void tickSkyDrop(boolean underground, double viewX) {
        if (underground || currentSpawnData == null || currentSpawnData.level() < 3 || activeMonsters.isEmpty()) {
            skyDropTimer = 0;
            return;
        }
        skyDropTimer++;
        int interval = Math.max(SKY_DROP_MIN_INTERVAL,
                SKY_DROP_BASE_INTERVAL - (currentSpawnData.level() - 3) * 10);
        interval = interval * mode.spawnInterval / Mode.MEDIUM.spawnInterval;
        if (skyDropTimer >= interval) {
            skyDropTimer = 0;
            dropMonsterFromSky(viewX);
        }
    }

    private void dropMonsterFromSky(double viewX) {
        if (currentSpawnData.level() > 2 && random.nextInt(10) != 0)
            return;

        // Only slimes drop from the sky
        if (!waveManager.getUnlockedMonsters().contains(MonsterType.SPLIT_SLIME))
            return;

        int margin = 80;
        int spawnX = (int) (viewX + margin + random.nextInt(Math.max(1, WorldConfig.VIEW_W - margin * 2)));
        int spawnY = -120;

        activeMonsters.add(createFacingTreasure(MonsterType.SPLIT_SLIME, spawnX, spawnY));
    }

    private Monster createFacingTreasure(MonsterType type, int xPos, int yPos) {
        Monster m = createMonster(type, xPos, yPos);
        m.sharedMonsterList = activeMonsters;
        m.setSolidObjectManager(solidObjects);

        int treasureCX = (int) treasure.getBoundingRectangle().getCenterX();
        int speed = Math.max(1, Math.abs(m.getDx()));
        m.setDx(xPos < treasureCX ? speed : -speed);
        return m;
    }

    // every monster in the game is made here so the mode always applies
    private Monster createMonster(MonsterType type, int xPos, int yPos) {
        Monster m = type.create(panel, xPos, yPos, player, treasure);
        int wave = waveManager.getCurrentWave();
        m.applyDifficulty(mode.healthAt(wave), mode.damageAt(wave), mode.monsterSpeed);
        return m;
    }
}

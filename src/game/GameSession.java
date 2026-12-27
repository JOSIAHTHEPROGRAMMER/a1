package game;

import entities.Player;
import entities.Portal;
import entities.Treasure;
import entities.bullets.Bullet;
import entities.bullets.BulletType;
import entities.monsters.Monster;
import java.util.ArrayList;
import java.util.List;
import javax.swing.JPanel;
import save.SaveManager;
import world.Mode;
import world.SolidObjectManager;
import world.WaveManager;
import world.WorldConfig;

// One run of the game: everything in the world and the rules that move it on
public class GameSession {

    private final Mode mode;
    private final Player player;
    private final Treasure treasure;
    private final SolidObjectManager solidObjectManager = new SolidObjectManager(); // starts at level 1
    private final WaveManager waveManager = new WaveManager();
    private final ArrayList<Monster> activeMonsters = new ArrayList<>();

    private final MonsterSpawner spawner;
    private final Combat combat;
    private final Supplies supplies;

    private int monstersKilled;
    private boolean underground;
    private BulletType lockedPick; // last bullet asked for that is still locked

    public GameSession(Mode mode, JPanel panel, Notifier notifier) {
        this.mode = mode;
        waveManager.setEndless(mode == Mode.ENDLESS);

        int worldCx = WorldConfig.WORLD_W / 2;
        player = new Player(panel, worldCx, 0);
        player.setSolidObjectManager(solidObjectManager); // player can land on platforms
        treasure = new Treasure(worldCx, WorldConfig.FLOOR_Y - 45, mode.treasureHp);

        spawner = new MonsterSpawner(mode, panel, player, treasure, solidObjectManager, waveManager,
                activeMonsters);
        combat = new Combat(player, activeMonsters);
        supplies = new Supplies(mode, player, treasure, notifier);
    }

    public boolean isLost() {
        return treasure.isDestroyed();
    }

    // call before update, so the camera can follow in between
    public void movePlayer() {
        player.updatePhysics();
    }

    // viewX is the left edge of the screen in the world
    public Outcome update(double viewX, boolean canCollect) {
        spawner.tickQueue();
        if (!underground)
            combat.stomp();
        else if (canCollect)
            supplies.collect();

        for (Monster m : activeMonsters)
            m.move();
        combat.moveBullets();
        combat.tickBulletEffects();
        combat.spawnPendingMinis();

        int kills = combat.removeDeadMonsters();
        monstersKilled += kills;
        supplies.earn(kills);

        supplies.tickRespawns();
        spawner.tickSkyDrop(underground, viewX);
        return outcome();
    }

    private Outcome outcome() {
        if (!activeMonsters.isEmpty() || spawner.hasQueued())
            return Outcome.RUNNING;
        return waveManager.isFinished() ? Outcome.WON : Outcome.WAVE_CLEARED;
    }

    public void spawnWave() {
        spawner.spawnWave();
    }

    public void shoot(int worldX, int worldY) {
        if (!underground)
            combat.shoot(worldX, worldY);
    }

    public void selectBullet(BulletType type) {
        if (!waveManager.getUnlockedBullets().contains(type)) {
            lockedPick = type;
            return;
        }
        lockedPick = null;
        player.setBulletType(type);
    }

    public void setUnderground(boolean below) {
        underground = below;
        if (below) {
            combat.clearBullets();
            player.setSolidObjectManager(null);
        } else {
            player.setSolidObjectManager(solidObjectManager);
        }
    }

    // finishedWaves is where Continue will carry on from
    public SaveManager.SaveData snapshot(int finishedWaves) {
        int level = (finishedWaves + 2) / 3;
        return new SaveManager.SaveData(finishedWaves, monstersKilled, level, mode,
                supplies.coins(), treasure.getHp(), supplies.upgrades());
    }

    // puts a new session back to a saved point and starts the next wave
    public void restore(SaveManager.SaveData save) {
        waveManager.skipToWave(save.wave());
        monstersKilled = save.score();
        treasure.takeDamage(treasure.getMaxHp() - save.treasureHp());
        supplies.restore(save.coins(), save.upgrades());
        spawnWave();
    }

    public int score() {
        return monstersKilled;
    }

    public int wave() {
        return waveManager.getCurrentWave();
    }

    public int level() {
        return waveManager.getCurrentLevel();
    }

    public boolean isUnderground() {
        return underground;
    }

    public BulletType lockedPick() {
        return lockedPick;
    }

    public List<BulletType> unlockedBullets() {
        return waveManager.getUnlockedBullets();
    }

    public Player player() {
        return player;
    }

    public Treasure treasure() {
        return treasure;
    }

    public List<Monster> monsters() {
        return activeMonsters;
    }

    public List<Bullet> bullets() {
        return combat.bullets();
    }

    public List<Portal> portals() {
        return spawner.portals();
    }

    public SolidObjectManager solidObjects() {
        return solidObjectManager;
    }

    public Supplies supplies() {
        return supplies;
    }
}

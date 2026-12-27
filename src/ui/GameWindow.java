package ui;

import entities.DamagePack;
import entities.HealthPack;
import entities.Player;
import entities.Portal;
import entities.Treasure;
import entities.bullets.Bullet;
import entities.bullets.BulletType;
import entities.monsters.MiniSlime;
import entities.monsters.Monster;
import entities.monsters.SplitSlime;
import java.awt.*;
import java.awt.event.*;
import java.awt.geom.Rectangle2D;
import java.awt.image.BufferedImage;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.EnumSet;
import java.util.Iterator;
import java.util.LinkedList;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.Set;
import javax.swing.*;
import save.HighScoreManager;
import save.SaveManager;
import ui.screens.*;
import util.SoundManager;
import world.BackgroundManager;
import world.Mode;
import world.MonsterType;
import world.SolidObjectManager;
import world.SolidObjectManager.PortalSpawn;
import world.SpawnData;
import world.WaveManager;
import world.WorldConfig;

public class GameWindow extends JFrame
        implements Game, Runnable, KeyListener, MouseListener, MouseMotionListener {

    private volatile GameState state = GameState.MENU;

    private final Map<GameState, Screen> screens = new EnumMap<>(GameState.class);
    private final Backdrop backdrop = new Backdrop();
    private final Point mouse = new Point(-1, -1);
    private Mode mode = Mode.MEDIUM;

    private static final int W = WorldConfig.VIEW_W;
    private static final int H = WorldConfig.VIEW_H;

    private BackgroundManager surfaceBgManager;

    private JPanel gameArea;

    private BufferedImage offscreen;
    private Thread gameThread;
    private volatile boolean isRunning;
    private final Object gameLock = new Object(); // guards game state across threads

    private final SoundManager soundManager = SoundManager.getInstance();
    private final Random random = new Random();

    private final HighScoreManager highScoreManager = new HighScoreManager();
    private boolean pendingWon; // remembers win/loss while the player is typing their name

    private static final int STOMP_DAMAGE = 40;

    private Player player;

    private Treasure treasure;
    private ArrayList<Bullet> bullets;
    private ArrayList<Monster> activeMonsters;

    private int monstersKilled;
    private int currentWave;
    private long lastShotTime;
    private int completedLevel = 0;
    private boolean gameStarted;

    private final SaveManager saveManager = new SaveManager();
    private final Camera camera = new Camera();
    private final Hud hudView = new Hud();
    private final WorldRenderer worldRenderer = new WorldRenderer();
    private final UndergroundTransition transition = new UndergroundTransition();
    private BulletType lockedPick; // last bullet asked for that is still locked

    private final WaveManager waveManager = new WaveManager();
    private SolidObjectManager solidObjectManager;
    private SpawnData currentSpawnData;

    // Sky-drop system (level 3+)
    private int skyDropTimer = 0;
    private static final int SKY_DROP_BASE_INTERVAL = 100;
    private int coins = 0;

    private boolean underground = false;

    private ArrayList<HealthPack> healthPacks = new ArrayList<>();
    private int healthPackRespawnTimer = 0;

    private ArrayList<DamagePack> damagePacks = new ArrayList<>();

    // portal stuff
    private final LinkedList<Monster> spawnQueue = new LinkedList<>();
    private int spawnTickTimer = 0;
    private ArrayList<Portal> portals = new ArrayList<>();

    public GameWindow() {
        super("Last Stand");

        gameArea = new JPanel();
        gameArea.setIgnoreRepaint(true);
        gameArea.setPreferredSize(new Dimension(W, H));

        setContentPane(gameArea);
        pack();
        setLocationRelativeTo(null);
        setResizable(false);
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setIgnoreRepaint(true);

        addKeyListener(this);
        gameArea.addMouseListener(this);
        gameArea.addMouseMotionListener(this);

        setFocusable(true);
        setVisible(true);
        requestFocusInWindow();

        offscreen = new BufferedImage(W, H, BufferedImage.TYPE_INT_RGB);
        isRunning = true;
        gameStarted = false;
        createGameEntities();
        createScreens();

        gameThread = new Thread(this);
        gameThread.start();
    }

    private void createScreens() {
        screens.put(GameState.MENU, new MenuScreen(this));
        screens.put(GameState.MODE_SELECT, new ModeSelectScreen(this, backdrop));
        screens.put(GameState.PLAYING, new PlayingScreen(this));
        screens.put(GameState.PAUSED, new PauseScreen(this));
        screens.put(GameState.LEVEL_COMPLETE, new LevelCompleteScreen(this));
        screens.put(GameState.GAME_OVER, new EndScreen(this, backdrop, false));
        screens.put(GameState.WIN, new EndScreen(this, backdrop, true));
        screens.put(GameState.NAME_ENTRY, new NameEntryScreen(this, backdrop));
        screens.put(GameState.LEADERBOARD, new LeaderboardScreen(this, backdrop));
        screens.put(GameState.SETTINGS, new SettingsScreen(this, backdrop));
    }

    private Screen screen() {
        return screens.get(state);
    }

    @Override
    public void goTo(GameState next) {
        screens.get(next).onEnter(state);
        state = next;
    }

    @Override
    public void run() {
        try {
            while (isRunning) {
                synchronized (gameLock) {
                    if (state == GameState.PLAYING)
                        gameUpdate();
                    gameRender();
                }
                Thread.sleep(50);
            }
        } catch (InterruptedException ignored) {
        }
    }

    public void createGameEntities() {
        int worldCx = WorldConfig.WORLD_W / 2;

        solidObjectManager = new SolidObjectManager(); // starts at level 1

        player = new Player(gameArea, worldCx, 0);
        player.setSolidObjectManager(solidObjectManager); // player can land on platforms
        treasure = new Treasure(worldCx, WorldConfig.FLOOR_Y - 45, mode.treasureHp);
        activeMonsters = new ArrayList<>();
        bullets = new ArrayList<>();

        monstersKilled = 0;
        currentWave = 0;
        lastShotTime = 0;
        coins = 0;
        skyDropTimer = 0;
        underground = false;
        transition.reset();
        lockedPick = null;
        healthPackRespawnTimer = 0;
        camera.reset(worldCx - W / 2, player.getY());

        surfaceBgManager = new BackgroundManager(this);

        spawnHealthPacks();
        spawnDamagePacks();

        spawnQueue.clear();
        spawnTickTimer = 0;
        portals.clear();
    }

    private void spawnHealthPacks() {
        healthPacks.clear();
        int packY = WorldConfig.FLOOR_Y - HealthPack.SIZE - 8;
        int[] xs = {
                (int) (WorldConfig.WORLD_W * 0.10),
                (int) (WorldConfig.WORLD_W * 0.33),
                (int) (WorldConfig.WORLD_W * 0.60),
                (int) (WorldConfig.WORLD_W * 0.87)
        };
        for (int x : xs)
            healthPacks.add(new HealthPack(x, packY, mode.healAmount));
    }

    private void spawnDamagePacks() {
        damagePacks.clear();
        int packY = WorldConfig.FLOOR_Y - DamagePack.SIZE - 8;
        damagePacks.add(new DamagePack(
                (int) (WorldConfig.WORLD_W * 0.22), packY, DamagePack.Tier.BRONZE, mode.packCost));
        damagePacks.add(new DamagePack(
                (int) (WorldConfig.WORLD_W * 0.50), packY, DamagePack.Tier.SILVER, mode.packCost));
        damagePacks.add(new DamagePack(
                (int) (WorldConfig.WORLD_W * 0.78), packY, DamagePack.Tier.GOLD, mode.packCost));
    }

    public void startGame() {
        if (!gameStarted) {
            createGameEntities();
            goTo(GameState.PLAYING);
            waveManager.reset();
            gameStarted = true;
            soundManager.playClip("background", true);
        }
    }

    @Override
    public void startMode(Mode chosen) {
        mode = chosen;
        waveManager.setEndless(mode == Mode.ENDLESS);
        startGame();
    }

    @Override
    public void continueSaved() {
        SaveManager.SaveData save = saveManager.load();
        if (save == null)
            return;
        mode = save.mode();
        createGameEntities();
        waveManager.setEndless(mode == Mode.ENDLESS);

        currentWave = save.wave();
        waveManager.skipToWave(currentWave);
        monstersKilled = save.score();
        completedLevel = save.level();
        restoreProgress(save);
        spawnWave();
        gameStarted = true;
        goTo(GameState.PLAYING);
        soundManager.playClip("background", true);
    }

    private void restoreProgress(SaveManager.SaveData save) {
        coins = save.coins();
        treasure.takeDamage(treasure.getMaxHp() - save.treasureHp());
        for (DamagePack dp : damagePacks) {
            if (save.upgrades().contains(dp.getTier())) {
                dp.markPurchased();
                player.applyDamageBuff(dp.getBuffMultiplier());
            }
        }
    }

    // the wave in progress is not finished, so Continue starts it again
    @Override
    public void saveNow() {
        saveProgress(Math.max(0, currentWave - 1));
    }

    private void saveProgress(int finishedWaves) {
        Set<DamagePack.Tier> upgrades = EnumSet.noneOf(DamagePack.Tier.class);
        for (DamagePack dp : damagePacks) {
            if (dp.isPurchased())
                upgrades.add(dp.getTier());
        }
        int level = (finishedWaves + 2) / 3;
        saveManager.save(new SaveManager.SaveData(finishedWaves, monstersKilled, level, mode,
                coins, treasure.getHp(), upgrades));
    }

    @Override
    public void nextLevel() {
        spawnWave();
        gameStarted = true;
        goTo(GameState.PLAYING);
    }

    @Override
    public void stopGame() {
        goTo(GameState.MENU);
        gameStarted = false;
        underground = false;
        transition.reset();
        soundManager.stopClip("background");
    }

    @Override
    public void shootBullet(int screenMouseX, int screenMouseY) {
        if (player == null || !gameStarted || underground)
            return;
        long now = System.currentTimeMillis();
        if (now - lastShotTime >= player.getCurrentCooldown()) {
            int worldMouseX = (int) (screenMouseX + camera.x());
            bullets.add(player.shoot(worldMouseX, screenMouseY));
            soundManager.playClip("shoot", false);
            lastShotTime = now;
        }
    }

    public void setBulletType(BulletType type) {
        if (player == null)
            return;
        if (!waveManager.getUnlockedBullets().contains(type)) {
            lockedPick = type;
            return;
        }
        lockedPick = null;
        player.setBulletType(type);
    }

    private void tickTransition() {
        if (!transition.tick())
            return;
        underground = !underground;
        if (underground) {
            bullets.clear();
            player.setSolidObjectManager(null);
        } else {
            player.setSolidObjectManager(solidObjectManager);
        }
    }

    public void gameUpdate() {
        if (isTreasureDestroyed())
            return;
        tickTransition();
        tickSpawnQueue();
        updatePlayerAndCamera();
        if (underground)
            handleUndergroundPickups();
        moveMonsters();
        processBullets();
        tickBulletEffects();
        spawnPendingMinis();
        removeDeadMonsters();
        tickPackRespawns();
        tickSkyDrop();
        checkWaveProgression();
    }

    private boolean isTreasureDestroyed() {
        if (treasure != null && treasure.isDestroyed()) {
            endGame(false);
            return true;
        }
        return false;
    }

    private void tickSpawnQueue() {
        if (spawnQueue.isEmpty())
            return;
        spawnTickTimer++;
        if (spawnTickTimer >= mode.spawnInterval) {
            spawnTickTimer = 0;
            Monster m = spawnQueue.poll();
            if (m != null) {
                m.collideWithMonster(activeMonsters);
                activeMonsters.add(m);
            }
        }
    }

    private void updatePlayerAndCamera() {
        if (player == null)
            return;
        player.updatePhysics();
        camera.follow(player, surfaceBgManager);
        if (!underground)
            checkStompCollisions();
    }

    private void handleUndergroundPickups() {
        if (transition.isRunning() || player == null)
            return;
        Rectangle2D.Double pRect = player.getBoundingRectangle();
        handleHealthPacks(pRect);
        handleDamagePacks(pRect);
    }

    private void handleHealthPacks(Rectangle2D.Double pRect) {
        for (HealthPack hp : healthPacks) {
            if (hp.checkCollision(pRect)) {
                treasure.heal(hp.getHealAmount());
                hudView.showMessage("+" + hp.getHealAmount() + " Treasure HP!", new Color(80, 255, 120));
                soundManager.playClip("heal", false);
            }
        }
        healthPacks.removeIf(HealthPack::isCollected);

    }

    private void handleDamagePacks(Rectangle2D.Double pRect) {
        for (DamagePack dp : damagePacks) {
            if (dp.isPurchased())
                continue;
            if (dp.tryPurchase(pRect, coins)) {
                coins -= dp.getCost();
                player.applyDamageBuff(dp.getBuffMultiplier());
                int pct = Math.round((dp.getBuffMultiplier() - 1f) * 100);
                hudView.showMessage("Damage +" + pct + "%!  (" + dp.getCost() + " coins spent)", new Color(255, 215, 0));
                soundManager.playClip("heal", false);
            }
        }
    }

    private void moveMonsters() {
        for (Monster m : activeMonsters) {
            m.move();
        }
    }

    private void processBullets() {
        Iterator<Bullet> bi = bullets.iterator();
        while (bi.hasNext()) {
            Bullet b = bi.next();
            b.move();
            if (!b.isActive()) {
                bi.remove();
                continue;
            }

            if (b.canHit() && tryConsumeBullet(b) && b.isRemovedOnHit())
                bi.remove();
        }
    }

    private boolean tryConsumeBullet(Bullet b) {
        Rectangle2D path = b.getSweptArea();

        for (Monster m : activeMonsters) {
            if (m.isDead())
                continue;

            if (m.blocks(b, path)) {
                b.deactivate(); // electric bullets are not removed by the caller
                return true;
            }

            if (m instanceof SplitSlime ss && ss.hitMiniSlime(b, activeMonsters) && !b.isPiercing())
                return true;

            if (path.intersects(m.getBoundingRectangle())) {
                b.onHit(m, activeMonsters);
                if (!b.isPiercing())
                    return true;
            }
        }
        return false;
    }

    private void tickPackRespawns() {
        if (healthPacks.isEmpty()) {
            healthPackRespawnTimer++;
            if (healthPackRespawnTimer >= mode.healthPackRespawn) {
                spawnHealthPacks();
                healthPackRespawnTimer = 0;
            }
        } else {
            healthPackRespawnTimer = 0;
        }
    }

    private void tickBulletEffects() {
        for (Bullet b : bullets)
            b.tickEffects();
        bullets.removeIf(Bullet::isFinished);
    }

    private void spawnPendingMinis() {
        ArrayList<Monster> toAdd = new ArrayList<>();
        for (Monster m : activeMonsters) {
            if (m instanceof SplitSlime ss && !(m instanceof MiniSlime)) {
                List<MiniSlime> minis = ss.drainPendingMinis();
                for (MiniSlime mini : minis)
                    mini.sharedMonsterList = activeMonsters;
                toAdd.addAll(minis);
            }
        }
        activeMonsters.addAll(toAdd);
    }

    private void removeDeadMonsters() {
        Iterator<Monster> mi = activeMonsters.iterator();
        while (mi.hasNext()) {
            Monster m = mi.next();
            if (!m.isRemovable())
                continue;
            if (m.countsAsKill()) {
                monstersKilled++;
                coins++;
            }
            mi.remove();
        }
    }

    private void tickSkyDrop() {
        if (underground || currentSpawnData == null || currentSpawnData.level() < 3 || activeMonsters.isEmpty()) {
            skyDropTimer = 0;
            return;
        }
        skyDropTimer++;
        int interval = Math.max(60, SKY_DROP_BASE_INTERVAL - (currentSpawnData.level() - 3) * 10);
        interval = interval * mode.spawnInterval / Mode.MEDIUM.spawnInterval;
        if (skyDropTimer >= interval) {
            skyDropTimer = 0;
            dropMonsterFromSky();
        }
    }

    private void checkWaveProgression() {
        if (waveManager.isFinished() && activeMonsters.isEmpty() && spawnQueue.isEmpty()) {
            endGame(true);
            return;
        }
        if (activeMonsters.isEmpty() && !waveManager.isFinished() && spawnQueue.isEmpty()) {
            if (currentWave > 0) {
                saveProgress(currentWave);
                hudView.showMessage("Progress saved", new Color(150, 220, 255));
            }
            if (currentWave > 0 && currentWave % 3 == 0) {
                completedLevel = waveManager.getCurrentLevel();
                goTo(GameState.LEVEL_COMPLETE);
                gameStarted = false;

            } else {
                spawnWave();
            }
        }
    }

    public void gameRender() {
        Graphics2D g = (Graphics2D) offscreen.getGraphics();
        g.setTransform(new java.awt.geom.AffineTransform()); // reset every frame
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_OFF);

        screen().draw(g, mouse);
        if (state == GameState.MENU)
            backdrop.captureMenu(offscreen);

        g.dispose();

        Graphics scr = gameArea.getGraphics();
        if (scr != null) {
            scr.drawImage(offscreen, 0, 0, W, H, null);
            scr.dispose();
        }
    }

    // the world, a snapshot of it for backdrops, then everything on top
    @Override
    public void drawGame(Graphics2D g) {
        if (underground)
            worldRenderer.drawUnderground(g, scene(), camera.x(), packRespawnSeconds());
        else
            worldRenderer.drawSurface(g, scene(), surfaceBgManager, camera.x());
        backdrop.captureGame(offscreen);
        hudView.draw(g, hudInfo());
        transition.draw(g);
    }

    @Override
    public void drawStillWorld(Graphics2D g) {
        worldRenderer.drawWithoutBackground(g, scene(), camera.x(), !underground);
    }

    private WorldRenderer.Scene scene() {
        return new WorldRenderer.Scene(player, treasure, activeMonsters, bullets, portals,
                healthPacks, damagePacks, solidObjectManager);
    }

    private Hud.Info hudInfo() {
        return new Hud.Info(currentWave, waveManager.getCurrentLevel(), monstersKilled, coins,
                player.getDamageMultiplier(), player.getCurrentBulletType(), lockedPick,
                underground, underground && !transition.isRunning());
    }

    private int packRespawnSeconds() {
        if (!healthPacks.isEmpty() || healthPackRespawnTimer <= 0)
            return 0;
        return (mode.healthPackRespawn - healthPackRespawnTimer) / 20 + 1;
    }

    @Override
    public SaveManager.SaveData savedGame() {
        return saveManager.load();
    }

    @Override
    public List<HighScoreManager.ScoreEntry> highScores() {
        return highScoreManager.getEntries();
    }

    @Override
    public List<BulletType> unlockedBullets() {
        return waveManager.getUnlockedBullets();
    }

    @Override
    public int score() {
        return monstersKilled;
    }

    @Override
    public int wave() {
        return currentWave;
    }

    @Override
    public int coins() {
        return coins;
    }

    @Override
    public int completedLevel() {
        return completedLevel;
    }

    private void rebuildPortals() {
        portals.clear();
        for (PortalSpawn pt : solidObjectManager.getPortalSpawnData())
            portals.add(new Portal(pt.x(), pt.y(), pt.width(), pt.ground()));
    }

    private void endGame(boolean won) {
        gameStarted = false;
        soundManager.stopClip("background");

        if (highScoreManager.qualifies(monstersKilled)) {
            pendingWon = won;
            goTo(GameState.NAME_ENTRY);
        } else {
            goTo(won ? GameState.WIN : GameState.GAME_OVER);
        }
    }

    // Called when the player confirms their name on the NAME_ENTRY screen.
    // Saves the score, then continues on to the end screen they would have seen
    // anyway.
    @Override
    public void submitName(String name) {
        highScoreManager.addScore(name, monstersKilled);
        goTo(pendingWon ? GameState.WIN : GameState.GAME_OVER);
    }

    private void spawnWave() {
        if (waveManager.isFinished())
            return;

        currentSpawnData = waveManager.nextWave();
        currentWave = currentSpawnData.wave();

        solidObjectManager.loadLevel(currentSpawnData.level());
        rebuildPortals();

        List<PortalSpawn> portalData = solidObjectManager.getPortalSpawnData();
        int treasureCX = (int) treasure.getBoundingRectangle().getCenterX();

        // Shuffle monster list so portal assignment is random each wave
        List<MonsterType> shuffled = new ArrayList<>(currentSpawnData.monsterTypes());
        java.util.Collections.shuffle(shuffled, random);

        int count = (int) Math.max(1, Math.round(shuffled.size() * mode.waveSize));
        if (mode == Mode.ENDLESS)
            count += Math.max(0, currentWave - 15) / 3; // keeps growing
        for (int i = 0; shuffled.size() < count; i++)
            shuffled.add(shuffled.get(i));
        shuffled = shuffled.subList(0, count);

        spawnQueue.clear();
        spawnTickTimer = mode.spawnInterval; // fire first monster immediately

        for (MonsterType type : shuffled) {

            PortalSpawn pt = portalData.get(random.nextInt(portalData.size()));
            int xPos = pt.x() + pt.width() / 2 - 20; // centre of portal minus half monster width
            int yPos = pt.y() - 58;

            Monster m = createMonster(type, xPos, yPos);
            m.sharedMonsterList = activeMonsters;

            m.setSolidObjectManager(solidObjectManager);

            int speed = Math.max(1, Math.abs(m.getDx()));
            m.setDx(xPos < treasureCX ? speed : -speed);

            spawnQueue.add(m);
        }

    }

    private void checkStompCollisions() {
        if (!player.isFalling())
            return;
        Rectangle2D.Double pr = player.getBoundingRectangle();
        int feetY = (int) (pr.y + pr.height);
        for (Monster m : activeMonsters) {
            if (m.isDead() || !m.canBeStomped())
                continue;

            Rectangle2D.Double mr = m.getBoundingRectangle();
            int topY = (int) mr.y;
            boolean hOverlap = pr.x + pr.width > mr.x && pr.x < mr.x + mr.width;
            boolean stompZone = feetY >= topY && feetY <= topY + 40;
            if (hOverlap && stompZone) {
                m.takeDamage(STOMP_DAMAGE);
                player.bounce();
                soundManager.playClip("hit", false);
                break;
            }
        }
    }

    private void dropMonsterFromSky() {
        if (currentSpawnData.level() > 2 && random.nextInt(10) != 0)
            return;

        // Only slimes drop from the sky
        if (!waveManager.getUnlockedMonsters().contains(MonsterType.SPLIT_SLIME))
            return;

        int margin = 80;
        int spawnX = (int) (camera.x() + margin + random.nextInt(Math.max(1, W - margin * 2)));
        int spawnY = -120;

        Monster m = createMonster(MonsterType.SPLIT_SLIME, spawnX, spawnY);
        m.sharedMonsterList = activeMonsters;
        m.setSolidObjectManager(solidObjectManager);

        int treasureCX = (int) treasure.getBoundingRectangle().getCenterX();
        int speed = Math.max(1, Math.abs(m.getDx()));
        m.setDx(spawnX < treasureCX ? speed : -speed);

        activeMonsters.add(m);
    }

    // every monster in the game is made here so the mode always applies
    private Monster createMonster(MonsterType type, int xPos, int yPos) {
        Monster m = type.create(gameArea, xPos, yPos, player, treasure);
        m.applyDifficulty(mode.healthAt(currentWave), mode.damageAt(currentWave), mode.monsterSpeed);
        return m;
    }

    @Override
    public void keyPressed(KeyEvent e) {
        synchronized (gameLock) {
            handleKeyPressed(e);
        }
    }

    private void handleKeyPressed(KeyEvent e) {
        if (screen().keyPressed(e.getKeyCode()))
            return;

        switch (e.getKeyCode()) {
            case KeyEvent.VK_ESCAPE -> {
                if (state == GameState.PLAYING)
                    goTo(GameState.PAUSED);
                else if (state == GameState.PAUSED)
                    goTo(GameState.PLAYING);
            }
            case KeyEvent.VK_A -> {
                if (player != null)
                    player.setMovingLeft(true);
            }
            case KeyEvent.VK_D -> {
                if (player != null)
                    player.setMovingRight(true);
            }
            case KeyEvent.VK_SPACE -> {
                if (player != null && gameStarted)
                    player.jump();
            }
            case KeyEvent.VK_SHIFT -> {
                if (state == GameState.PLAYING && gameStarted && !transition.isRunning()) {
                    transition.start();
                }
            }
            case KeyEvent.VK_1, KeyEvent.VK_2, KeyEvent.VK_3, KeyEvent.VK_4, KeyEvent.VK_5,
                    KeyEvent.VK_6, KeyEvent.VK_7, KeyEvent.VK_8, KeyEvent.VK_9 ->
                setBulletType(BulletType.values()[e.getKeyCode() - KeyEvent.VK_1]);
        }
    }

    @Override
    public void keyReleased(KeyEvent e) {
        synchronized (gameLock) {
            handleKeyReleased(e);
        }
    }

    private void handleKeyReleased(KeyEvent e) {
        if (player == null)
            return;
        if (e.getKeyCode() == KeyEvent.VK_A)
            player.setMovingLeft(false);
        if (e.getKeyCode() == KeyEvent.VK_D)
            player.setMovingRight(false);
    }

    @Override
    public void keyTyped(KeyEvent e) {
        synchronized (gameLock) {
            char c = e.getKeyChar();
            if (!Character.isISOControl(c))
                screen().keyTyped(c);
        }
    }

    @Override
    public void mousePressed(MouseEvent e) {
        synchronized (gameLock) {
            requestFocusInWindow();
            screen().mousePressed(e.getX(), e.getY());
        }
    }

    @Override
    public void mouseClicked(MouseEvent e) {
    }

    @Override
    public void mouseReleased(MouseEvent e) {
        synchronized (gameLock) {
            screen().mouseReleased();
        }
    }

    @Override
    public void mouseEntered(MouseEvent e) {
    }

    @Override
    public void mouseExited(MouseEvent e) {
    }

    @Override
    public void mouseMoved(MouseEvent e) {
        synchronized (gameLock) {
            mouse.setLocation(e.getPoint());
        }
    }

    @Override
    public void mouseDragged(MouseEvent e) {
        synchronized (gameLock) {
            mouse.setLocation(e.getPoint());
            screen().mouseDragged(e.getX(), e.getY());
        }
    }
}

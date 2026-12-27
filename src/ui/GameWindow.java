package ui;

import entities.Player;
import entities.bullets.BulletType;
import game.GameSession;
import java.awt.*;
import java.awt.event.*;
import java.awt.image.BufferedImage;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.TimeUnit;
import javax.swing.*;
import save.HighScoreManager;
import save.SaveManager;
import ui.screens.*;
import util.SoundManager;
import world.BackgroundManager;
import world.Mode;
import world.WaveManager;
import world.WorldConfig;

public class GameWindow extends JFrame
        implements Game, Runnable, KeyListener, MouseListener, MouseMotionListener {

    private static final int W = WorldConfig.VIEW_W;
    private static final int H = WorldConfig.VIEW_H;
    private static final int FRAME_MS = 50;

    private volatile GameState state = GameState.MENU;

    private final Map<GameState, Screen> screens = new EnumMap<>(GameState.class);
    private final Backdrop backdrop = new Backdrop();
    private final Point mouse = new Point(-1, -1);

    private final JPanel gameArea;
    private final BufferedImage offscreen;
    private final Object gameLock = new Object(); // guards game state across threads

    private final SoundManager soundManager = SoundManager.getInstance();
    private final SaveManager saveManager = new SaveManager();
    private final HighScoreManager highScoreManager = new HighScoreManager();
    private boolean pendingWon; // remembers win/loss while the player is typing their name

    private GameSession session;
    private boolean gameStarted;

    private BackgroundManager surfaceBgManager;
    private final Camera camera = new Camera();
    private final Hud hudView = new Hud();
    private final WorldRenderer worldRenderer = new WorldRenderer();
    private final UndergroundTransition transition = new UndergroundTransition();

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

        offscreen = new BufferedImage(W, H, BufferedImage.TYPE_INT_RGB);
    }

    // kept out of the constructor so nothing can reach a half built window
    public void start() {
        newSession(Mode.MEDIUM);
        createScreens();

        addKeyListener(this);
        gameArea.addMouseListener(this);
        gameArea.addMouseMotionListener(this);

        setFocusable(true);
        setVisible(true);
        requestFocusInWindow();

        new Thread(this).start();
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
            while (!Thread.currentThread().isInterrupted()) {
                synchronized (gameLock) {
                    if (state == GameState.PLAYING)
                        gameUpdate();
                    gameRender();
                }
                TimeUnit.MILLISECONDS.sleep(FRAME_MS);
            }
        } catch (InterruptedException ignored) {
        }
    }

    // a fresh world, camera and background
    private void newSession(Mode mode) {
        session = new GameSession(mode, gameArea, hudView::showMessage);
        transition.reset();
        camera.reset(WorldConfig.WORLD_W / 2 - W / 2, session.player().getY());
        surfaceBgManager = new BackgroundManager(this);
    }

    private void play() {
        gameStarted = true;
        goTo(GameState.PLAYING);
    }

    @Override
    public void startMode(Mode mode) {
        newSession(mode);
        play();
        soundManager.playClip("background", true);
    }

    @Override
    public void continueSaved() {
        SaveManager.SaveData save = saveManager.load();
        if (save == null)
            return;
        newSession(save.mode());
        session.restore(save);
        play();
        soundManager.playClip("background", true);
    }

    // the wave in progress is not finished, so Continue starts it again
    @Override
    public void saveNow() {
        saveManager.save(session.snapshot(Math.max(0, session.wave() - 1)));
    }

    @Override
    public void nextLevel() {
        session.spawnWave();
        play();
    }

    @Override
    public void stopGame() {
        goTo(GameState.MENU);
        gameStarted = false;
        session.setUnderground(false);
        transition.reset();
        soundManager.stopClip("background");
    }

    @Override
    public void shootBullet(int screenX, int screenY) {
        if (gameStarted)
            session.shoot((int) (screenX + camera.x()), screenY);
    }

    private void tickTransition() {
        if (transition.tick())
            session.setUnderground(!session.isUnderground());
    }

    public void gameUpdate() {
        if (session.isLost()) {
            endGame(false);
            return;
        }
        tickTransition();
        session.movePlayer();
        camera.follow(session.player(), surfaceBgManager);

        switch (session.update(camera.x(), !transition.isRunning())) {
            case WAVE_CLEARED -> finishWave();
            case WON -> endGame(true);
            case RUNNING -> {
            }
        }
    }

    // autosaves, then moves on to the next wave or the level complete screen
    private void finishWave() {
        int wave = session.wave();
        if (wave > 0) {
            saveManager.save(session.snapshot(wave));
            hudView.showMessage("Progress saved", new Color(150, 220, 255));
        }
        if (wave > 0 && wave % WaveManager.WAVES_PER_LEVEL == 0) {
            goTo(GameState.LEVEL_COMPLETE);
            gameStarted = false;
        } else {
            session.spawnWave();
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
        if (session.isUnderground())
            worldRenderer.drawUnderground(g, scene(), camera.x(), session.supplies().packRespawnSeconds());
        else
            worldRenderer.drawSurface(g, scene(), surfaceBgManager, camera.x());
        backdrop.captureGame(offscreen);
        hudView.draw(g, hudInfo());
        transition.draw(g);
    }

    @Override
    public void drawStillWorld(Graphics2D g) {
        worldRenderer.drawWithoutBackground(g, scene(), camera.x(), !session.isUnderground());
    }

    private WorldRenderer.Scene scene() {
        return new WorldRenderer.Scene(session.player(), session.treasure(), session.monsters(),
                session.bullets(), session.portals(), session.supplies().healthPacks(),
                session.supplies().damagePacks(), session.solidObjects());
    }

    private Hud.Info hudInfo() {
        boolean underground = session.isUnderground();
        return new Hud.Info(session.wave(), session.level(), session.score(), session.supplies().coins(),
                session.player().getDamageMultiplier(), session.player().getCurrentBulletType(),
                session.lockedPick(), underground, underground && !transition.isRunning());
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
        return session.unlockedBullets();
    }

    @Override
    public int score() {
        return session.score();
    }

    @Override
    public int wave() {
        return session.wave();
    }

    @Override
    public int coins() {
        return session.supplies().coins();
    }

    @Override
    public int completedLevel() {
        return session.level();
    }

    private void endGame(boolean won) {
        gameStarted = false;
        soundManager.stopClip("background");

        if (highScoreManager.qualifies(session.score())) {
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
        highScoreManager.addScore(name, session.score());
        goTo(pendingWon ? GameState.WIN : GameState.GAME_OVER);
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

        Player player = session.player();
        switch (e.getKeyCode()) {
            case KeyEvent.VK_ESCAPE -> {
                if (state == GameState.PLAYING)
                    goTo(GameState.PAUSED);
                else if (state == GameState.PAUSED)
                    goTo(GameState.PLAYING);
            }
            case KeyEvent.VK_A -> player.setMovingLeft(true);
            case KeyEvent.VK_D -> player.setMovingRight(true);
            case KeyEvent.VK_SPACE -> {
                if (gameStarted)
                    player.jump();
            }
            case KeyEvent.VK_SHIFT -> {
                if (state == GameState.PLAYING && gameStarted && !transition.isRunning()) {
                    transition.start();
                }
            }
            case KeyEvent.VK_1, KeyEvent.VK_2, KeyEvent.VK_3, KeyEvent.VK_4, KeyEvent.VK_5,
                    KeyEvent.VK_6, KeyEvent.VK_7, KeyEvent.VK_8, KeyEvent.VK_9 ->
                session.selectBullet(BulletType.values()[e.getKeyCode() - KeyEvent.VK_1]);
        }
    }

    @Override
    public void keyReleased(KeyEvent e) {
        synchronized (gameLock) {
            handleKeyReleased(e);
        }
    }

    private void handleKeyReleased(KeyEvent e) {
        if (e.getKeyCode() == KeyEvent.VK_A)
            session.player().setMovingLeft(false);
        if (e.getKeyCode() == KeyEvent.VK_D)
            session.player().setMovingRight(false);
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

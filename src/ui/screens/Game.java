package ui.screens;

import entities.bullets.BulletType;
import java.awt.Graphics2D;
import java.util.List;
import save.HighScoreManager;
import save.SaveManager;
import world.Mode;

// What the screens are allowed to ask of the game
public interface Game {

    void goTo(GameState next);

    void startMode(Mode mode);

    void continueSaved();

    void nextLevel();

    void stopGame();

    void saveNow();

    void submitName(String name);

    void shootBullet(int x, int y);

    // the live world with its HUD
    void drawGame(Graphics2D g);

    // the world frozen behind the level complete screen
    void drawStillWorld(Graphics2D g);

    SaveManager.SaveData savedGame();

    List<HighScoreManager.ScoreEntry> highScores();

    List<BulletType> unlockedBullets();

    int score();

    int wave();

    int coins();

    int completedLevel();
}

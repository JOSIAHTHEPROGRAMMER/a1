package ui.screens;

import static ui.screens.TextPainter.drawCentred;
import static ui.screens.TextPainter.pixel;

import java.awt.*;
import save.SaveManager;
import util.ImageManager;
import world.WaveManager;
import world.WorldConfig;

public class MenuScreen extends Screen {

    private static final int W = WorldConfig.VIEW_W;
    private static final int H = WorldConfig.VIEW_H;

    private final Game game;
    private final Button resume, start, exit, ranks, settings;

    public MenuScreen(Game game) {
        this.game = game;
        resume = add(new Button(new Rectangle(412, 172, 136, 54), "continue", "Continue", Button.BLUE,
                game::continueSaved));
        start = add(new Button(new Rectangle(412, 236, 136, 54), "start", "Start Game", Button.GREEN,
                () -> game.goTo(GameState.MODE_SELECT)));
        exit = add(new Button(new Rectangle(412, 302, 136, 54), "exit", "Exit", Button.RED,
                () -> System.exit(0)));
        ranks = add(new Button(new Rectangle(412, 368, 136, 54), "rank", "Ranks", Button.GOLD,
                () -> game.goTo(GameState.LEADERBOARD)));
        settings = add(new Button(new Rectangle(412, 434, 136, 54), "settings", "Settings", Button.GREY,
                () -> game.goTo(GameState.SETTINGS)));
    }

    @Override
    public void draw(Graphics2D g, Point mouse) {
        drawArt(g);

        g.setFont(pixel(40));
        g.setColor(new Color(255, 220, 0));
        drawCentred(g, "The Last Stand", 90);

        SaveManager.SaveData save = game.savedGame();
        if (save != null) {
            drawSaveInfo(g, save);
            resume.draw(g, mouse);
        }

        start.draw(g, mouse);
        exit.draw(g, mouse);
        ranks.draw(g, mouse);
        settings.draw(g, mouse);
    }

    private void drawArt(Graphics2D g) {
        // Background is now image-based; falls back to the old gradient look
        // if the art asset hasn't been dropped into images/ui/ yet.
        Image menuBg = ImageManager.loadImage("images/surface/Battleground3.png");

        if (menuBg != null) {

            g.drawImage(menuBg, 0, 0, W, H, null);

            // slight darkening so text/buttons stay readable over any artwork
            g.setColor(new Color(0, 0, 0, 90));
            g.fillRect(0, 0, W, H);
        } else {
            g.setColor(new Color(15, 15, 45));
            g.fillRect(0, 0, W, H);
            g.setColor(new Color(25, 55, 110));
            g.fillRect(0, H - 140, W, 140);
            g.setColor(new Color(100, 70, 40));
            g.fillRect(0, H - 85, W, 85);
        }
    }

    private void drawSaveInfo(Graphics2D g, SaveManager.SaveData save) {
        g.setFont(pixel(16));
        int nextWave = save.wave() + 1;
        int level = WaveManager.levelOf(nextWave);
        String info = "Saved: Wave " + nextWave + "  |  Score " + save.score() + "  |  Level " + level;
        int infoW = g.getFontMetrics().stringWidth(info) + 28;
        g.setColor(new Color(20, 14, 8, 215));
        g.fillRoundRect((W - infoW) / 2, 134, infoW, 30, 10, 10);
        g.setColor(new Color(255, 236, 170));
        drawCentred(g, info, 157);
    }
}

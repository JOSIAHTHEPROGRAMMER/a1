package ui.screens;

import static ui.screens.TextPainter.drawCentred;
import static ui.screens.TextPainter.pixel;

import entities.bullets.BulletType;
import java.awt.*;
import world.WaveManager;
import world.WorldConfig;

public class LevelCompleteScreen extends Screen {

    private static final int BULLETS_PER_LINE = 5;

    private final Game game;
    private final Button next, menu;

    public LevelCompleteScreen(Game game) {
        this.game = game;
        next = add(new Button(new Rectangle(292, 310, 136, 54), "continue", "Continue", Button.GREEN,
                game::nextLevel));
        menu = add(new Button(new Rectangle(532, 310, 136, 54), "menu", "Main Menu", Button.BLUE,
                game::stopGame));
    }

    @Override
    public void draw(Graphics2D g, Point mouse) {
        game.drawStillWorld(g);
        g.setColor(new Color(0, 0, 0, 200));
        g.fillRect(0, 0, WorldConfig.VIEW_W, WorldConfig.VIEW_H);
        g.setFont(pixel(32));
        g.setColor(new Color(255, 215, 0));
        drawCentred(g, "LEVEL " + game.completedLevel() + " COMPLETE!", 117);
        g.setFont(pixel(16));
        g.setColor(Color.WHITE);
        drawCentred(g,
                "Waves: " + game.wave() + "   |   Score: " + game.score() + "   |   Coins: " + game.coins(), 167);

        g.setColor(new Color(100, 220, 255));
        drawCentred(g, "Bullets unlocked:", 207);
        drawBulletList(g, 232);

        g.setColor(new Color(180, 180, 180));
        drawCentred(g, "Next: Level " + (game.completedLevel() + 1)
                + "  (Waves " + (game.wave() + 1) + "-" + (game.wave() + WaveManager.WAVES_PER_LEVEL) + ")", 286);

        next.draw(g, mouse);
        menu.draw(g, mouse);
    }

    private void drawBulletList(Graphics2D g, int lineY) {
        g.setFont(pixel(12));
        StringBuilder line = new StringBuilder();
        int onLine = 0;
        for (BulletType type : game.unlockedBullets()) {
            if (onLine == BULLETS_PER_LINE) {
                drawCentred(g, line.toString(), lineY);
                line.setLength(0);
                lineY += 20;
                onLine = 0;
            }
            if (onLine > 0)
                line.append("  |  ");
            line.append(type.name());
            onLine++;
        }
        drawCentred(g, line.toString(), lineY);
    }
}

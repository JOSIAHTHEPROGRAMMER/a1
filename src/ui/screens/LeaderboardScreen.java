package ui.screens;

import static ui.screens.TextPainter.drawCentred;
import static ui.screens.TextPainter.pixel;

import java.awt.*;
import java.util.List;
import save.HighScoreManager;
import world.WorldConfig;

public class LeaderboardScreen extends Screen {

    private final Game game;
    private final Backdrop backdrop;
    private final Button back;
    private GameState returnTo = GameState.MENU; // where Back takes you

    public LeaderboardScreen(Game game, Backdrop backdrop) {
        this.game = game;
        this.backdrop = backdrop;
        back = add(new Button(new Rectangle(430, 455, 100, 74), "back", "Back", Button.BLUE,
                () -> game.goTo(returnTo)));
    }

    @Override
    public void onEnter(GameState from) {
        returnTo = from;
    }

    @Override
    public void draw(Graphics2D g, Point mouse) {
        Color tint = new Color(10, 10, 30, 165);
        if (returnTo == GameState.MENU)
            backdrop.drawMenu(g, tint);
        else
            backdrop.drawGame(g, tint);

        g.setFont(pixel(24));
        g.setColor(new Color(255, 220, 0));
        drawCentred(g, "Top 10", 70);

        drawEntries(g, game.highScores());
        back.draw(g, mouse);
    }

    private void drawEntries(Graphics2D g, List<HighScoreManager.ScoreEntry> entries) {
        g.setFont(pixel(16));
        if (entries.isEmpty()) {
            g.setColor(new Color(180, 180, 180));
            drawCentred(g, "No scores yet. Be the first!", 200);
            return;
        }
        int centre = WorldConfig.VIEW_W / 2;
        int rowY = 120;
        for (int i = 0; i < entries.size(); i++) {
            HighScoreManager.ScoreEntry entry = entries.get(i);
            g.setColor(i == 0 ? new Color(255, 220, 0) : Color.WHITE);
            g.drawString((i + 1) + ".  " + entry.name, centre - 260, rowY);
            g.drawString(String.valueOf(entry.score), centre + 80, rowY);
            g.drawString(entry.getFormattedDate(), centre + 160, rowY);
            rowY += 32;
        }
    }
}

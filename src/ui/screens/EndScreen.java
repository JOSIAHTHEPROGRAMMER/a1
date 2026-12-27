package ui.screens;

import static ui.screens.TextPainter.drawCentred;
import static ui.screens.TextPainter.pixel;

import java.awt.*;

// Shown for both a win and a loss
public class EndScreen extends Screen {

    private final Game game;
    private final Backdrop backdrop;
    private final boolean won;
    private final Button[] buttons;

    public EndScreen(Game game, Backdrop backdrop, boolean won) {
        this.game = game;
        this.backdrop = backdrop;
        this.won = won;
        buttons = new Button[] {
                add(new Button(new Rectangle(412, 270, 136, 54), "menu", "Main Menu", Button.BLUE,
                        () -> game.goTo(GameState.MENU))),
                add(new Button(new Rectangle(412, 340, 136, 54), "exit", "Exit", Button.RED,
                        () -> System.exit(0))),
                add(new Button(new Rectangle(412, 410, 136, 54), "rank", "Ranks", Button.GOLD,
                        () -> game.goTo(GameState.LEADERBOARD)))
        };
    }

    @Override
    public void draw(Graphics2D g, Point mouse) {
        backdrop.drawGame(g, won ? new Color(5, 25, 5, 175) : new Color(25, 5, 5, 175));
        g.setFont(pixel(40));
        g.setColor(won ? new Color(50, 230, 50) : new Color(230, 50, 50));
        drawCentred(g, won ? "YOU WIN!" : "GAME OVER", 151);
        g.setFont(pixel(16));
        g.setColor(Color.WHITE);
        drawCentred(g, "Final Score: " + game.score() + "   |   Wave: " + game.wave(), 209);
        for (Button button : buttons)
            button.draw(g, mouse);
    }
}

package ui.screens;

import static ui.screens.TextPainter.drawCentred;
import static ui.screens.TextPainter.pixel;

import java.awt.*;
import world.Mode;

public class ModeSelectScreen extends Screen {

    private final Backdrop backdrop;
    private final Button[] buttons;

    public ModeSelectScreen(Game game, Backdrop backdrop) {
        this.backdrop = backdrop;
        buttons = new Button[] {
                modeButton(game, Mode.EASY, 170, "easy", "Easy"),
                modeButton(game, Mode.MEDIUM, 240, "medium", "Medium"),
                modeButton(game, Mode.HARD, 310, "hard", "Hard"),
                modeButton(game, Mode.ENDLESS, 380, "endless", "Endless"),
                add(new Button(new Rectangle(430, 455, 100, 74), "back", "Back", Button.BLUE,
                        () -> game.goTo(GameState.MENU)))
        };
    }

    private Button modeButton(Game game, Mode mode, int y, String image, String label) {
        return add(new Button(new Rectangle(412, y, 136, 54), image, label, Button.BLUE,
                () -> game.startMode(mode)));
    }

    @Override
    public void draw(Graphics2D g, Point mouse) {
        backdrop.drawMenu(g, new Color(15, 15, 35, 165));
        g.setFont(pixel(32));
        g.setColor(new Color(255, 220, 0));
        drawCentred(g, "Choose Mode", 110);
        for (Button button : buttons)
            button.draw(g, mouse);
    }
}

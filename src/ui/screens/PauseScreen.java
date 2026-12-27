package ui.screens;

import static ui.screens.TextPainter.drawCentred;
import static ui.screens.TextPainter.pixel;

import java.awt.*;
import world.WorldConfig;

public class PauseScreen extends Screen {

    private final Game game;
    private final Button[] buttons;
    private boolean saved;

    public PauseScreen(Game game) {
        this.game = game;
        buttons = new Button[] {
                add(new Button(new Rectangle(412, 190, 136, 54), "resume", "Resume", Button.GREEN,
                        () -> game.goTo(GameState.PLAYING))),
                add(new Button(new Rectangle(412, 255, 136, 54), "save", "Save", Button.GOLD, this::save)),
                add(new Button(new Rectangle(412, 320, 136, 54), "settings", "Settings", Button.GREY,
                        () -> game.goTo(GameState.SETTINGS))),
                add(new Button(new Rectangle(412, 385, 136, 54), "menu", "Main Menu", Button.BLUE,
                        game::stopGame)),
                add(new Button(new Rectangle(412, 450, 136, 54), "exit", "Exit", Button.RED,
                        () -> System.exit(0)))
        };
    }

    @Override
    public void onEnter(GameState from) {
        saved = false;
    }

    private void save() {
        game.saveNow();
        saved = true;
    }

    @Override
    public void draw(Graphics2D g, Point mouse) {
        game.drawGame(g);
        g.setColor(new Color(0, 0, 0, 180));
        g.fillRect(0, 0, WorldConfig.VIEW_W, WorldConfig.VIEW_H);
        g.setFont(pixel(32));
        g.setColor(Color.WHITE);
        drawCentred(g, "PAUSED", 160);
        for (Button button : buttons)
            button.draw(g, mouse);
        if (saved) {
            g.setFont(pixel(12));
            g.setColor(new Color(150, 220, 255));
            drawCentred(g, "Saved. Continue will restart this wave", 95);
        }
    }
}

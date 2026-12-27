package ui.screens;

import static ui.screens.TextPainter.drawCentred;
import static ui.screens.TextPainter.pixel;

import java.awt.*;
import java.awt.event.KeyEvent;
import world.WorldConfig;

public class NameEntryScreen extends Screen {

    private static final int MAX_LENGTH = 12;
    private static final String ALLOWED_SYMBOLS = " _.'";

    private final Game game;
    private final Backdrop backdrop;
    private final StringBuilder input = new StringBuilder();
    private final Button submit;

    public NameEntryScreen(Game game, Backdrop backdrop) {
        this.game = game;
        this.backdrop = backdrop;
        submit = add(new Button(new Rectangle(412, 300, 136, 54), "submit", "Submit", Button.GREEN, this::submit));
    }

    @Override
    public void onEnter(GameState from) {
        input.setLength(0);
    }

    @Override
    public boolean keyPressed(int code) {
        if (code == KeyEvent.VK_BACK_SPACE) {
            if (input.length() > 0)
                input.deleteCharAt(input.length() - 1);
            return true;
        }
        if (code == KeyEvent.VK_ENTER) {
            submit();
            return true;
        }
        return false;
    }

    @Override
    public void keyTyped(char c) {
        boolean allowed = Character.isLetterOrDigit(c) || ALLOWED_SYMBOLS.indexOf(c) >= 0;
        if (allowed && input.length() < MAX_LENGTH)
            input.append(c);
    }

    private void submit() {
        game.submitName(input.toString());
    }

    @Override
    public void draw(Graphics2D g, Point mouse) {
        backdrop.drawGame(g, new Color(20, 20, 10, 175));

        g.setFont(pixel(24));
        g.setColor(new Color(255, 220, 0));
        drawCentred(g, "New High Score!", 130);

        g.setFont(pixel(16));
        g.setColor(Color.WHITE);
        drawCentred(g, "Score: " + game.score(), 170);

        drawInputBox(g);

        g.setFont(pixel(12));
        g.setColor(new Color(180, 180, 180));
        drawCentred(g, "Type your name, then press Enter or click Submit", 280);

        submit.draw(g, mouse);
    }

    // The box shows whatever has been typed so far, with a blinking cursor so
    // it's obvious the game is listening for keystrokes.
    private void drawInputBox(Graphics2D g) {
        int boxW = 300, boxH = 45;
        int boxX = (WorldConfig.VIEW_W - boxW) / 2, boxY = 210;
        g.setColor(new Color(255, 255, 255, 30));
        g.fillRoundRect(boxX, boxY, boxW, boxH, 10, 10);
        g.setColor(Color.WHITE);
        g.drawRoundRect(boxX, boxY, boxW, boxH, 10, 10);

        boolean cursorOn = (System.currentTimeMillis() / 500) % 2 == 0;
        g.setFont(pixel(16));
        FontMetrics fm = g.getFontMetrics();
        g.drawString(input + (cursorOn ? "|" : ""), boxX + 14,
                boxY + (boxH + fm.getAscent() - fm.getDescent()) / 2);
    }
}

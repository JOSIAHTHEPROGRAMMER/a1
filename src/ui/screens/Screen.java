package ui.screens;

import java.awt.Graphics2D;
import java.awt.Point;
import java.util.ArrayList;
import java.util.List;

// One screen of the game. The window draws and feeds input to one at a time,
// each screen overrides only the input it cares about.
public abstract class Screen {

    private final List<Button> buttons = new ArrayList<>();

    protected Button add(Button button) {
        buttons.add(button);
        return button;
    }

    public abstract void draw(Graphics2D g, Point mouse);

    public void mousePressed(int x, int y) {
        for (Button button : buttons) {
            if (button.contains(x, y)) {
                button.press();
                return;
            }
        }
    }

    public void mouseDragged(int x, int y) {
    }

    public void mouseReleased() {
    }

    // true when the key was used up here
    public boolean keyPressed(int code) {
        return false;
    }

    public void keyTyped(char c) {
    }

    // called when the game switches to this screen
    public void onEnter(GameState from) {
    }
}

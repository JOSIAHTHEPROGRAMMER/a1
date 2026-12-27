package ui.screens;

import java.awt.Graphics2D;
import java.awt.Point;

// Holding the mouse down and dragging keeps firing
public class PlayingScreen extends Screen {

    private final Game game;

    public PlayingScreen(Game game) {
        this.game = game;
    }

    @Override
    public void draw(Graphics2D g, Point mouse) {
        game.drawGame(g);
    }

    @Override
    public void mousePressed(int x, int y) {
        game.shootBullet(x, y);
    }

    @Override
    public void mouseDragged(int x, int y) {
        game.shootBullet(x, y);
    }
}

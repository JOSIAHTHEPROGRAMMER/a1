package ui.screens;

import java.awt.*;
import java.awt.image.BufferedImage;
import world.WorldConfig;

// Keeps snapshots of the menu and the world to use as frosted backgrounds
public class Backdrop {

    private static final int W = WorldConfig.VIEW_W;
    private static final int H = WorldConfig.VIEW_H;

    private BufferedImage gameFrame;
    private BufferedImage menuFrame;

    public void captureGame(BufferedImage frame) {
        gameFrame = copy(frame, gameFrame);
    }

    public void captureMenu(BufferedImage frame) {
        menuFrame = copy(frame, menuFrame);
    }

    void drawGame(Graphics2D g, Color tint) {
        drawFrosted(g, gameFrame, tint);
    }

    void drawMenu(Graphics2D g, Color tint) {
        drawFrosted(g, menuFrame, tint);
    }

    private static BufferedImage copy(BufferedImage source, BufferedImage target) {
        if (target == null)
            target = new BufferedImage(W, H, BufferedImage.TYPE_INT_RGB);
        Graphics2D g = target.createGraphics();
        g.drawImage(source, 0, 0, null);
        g.dispose();
        return target;
    }

    // Cheap "frosted glass" effect: shrink the source way down then stretch it
    // back up, which blurs it, then lay a tint over the top for readability.
    private static void drawFrosted(Graphics2D g, BufferedImage source, Color tint) {
        if (source != null) {
            int smallW = Math.max(1, W / 26);
            int smallH = Math.max(1, H / 26);
            BufferedImage small = new BufferedImage(smallW, smallH, BufferedImage.TYPE_INT_RGB);
            Graphics2D sg = small.createGraphics();
            sg.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
            sg.drawImage(source, 0, 0, smallW, smallH, null);
            sg.dispose();

            g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
            g.drawImage(small, 0, 0, W, H, null);
        } else {
            g.setColor(Color.BLACK);
            g.fillRect(0, 0, W, H);
        }
        g.setColor(tint);
        g.fillRect(0, 0, W, H);
    }
}

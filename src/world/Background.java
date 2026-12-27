package world;

import java.awt.Graphics2D;
import java.awt.Image;
import javax.swing.JFrame;
import util.ImageManager;

// A scrolling layer, drawn twice side by side so it never runs out
public class Background {
    private final Image bgImage;
    private final int drawW;
    private final int drawH;

    private float backgroundX;
    private float backgroundX2;
    private final float bgDX;
    private float bgOffsetY = 0;

    public Background(JFrame window, String imageFile, float bgDX) {

        this.bgImage = ImageManager.loadImage(imageFile);

        drawH = window.getSize().height;
        drawW = (int) (drawH * (1920.0 / 1080.0));

        this.bgDX = bgDX;

        // initialize side by side from the start
        backgroundX = 0;
        backgroundX2 = drawW;
    }

    public void move(float delta) {

        backgroundX -= delta * bgDX;
        backgroundX2 -= delta * bgDX;

        // Keep wrapping
        if (backgroundX + drawW <= 0) {
            backgroundX = backgroundX2 + drawW;
        }

        if (backgroundX2 + drawW <= 0) {
            backgroundX2 = backgroundX + drawW;
        }

        if (backgroundX >= drawW) {
            backgroundX = backgroundX2 - drawW;
        }

        if (backgroundX2 >= drawW) {
            backgroundX2 = backgroundX - drawW;
        }
    }

    public void draw(Graphics2D g2) {
        g2.drawImage(bgImage, (int) backgroundX, (int) bgOffsetY, drawW, drawH, null);
        g2.drawImage(bgImage, (int) backgroundX2, (int) bgOffsetY, drawW, drawH, null);
    }

    public void moveUp(float amount) {
        bgOffsetY -= amount;
    }

    public void moveDown(float amount) {
        bgOffsetY += amount;
    }
}

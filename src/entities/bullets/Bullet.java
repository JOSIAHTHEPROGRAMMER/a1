package entities.bullets;

import entities.monsters.Monster;
import java.awt.Graphics2D;
import java.awt.geom.Rectangle2D;
import java.util.List;
import javax.swing.JPanel;
import world.WorldConfig;

// Base class for bullets
public abstract class Bullet {

    protected JPanel panel;
    protected double x, y; // double for smooth diagonal movement
    protected int width, height;
    protected double vx, vy; // velocity set by launch()
    protected boolean active;
    protected int damage;
    private double prevX, prevY;

    public Bullet(JPanel panel, int xPos, int yPos) {
        this.panel = panel;
        this.x = xPos;
        this.y = yPos;
        this.active = true;
        this.width = 5;
        this.height = 5;
    }

    public abstract void draw(Graphics2D g2);

    public abstract void onHit(Monster target, List<Monster> allMonsters);

    public abstract double getSpeed();

    public void move() {
        prevX = x;
        prevY = y;

        x += vx;
        y += vy;

        if (x + width < 0
                || x > WorldConfig.WORLD_W
                || y + height < 0
                || y > panel.getHeight()) {
            active = false;
        }
    }

    public boolean bypassesShield() {
        return false;
    }

    public boolean isPiercing() {
        return false;
    }

    // false once a bullet has done its job but is still on screen
    public boolean canHit() {
        return true;
    }

    public boolean isRemovedOnHit() {
        return !isPiercing();
    }

    // anything that keeps running after the hit
    public void tickEffects() {
    }

    public void drawEffects(Graphics2D g2) {
    }

    public boolean isFinished() {
        return false;
    }

    // dirX and dirY must be a unit vector
    public void launch(double dirX, double dirY, float damageMultiplier) {
        damage = Math.max(1, Math.round(damage * damageMultiplier));
        vx = dirX * getSpeed();
        vy = dirY * getSpeed();
    }

    // area covered this tick, so fast bullets cannot skip past a target
    public Rectangle2D.Double getSweptArea() {
        return new Rectangle2D.Double(
                Math.min(prevX, x),
                Math.min(prevY, y),
                width + Math.abs(vx),
                height + Math.abs(vy));
    }

    public boolean isActive() {
        return active;
    }

    public void deactivate() {
        active = false;
    }

    public Rectangle2D.Double getBoundingRectangle() {
        return new Rectangle2D.Double(x, y, width, height);
    }
}

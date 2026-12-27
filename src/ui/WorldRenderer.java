package ui;

import static ui.screens.TextPainter.drawShadowed;
import static ui.screens.TextPainter.hud;

import entities.DamagePack;
import entities.HealthPack;
import entities.Player;
import entities.Portal;
import entities.Treasure;
import entities.bullets.Bullet;
import entities.monsters.Monster;
import java.awt.Color;
import java.awt.FontMetrics;
import java.awt.Graphics2D;
import java.awt.Image;
import java.util.ArrayList;
import java.util.List;
import util.ImageManager;
import world.BackgroundManager;
import world.SolidObjectManager;
import world.WorldConfig;

// Draws the game world, above and below ground
final class WorldRenderer {

    // everything in the world that can be drawn
    record Scene(Player player, Treasure treasure, List<Monster> monsters, List<Bullet> bullets,
            List<Portal> portals, List<HealthPack> healthPacks, List<DamagePack> damagePacks,
            SolidObjectManager platforms) {
    }

    private static final int W = WorldConfig.VIEW_W;
    private static final int H = WorldConfig.VIEW_H;

    private final Image grassRoad = ImageManager.loadImage("images/surface/grass&road.png");
    private final Image treeFace = ImageManager.loadImage("images/surface/tree_face.png");

    void drawSurface(Graphics2D g, Scene scene, BackgroundManager background, double camX) {
        // Draw parallax in screen space BEFORE camera offset
        background.draw(g);
        drawWithoutBackground(g, scene, camX, true);
    }

    void drawWithoutBackground(Graphics2D g, Scene scene, double camX, boolean platforms) {
        g.translate(-(int) camX, 0);
        drawSurfaceContent(g, scene, platforms);
        g.translate((int) camX, 0);
    }

    // respawnSeconds is 0 when there is no countdown to show
    void drawUnderground(Graphics2D g, Scene scene, double camX, int respawnSeconds) {
        g.translate(-(int) camX, 0);
        drawUndergroundContent(g, scene, (int) camX, respawnSeconds);
        g.translate((int) camX, 0);
    }

    private void drawSurfaceContent(Graphics2D g, Scene scene, boolean platforms) {
        // tile grass&road and tree_face across world in world space
        int imgW = WorldConfig.VIEW_H * 1920 / 1080; // same width Background uses
        int imgH = WorldConfig.VIEW_H;

        for (int tx = 0; tx < WorldConfig.WORLD_W; tx += imgW) {
            g.drawImage(grassRoad, tx, 0, imgW, imgH, null);
            g.drawImage(treeFace, tx, 0, imgW, imgH, null);
        }

        for (Portal p : scene.portals()) {
            p.draw(g);
            p.update();
        }

        scene.treasure().draw(g);
        if (platforms)
            scene.platforms().draw(g);
        scene.player().draw(g);
        for (Monster m : new ArrayList<>(scene.monsters()))
            m.draw(g);
        for (Bullet b : new ArrayList<>(scene.bullets()))
            b.draw(g);
        for (Bullet b : new ArrayList<>(scene.bullets()))
            b.drawEffects(g);
    }

    private void drawUndergroundContent(Graphics2D g, Scene scene, int camX, int respawnSeconds) {
        int WW = WorldConfig.WORLD_W;
        int FY = WorldConfig.FLOOR_Y;

        g.setColor(new Color(18, 12, 8));
        g.fillRect(0, 0, WW, H);

        g.setColor(new Color(48, 34, 18));
        g.fillRect(0, 0, WW, 58);

        g.setColor(new Color(38, 26, 12));
        for (int bx = 30; bx < WW; bx += 80) {
            int bh = 22 + (bx * 37 % 36);
            int[] px = { bx - 13, bx, bx + 13 };
            int[] py = { 0, bh, 0 };
            g.fillPolygon(px, py, 3);
        }

        g.setColor(new Color(35, 24, 12));
        g.fillRect(0, 58, WW, FY - 58);

        g.setColor(new Color(55, 38, 18));
        for (int bx = 150; bx < WW; bx += 240) {
            g.fillRect(bx, 60, 3, FY - 60);
        }

        long now = System.currentTimeMillis();
        for (int bx = 100; bx < WW; bx += 180) {
            int gy = 80 + (bx * 53 % 200);
            float gAlpha = (float) (0.5 + 0.5 * Math.sin(now * 0.003 + bx * 0.05));
            g.setColor(new Color(80, 160, 255, (int) (gAlpha * 180)));
            g.fillOval(bx - 3, gy - 3, 6, 6);
            g.setColor(new Color(180, 220, 255, (int) (gAlpha * 120)));
            g.fillOval(bx - 1, gy - 1, 2, 2);
        }

        g.setColor(new Color(68, 48, 24));
        g.fillRect(0, FY, WW, H - FY);
        g.setColor(new Color(88, 64, 30));
        g.fillRect(0, FY, WW, 7);
        g.setColor(new Color(52, 36, 16));
        for (int bx = 60; bx < WW; bx += 190) {
            g.fillOval(bx, FY + 8, 32 + (bx * 7 % 20), 10 + (bx * 3 % 6));
        }

        for (int tx = 140; tx < WW; tx += 280) {
            drawTorch(g, tx, FY - 60);
        }

        for (HealthPack hp : new ArrayList<>(scene.healthPacks()))
            hp.draw(g);
        for (DamagePack dp : new ArrayList<>(scene.damagePacks()))
            dp.draw(g);

        scene.player().draw(g);

        if (respawnSeconds > 0) {
            g.setFont(hud(18));
            g.setColor(new Color(255, 180, 100));
            String msg = "Health packs respawning in " + respawnSeconds + "s";
            FontMetrics fm = g.getFontMetrics();
            drawShadowed(g, msg, camX + (W - fm.stringWidth(msg)) / 2, H - 86);
        }
    }

    private void drawTorch(Graphics2D g, int cx, int baseY) {
        long now = System.currentTimeMillis();
        double flicker = Math.sin(now * 0.013 + cx * 0.009) * 0.28 + 0.72;

        g.setColor(new Color(110, 72, 30));
        g.fillRect(cx - 4, baseY, 8, 24);

        int glowR = (int) (50 * flicker);
        for (int r = glowR; r >= 6; r -= 6) {
            float a = 0.04f * (glowR - r + 6);
            g.setColor(new Color(1f, 0.55f, 0f, Math.min(1f, a)));
            g.fillOval(cx - r, baseY - r, r * 2, r * 2);
        }

        int fw = (int) (14 * flicker);
        int fh = (int) (22 * flicker);
        g.setColor(new Color(255, 110, 0, 220));
        g.fillOval(cx - fw / 2, baseY - fh, fw, fh);

        g.setColor(new Color(255, 230, 30, 230));
        g.fillOval(cx - fw / 4, baseY - fh + 4, fw / 2, fh * 3 / 4);

        g.setColor(new Color(255, 255, 190, 200));
        g.fillOval(cx - 2, baseY - fh - 2, 4, 6);
    }
}

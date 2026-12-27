package ui;

import static ui.screens.TextPainter.drawShadowed;
import static ui.screens.TextPainter.hud;

import entities.bullets.BulletType;
import java.awt.Color;
import java.awt.FontMetrics;
import java.awt.Graphics2D;
import java.util.ArrayList;
import java.util.List;
import world.WorldConfig;

// The top bar and the short messages along the bottom of the screen
final class Hud {

    // lockedPick is set after choosing a bullet that is not unlocked yet
    record Info(int wave, int level, int score, int coins, float damageMultiplier,
            BulletType bullet, BulletType lockedPick, boolean underground, boolean showHints) {
    }

    private static final int W = WorldConfig.VIEW_W;
    private static final int H = WorldConfig.VIEW_H;
    private static final int MESSAGE_MS = 2400;

    private String message = "";
    private Color messageColor = Color.WHITE;
    private long messageExpiry = 0;

    void showMessage(String text, Color color) {
        message = text;
        messageColor = color;
        messageExpiry = System.currentTimeMillis() + MESSAGE_MS;
    }

    void draw(Graphics2D g, Info info) {
        drawTopBar(g, info);

        if (System.currentTimeMillis() < messageExpiry && !message.isEmpty()) {
            g.setFont(hud(18));
            g.setColor(messageColor);
            drawAtCentre(g, message, H - 10);
        }

        if (info.showHints()) {
            g.setFont(hud(18));
            g.setColor(new Color(255, 230, 160));
            drawAtCentre(g, "Walk over Health Packs to heal Treasure", H - 58);
            drawAtCentre(g, "Walk over Damage Packs to buy buffs", H - 35);
        }
    }

    private void drawAtCentre(Graphics2D g, String text, int y) {
        FontMetrics fm = g.getFontMetrics();
        drawShadowed(g, text, (W - fm.stringWidth(text)) / 2, y);
    }

    // One-row header: measures each item and spaces them evenly across the screen
    private void drawTopBar(Graphics2D g, Info info) {
        g.setColor(new Color(0, 0, 0, 190));
        g.fillRect(0, 0, W, 40);

        List<String> texts = new ArrayList<>();
        List<Color> colors = new ArrayList<>();

        texts.add(info.wave() == 0 ? "Wave 0" : "Wave " + info.wave() + "  Lv " + info.level());
        colors.add(Color.WHITE);
        texts.add("Score " + info.score());
        colors.add(Color.WHITE);
        texts.add("Coins " + info.coins());
        colors.add(new Color(255, 215, 0));
        if (info.damageMultiplier() > 1.01f) {
            texts.add("DMG x" + String.format("%.2f", info.damageMultiplier()));
            colors.add(new Color(255, 120, 120));
        }
        texts.add(info.lockedPick() != null ? info.lockedPick().name() + " LOCKED" : info.bullet().name() + " [1-9]");
        colors.add(new Color(150, 230, 150));
        texts.add(info.underground() ? "SHIFT: Surface" : "SHIFT: Under");
        colors.add(info.underground() ? new Color(140, 210, 255) : new Color(200, 200, 200));
        texts.add("ESC");
        colors.add(Color.WHITE);

        // start big, and only shrink if a long line would not fit
        int size = 20;
        FontMetrics fm;
        int used;
        do {
            g.setFont(hud(size--));
            fm = g.getFontMetrics();
            used = 0;
            for (String t : texts)
                used += fm.stringWidth(t);
        } while (size >= 12 && used > W - 24 - 16 * (texts.size() - 1));
        double gap = (W - 24 - used) / (double) (texts.size() - 1);

        double x = 12;
        for (int i = 0; i < texts.size(); i++) {
            g.setColor(colors.get(i));
            drawShadowed(g, texts.get(i), (int) x, 27);
            x += fm.stringWidth(texts.get(i)) + gap;
        }
    }
}

package entities;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Font;
import java.awt.Graphics2D;
import java.awt.geom.Rectangle2D;

// A damage upgrade bought with coins by walking into it
public class DamagePack extends Pickup {

    public enum Tier {
        // cost, multiplier, body, symbol, rim
        BRONZE(3, 1.25f, new Color(140, 80, 28), new Color(205, 127, 50), new Color(255, 180, 80)),
        SILVER(5, 1.50f, new Color(90, 90, 95), new Color(180, 185, 195), new Color(230, 235, 245)),
        GOLD(8, 2.00f, new Color(160, 120, 0), new Color(255, 215, 0), new Color(255, 240, 120));

        private final int baseCost;
        private final float buffMultiplier;
        private final Color body, symbol, rim;

        Tier(int baseCost, float buffMultiplier, Color body, Color symbol, Color rim) {
            this.baseCost = baseCost;
            this.buffMultiplier = buffMultiplier;
            this.body = body;
            this.symbol = symbol;
            this.rim = rim;
        }
    }

    public static final int SIZE = 44;
    private static final int WARNING_MS = 1800;

    private final Tier tier;
    private final int cost;
    private long flashExpiry = 0;

    public DamagePack(int worldX, int worldY, Tier tier, double costScale) {
        super(worldX, worldY, SIZE, 0.005, 5.0);
        this.tier = tier;
        this.cost = (int) Math.max(1, Math.round(tier.baseCost * costScale));
    }

    @Override
    protected void drawItem(Graphics2D g2, int drawY, long age) {
        double pulse = Math.sin(age * 0.007) * 0.06 + 0.94;
        int drawSize = (int) (SIZE * pulse);

        int cx = x + SIZE / 2;
        int cy = drawY + SIZE / 2;

        drawGlow(g2, cx, cy);
        drawGem(g2, cx, cy, drawY, drawSize);
        drawLabels(g2, drawY);
    }

    private void drawGlow(Graphics2D g2, int cx, int cy) {
        Color c = tier.symbol;
        for (int r = 30; r >= 6; r -= 5) {
            float a = 0.035f * (30 - r + 6);
            g2.setColor(new Color(c.getRed() / 255f, c.getGreen() / 255f, c.getBlue() / 255f, Math.min(1f, a)));
            g2.fillOval(cx - r, cy - r, r * 2, r * 2);
        }
    }

    // diamond with a cross inside
    private void drawGem(Graphics2D g2, int cx, int cy, int drawY, int drawSize) {
        int hs = drawSize / 2;
        int[] px = { cx, cx + hs, cx, cx - hs };
        int[] py = { drawY, cy, drawY + drawSize, cy };
        g2.setColor(tier.body);
        g2.fillPolygon(px, py, 4);
        g2.setColor(tier.rim);
        g2.setStroke(new BasicStroke(2.5f));
        g2.drawPolygon(px, py, 4);
        g2.setStroke(new BasicStroke(1f));

        g2.setColor(tier.symbol);
        Graphics2D fg2 = (Graphics2D) g2.create();
        fg2.translate(cx, cy);
        int sw = drawSize / 8;
        int sl = drawSize * 2 / 3;
        fg2.rotate(Math.toRadians(45));
        fg2.fillRect(-sl / 2, -sw / 2, sl, sw);
        fg2.rotate(Math.toRadians(90));
        fg2.fillRect(-sl / 2, -sw / 2, sl, sw);
        fg2.dispose();
    }

    private void drawLabels(Graphics2D g2, int drawY) {
        float mult = tier.buffMultiplier;
        g2.setFont(new Font("Arial", Font.BOLD, 11));
        g2.setColor(tier.rim);
        drawCentredLabel(g2, "x" + (mult == (int) mult ? String.valueOf((int) mult) : String.valueOf(mult)),
                drawY + SIZE + 14);

        g2.setFont(new Font("Arial", Font.PLAIN, 10));
        g2.setColor(new Color(255, 215, 80));
        drawCentredLabel(g2, cost + " coins", drawY + SIZE + 26);

        long now = System.currentTimeMillis();
        if (now < flashExpiry) {
            float alpha = Math.min(1f, (flashExpiry - now) / 600f);
            g2.setFont(new Font("Arial", Font.BOLD, 12));
            g2.setColor(new Color(1f, 0.3f, 0.3f, alpha));
            drawCentredLabel(g2, "Need " + cost + " coins!", drawY - 10);
        }
    }

    public boolean tryPurchase(Rectangle2D.Double playerRect, int coins) {
        if (!touches(playerRect))
            return false;

        if (coins < cost) {
            if (System.currentTimeMillis() >= flashExpiry)
                flashExpiry = System.currentTimeMillis() + WARNING_MS;
            return false;
        }

        take();
        return true;
    }

    public boolean isPurchased() {
        return isTaken();
    }

    // for upgrades already paid for in a saved game
    public void markPurchased() {
        take();
    }

    public Tier getTier() {
        return tier;
    }

    public int getCost() {
        return cost;
    }

    public float getBuffMultiplier() {
        return tier.buffMultiplier;
    }
}

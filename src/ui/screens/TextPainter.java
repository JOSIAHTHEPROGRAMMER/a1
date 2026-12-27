package ui.screens;

import java.awt.Color;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.io.File;
import world.WorldConfig;

// Fonts and text drawing shared by every screen
public final class TextPainter {

    private static final Font PIXEL_FONT = loadPixelFont();

    private TextPainter() {
    }

    private static Font loadPixelFont() {
        try {
            return Font.createFont(Font.TRUETYPE_FONT, new File("fonts/PressStart2P-Regular.ttf"));
        } catch (Exception e) {
            System.out.println("Pixel font not loaded: " + e);
            return new Font("Monospaced", Font.BOLD, 1);
        }
    }

    public static Font pixel(int size) {
        return PIXEL_FONT.deriveFont((float) size);
    }

    // Clear bold font for text that has to be read during play
    public static Font hud(int size) {
        return new Font("SansSerif", Font.BOLD, size);
    }

    // Text with a dark drop shadow so it shows up on any background
    public static void drawShadowed(Graphics2D g, String text, int x, int y) {
        Color color = g.getColor();
        g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        g.setColor(Color.BLACK);
        g.drawString(text, x + 2, y + 2);
        g.setColor(color);
        g.drawString(text, x, y);
        g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_OFF);
    }

    public static void drawCentred(Graphics2D g, String text, int y) {
        FontMetrics fm = g.getFontMetrics();
        g.drawString(text, (WorldConfig.VIEW_W - fm.stringWidth(text)) / 2, y);
    }
}

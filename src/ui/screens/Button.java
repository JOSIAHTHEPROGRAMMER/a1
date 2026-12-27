package ui.screens;

import static ui.screens.TextPainter.pixel;

import java.awt.*;
import java.awt.image.BufferedImage;
import java.util.HashMap;
import java.util.Map;
import util.ImageManager;

public class Button {

    // fill and hover colours, only seen when there is no image
    public record Style(Color normal, Color hot) {
    }

    static final Style GREEN = new Style(new Color(30, 120, 30), new Color(50, 190, 50));
    static final Style RED = new Style(new Color(120, 30, 30), new Color(190, 50, 50));
    static final Style BLUE = new Style(new Color(50, 70, 135), new Color(70, 105, 195));
    static final Style GOLD = new Style(new Color(120, 90, 20), new Color(190, 150, 40));
    static final Style GREY = new Style(new Color(80, 80, 90), new Color(120, 120, 135));
    static final Style SLATE = new Style(new Color(90, 90, 90), new Color(140, 140, 140));
    static final Style ROSE = new Style(new Color(120, 60, 60), new Color(190, 90, 90));

    private static final Map<String, BufferedImage> IMAGES = new HashMap<>();

    private final Rectangle area;
    private final Style style;
    private final Runnable action;
    private String image;
    private String label;

    Button(Rectangle area, String image, String label, Style style, Runnable action) {
        this.area = area;
        this.image = image;
        this.label = label;
        this.style = style;
        this.action = action;
    }

    boolean contains(int x, int y) {
        return area.contains(x, y);
    }

    void press() {
        action.run();
    }

    void setFace(String image, String label) {
        this.image = image;
        this.label = label;
    }

    // Uses images/gui/<image>.png if it exists, otherwise draws a text button
    void draw(Graphics2D g, Point mouse) {
        boolean hover = area.contains(mouse);
        BufferedImage img = loadFace(image);
        if (img != null)
            drawImage(g, img, hover);
        else
            drawPlain(g, hover);
    }

    // a missing image is remembered too, so it is only looked for once
    private static BufferedImage loadFace(String name) {
        if (!IMAGES.containsKey(name))
            IMAGES.put(name, trimTransparent(ImageManager.loadBufferedImage("images/gui/" + name + ".png")));
        return IMAGES.get(name);
    }

    private void drawImage(Graphics2D g, BufferedImage img, boolean hover) {
        double scale = Math.min((double) area.width / img.getWidth(), (double) area.height / img.getHeight());
        // snap to a whole number when close, to keep the pixels even
        if (Math.abs(scale - Math.round(scale)) < 0.15 && Math.round(scale) >= 1)
            scale = Math.round(scale);
        int w = (int) Math.round(img.getWidth() * scale);
        int h = (int) Math.round(img.getHeight() * scale);
        int lift = hover ? 3 : 0; // hover moves the button up instead of stretching it
        if (image.equals("continue")) { // wider image: fit it to the normal button size
            w = area.width;
            h = area.height;
        }
        g.setRenderingHint(RenderingHints.KEY_INTERPOLATION,
                RenderingHints.VALUE_INTERPOLATION_NEAREST_NEIGHBOR);
        g.drawImage(img, area.x + (area.width - w) / 2, area.y + (area.height - h) / 2 - lift, w, h, null);
    }

    private void drawPlain(Graphics2D g, boolean hover) {
        g.setColor(hover ? style.hot() : style.normal());
        g.fillRoundRect(area.x, area.y, area.width, area.height, 14, 14);
        g.setColor(Color.WHITE);
        g.setStroke(new BasicStroke(2f));
        g.drawRoundRect(area.x, area.y, area.width, area.height, 14, 14);
        g.setFont(pixel(16));
        if (g.getFontMetrics().stringWidth(label) > area.width - 8)
            g.setFont(pixel(8)); // keep long labels inside the fallback button
        FontMetrics fm = g.getFontMetrics();
        g.drawString(label,
                area.x + (area.width - fm.stringWidth(label)) / 2,
                area.y + (area.height + fm.getAscent() - fm.getDescent()) / 2);
    }

    // Cuts off any see-through border so every button shows at the same size
    private static BufferedImage trimTransparent(BufferedImage img) {
        if (img == null)
            return null;
        int minX = img.getWidth(), minY = img.getHeight(), maxX = -1, maxY = -1;
        for (int y = 0; y < img.getHeight(); y++) {
            for (int x = 0; x < img.getWidth(); x++) {
                if ((img.getRGB(x, y) >>> 24) > 20) {
                    minX = Math.min(minX, x);
                    minY = Math.min(minY, y);
                    maxX = Math.max(maxX, x);
                    maxY = Math.max(maxY, y);
                }
            }
        }
        if (maxX < 0)
            return img;
        return img.getSubimage(minX, minY, maxX - minX + 1, maxY - minY + 1);
    }
}

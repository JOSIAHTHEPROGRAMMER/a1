package util;

import java.awt.Graphics2D;
import java.awt.Image;
import java.awt.image.BufferedImage;
import java.io.File;
import java.io.IOException;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import javax.imageio.ImageIO;
import javax.swing.ImageIcon;

// Loads and copies images
public final class ImageManager {

	// sliced sprite sheets, so each one is only cut up once
	private static final Map<String, BufferedImage[]> frameCache = new ConcurrentHashMap<>();

	private ImageManager () {
	}

	public static Image loadImage (String fileName) {
		return new ImageIcon(fileName).getImage();
	}

	public static BufferedImage loadBufferedImage(String filename) {
		try {
			return ImageIO.read(new File(filename));
		}
		catch (IOException ioe) {
			System.out.println ("Error opening file " + filename + ":" + ioe);
			return null;
		}
	}

	// frames are shared between callers, so copy one before changing it
	public static BufferedImage[] loadFrames(String fileName, int cols, int rows) {
		String key = fileName + ":" + cols + "x" + rows;
		return frameCache.computeIfAbsent(key, k -> slice(loadImage(fileName), cols, rows)).clone();
	}

	// make a copy of the BufferedImage src
	public static BufferedImage copyImage(BufferedImage src) {
		if (src == null)
			return null;

		return copyRegion(src, 0, 0, src.getWidth(), src.getHeight());
	}

	private static BufferedImage[] slice(Image strip, int cols, int rows) {
		int width = strip.getWidth(null) / cols;
		int height = strip.getHeight(null) / rows;
		BufferedImage[] frames = new BufferedImage[cols * rows];

		for (int i = 0; i < frames.length; i++)
			frames[i] = copyRegion(strip, (i % cols) * width, (i / cols) * height, width, height);

		return frames;
	}

	private static BufferedImage copyRegion(Image src, int x, int y, int width, int height) {
		BufferedImage copy = new BufferedImage(width, height, BufferedImage.TYPE_INT_ARGB);
		Graphics2D g2d = copy.createGraphics();
		g2d.drawImage(src, 0, 0, width, height, x, y, x + width, y + height, null);
		g2d.dispose();
		return copy;
	}
}

package world;

import java.awt.Color;
import java.awt.Graphics2D;

public class SolidObject {

	private static final Color EDGE = new Color(0, 0, 0, 60);

	private final int x;
	private final int y;
	private final int width;
	private final int height;
	private final Color colour;

	public SolidObject (int xPos, int yPos, int width, int height, Color c) {
		x = xPos;
		y = yPos;
		this.width = width;
		this.height = height;
		colour = c;
	}


	public void draw (Graphics2D g2) {
		g2.setColor(colour);
		g2.fillRect(x, y, width, height);
		g2.setColor(EDGE);
		g2.drawLine(x, y, x + width, y);
	}


	public int getX() {
		return x;
	}


	public int getY() {
		return y;
	}


	public int getWidth() {
		return width;
	}
}

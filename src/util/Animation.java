package util;

import java.awt.Image;
import java.util.ArrayList;
import java.util.List;

// Timed frames for a sprite animation
public class Animation {

    private final List<AnimFrame> frames = new ArrayList<>();
    private int currFrameIndex;
    private long animTime;
    private long startTime;
    private long totalDuration;

    private final boolean loop;
    private boolean isActive;

    public Animation() {
        this(true);
    }

    public Animation(boolean loop) {
        this.loop = loop;
    }

    // builds an animation from files named prefix1.png to prefixN.png
    public static Animation fromFiles(boolean loop, String prefix, int count, long frameMs) {
        Animation anim = new Animation(loop);
        for (int i = 1; i <= count; i++)
            anim.addFrame(ImageManager.loadImage(prefix + i + ".png"), frameMs);
        return anim;
    }

    public synchronized void addFrame(Image image, long duration) {
        totalDuration += duration;
        frames.add(new AnimFrame(image, totalDuration));
    }

    public synchronized void start() {
        isActive = true;
        animTime = 0;
        currFrameIndex = 0;
        startTime = System.currentTimeMillis();
    }

    public synchronized void update() {
        if (!isActive)
            return;

        long currTime = System.currentTimeMillis();
        long elapsedTime = currTime - startTime;
        startTime = currTime;

        if (frames.size() <= 1)
            return;

        animTime += elapsedTime;
        if (animTime >= totalDuration) {
            if (!loop) {
                isActive = false;
                return;
            }
            animTime %= totalDuration;
            currFrameIndex = 0;
        }

        while (animTime > frames.get(currFrameIndex).endTime())
            currFrameIndex++;
    }

    public synchronized Image getImage() {
        return frames.isEmpty() ? null : frames.get(currFrameIndex).image();
    }

    public boolean isStillActive() {
        return isActive;
    }

    private record AnimFrame(Image image, long endTime) {
    }
}

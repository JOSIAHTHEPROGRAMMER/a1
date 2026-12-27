package ui.screens;

import static ui.screens.TextPainter.pixel;

import java.awt.*;
import util.SoundManager;

// The volume slider for either the music or the sound effects
class VolumeControl {

    private static final float STEP = 0.1f;
    private static final int BAR_X = 390, BAR_W = 180, BAR_H = 18;

    private final SoundManager sound = SoundManager.getInstance();
    private final boolean music;
    private final Rectangle bar;
    private boolean dragging;

    VolumeControl(boolean music, int y) {
        this.music = music;
        this.bar = new Rectangle(BAR_X, y, BAR_W, BAR_H);
    }

    // What the slider should show: 0 while muted
    float level() {
        float volume = music ? sound.getMusicVolume() : sound.getSfxVolume();
        return isMuted() || volume < 0.005f ? 0f : volume;
    }

    void louder() {
        set(Math.min(1f, level() + STEP));
    }

    void quieter() {
        float current = level();
        if (current == 0f)
            return;
        set(Math.max(0f, current - STEP));
    }

    void toggleMute() {
        if (!isMuted() && level() == 0f) {
            set(0.5f); // slider was dragged to 0, so bring sound back
            return;
        }
        flipMute();
    }

    void press(int x, int y) {
        if (bar.contains(x, y)) {
            dragging = true;
            setFromX(x);
        }
    }

    void drag(int x) {
        if (dragging)
            setFromX(x);
    }

    void release() {
        dragging = false;
    }

    private void setFromX(int x) {
        float pct = (x - bar.x) / (float) bar.width;
        set(Math.max(0f, Math.min(1f, pct)));
    }

    // Moving a slider above 0 also turns the sound back on
    private void set(float volume) {
        if (isMuted() && volume > 0f)
            flipMute();
        if (music)
            sound.setMusicVolume(volume);
        else
            sound.setSfxVolume(volume);
    }

    private boolean isMuted() {
        return music ? sound.isMusicMuted() : sound.isSfxMuted();
    }

    private void flipMute() {
        if (music)
            sound.toggleMusicMuted();
        else
            sound.toggleSfxMuted();
    }

    void draw(Graphics2D g) {
        float volume = level();
        g.setStroke(new BasicStroke(1f));
        g.setColor(new Color(60, 60, 60));
        g.fillRoundRect(bar.x, bar.y, bar.width, bar.height, 8, 8);
        g.setColor(new Color(80, 200, 255));
        g.fillRoundRect(bar.x, bar.y, (int) (bar.width * volume), bar.height, 8, 8);
        g.setColor(Color.WHITE);
        g.drawRoundRect(bar.x, bar.y, bar.width, bar.height, 8, 8);

        // Draggable handle/knob so it reads as a slider, not just a fill bar
        int knobD = bar.height + 8;
        int knobX = bar.x + (int) (bar.width * volume) - knobD / 2;
        int knobY = bar.y - 4;
        g.setColor(Color.WHITE);
        g.fillOval(knobX, knobY, knobD, knobD);
        g.setColor(new Color(80, 200, 255));
        g.setStroke(new BasicStroke(2f));
        g.drawOval(knobX, knobY, knobD, knobD);

        g.setFont(pixel(12));
        g.drawString(Math.round(volume * 100) + "%", bar.x + bar.width + 24, bar.y + bar.height - 3);
    }
}

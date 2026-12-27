package ui.screens;

import static ui.screens.TextPainter.drawCentred;
import static ui.screens.TextPainter.pixel;

import java.awt.*;

public class SettingsScreen extends Screen {

    private final Backdrop backdrop;
    private final VolumeControl music = new VolumeControl(true, 210);
    private final VolumeControl sfx = new VolumeControl(false, 290);
    private final Button musicDown, musicUp, sfxDown, sfxUp, muteMusic, muteSfx, back;
    private GameState returnTo = GameState.MENU; // where Back takes you

    public SettingsScreen(Game game, Backdrop backdrop) {
        this.backdrop = backdrop;
        musicDown = stepButton(300, 206, "minus", "-", music::quieter);
        musicUp = stepButton(670, 206, "plus", "+", music::louder);
        sfxDown = stepButton(300, 286, "minus", "-", sfx::quieter);
        sfxUp = stepButton(670, 286, "plus", "+", sfx::louder);
        muteMusic = add(new Button(new Rectangle(370, 345, 100, 74), "music", "M", Button.ROSE, music::toggleMute));
        muteSfx = add(new Button(new Rectangle(490, 345, 100, 74), "sound", "S", Button.ROSE, sfx::toggleMute));
        back = add(new Button(new Rectangle(430, 455, 100, 74), "back", "Back", Button.BLUE,
                () -> game.goTo(returnTo)));
    }

    private Button stepButton(int x, int y, String image, String label, Runnable action) {
        return add(new Button(new Rectangle(x, y, 68, 27), image, label, Button.SLATE, action));
    }

    @Override
    public void onEnter(GameState from) {
        returnTo = from;
    }

    @Override
    public void mousePressed(int x, int y) {
        music.press(x, y);
        sfx.press(x, y);
        super.mousePressed(x, y);
    }

    @Override
    public void mouseDragged(int x, int y) {
        music.drag(x);
        sfx.drag(x);
    }

    @Override
    public void mouseReleased() {
        music.release();
        sfx.release();
    }

    @Override
    public void draw(Graphics2D g, Point mouse) {
        Color tint = new Color(15, 15, 35, 165);
        if (returnTo == GameState.MENU)
            backdrop.drawMenu(g, tint);
        else
            backdrop.drawGame(g, tint);

        g.setFont(pixel(24));
        g.setColor(new Color(255, 220, 0));
        drawCentred(g, "Settings", 90);

        drawRow(g, mouse, "Music Volume", 175, music, musicDown, musicUp);
        drawRow(g, mouse, "SFX Volume", 255, sfx, sfxDown, sfxUp);

        boolean noMusic = music.level() == 0f;
        boolean noSfx = sfx.level() == 0f;
        muteMusic.setFace(noMusic ? "no music" : "music", noMusic ? "M off" : "M");
        muteSfx.setFace(noSfx ? "no sound" : "sound", noSfx ? "S off" : "S");
        muteMusic.draw(g, mouse);
        muteSfx.draw(g, mouse);
        back.draw(g, mouse);
    }

    private void drawRow(Graphics2D g, Point mouse, String title, int titleY,
            VolumeControl control, Button down, Button up) {
        g.setFont(pixel(16));
        g.setColor(Color.WHITE);
        drawCentred(g, title, titleY);
        down.draw(g, mouse);
        control.draw(g);
        up.draw(g, mouse);
    }
}

package entities.monsters;

import java.awt.Graphics2D;
import java.awt.Image;
import java.util.ArrayList;
import javax.swing.JPanel;
import util.Animation;
import entities.monsters.projectiles.Fireball;
import util.ImageManager;
import entities.Player;
import entities.Treasure;
import world.WorldConfig;

public class FireImp extends Monster {

    private final Image flyForwardLeftImage;
    private final Image flyForwardRightImage;
    private final Image flyBackwardLeftImage;
    private final Image flyBackwardRightImage;
    private final Image fireballImage;
    private final ArrayList<Fireball> fireballs = new ArrayList<>();

    // the imp cycles: walk to a spot, pace, rise, fly, descend, repeat
    private enum Phase {
        WALKING_TO_STOP, GROUND_PACE, RISING, FLYING, DESCENDING
    }

    private Phase phase;

    private int stopX; // world X where the imp halts and starts pacing
    private int groundY; // Y to return to after descending
    private int flyY; // target Y when rising
    private int paceDirection; // +1 right, -1 left
    private int shootTimer;
    private int phaseTimer;

    private static final int FIREBALL_DAMAGE = 15;
    private static final int SHOOT_INTERVAL = 50; // ticks between fireball shots
    private static final int STOP_DISTANCE = 280; // how far from the treasure the imp stops
    private static final int FLY_SPEED = 30;
    private static final int PACE_SPEED = 4;
    private static final int PACE_RANGE = 60; // half-width of the pacing corridor
    private static final int PHASE_DURATION = 100; // ticks spent on ground or in the air

    public FireImp(JPanel p, int xPos, int yPos, Player player, Treasure treasure) {
        super(p, xPos, yPos, player, treasure, 25);

        width = 50;
        height = 55;

        dx = (xPos < 0) ? 5 : -5;
        dy = 0;
        hp = 60;
        maxHp = hp;

        groundY = WorldConfig.FLOOR_Y - height;

        paceDirection = (xPos < 0) ? 1 : -1;
        shootTimer = 0;
        phaseTimer = 0;
        phase = Phase.WALKING_TO_STOP;
        stopX = -1; // calculated on first move once we know the treasure position
        facingLeft = (xPos >= 0);

        fireballImage = ImageManager.loadImage("images/fire_imp/fireball.png");

        setWalkAnimations(
                Animation.fromFiles(true, "images/fire_imp/fire_imp_left_walk_", 4, 100),
                Animation.fromFiles(true, "images/fire_imp/fire_imp_right_walk_", 4, 100));
        deathLeftAnimation = Animation.fromFiles(false, "images/fire_imp/dead/fire_imp_left_dead_", 11, 100);
        deathRightAnimation = Animation.fromFiles(false, "images/fire_imp/dead/fire_imp_right_dead_", 11, 100);

        // fly images reuse walk frames, forward is frame 1 and backward is frame 4
        flyForwardLeftImage = ImageManager.loadImage("images/fire_imp/fire_imp_left_walk_1.png");
        flyForwardRightImage = ImageManager.loadImage("images/fire_imp/fire_imp_right_walk_1.png");
        flyBackwardLeftImage = ImageManager.loadImage("images/fire_imp/fire_imp_left_walk_4.png");
        flyBackwardRightImage = ImageManager.loadImage("images/fire_imp/fire_imp_right_walk_4.png");
    }

    // called once on the first move tick so stopX is relative to the treasure's
    // actual position
    private void initStopX() {
        if (stopX == -1) {
            flyY = panel.getHeight() / 2 - 20;
            int tx = (int) treasure.getBoundingRectangle().getX();
            stopX = (dx > 0) ? tx - STOP_DISTANCE : tx + STOP_DISTANCE;
        }
    }

    @Override
    protected Animation getWalkAnimation() {
        // while frozen dx is 0, so check the saved direction instead
        if (isFrozen())
            return (getSavedDx() <= 0) ? walkLeftAnimation : walkRightAnimation;
        return super.getWalkAnimation();
    }

    private Image getCurrentFlyImage() {
        // pick forward/backward sprite based on whether pace direction matches facing
        if (facingLeft) {
            return (paceDirection < 0) ? flyForwardLeftImage : flyBackwardLeftImage;
        } else {
            return (paceDirection > 0) ? flyForwardRightImage : flyBackwardRightImage;
        }
    }

    @Override
    protected void step() {
        initStopX();

        switch (phase) {
            case WALKING_TO_STOP -> walkToStop();
            case GROUND_PACE -> paceOnGround();
            case RISING -> rise();
            case FLYING -> fly();
            case DESCENDING -> descend();
        }

        tickFireballs();
        handleCollisions();
    }

    private void walkToStop() {
        x += dx;
        facingLeft = (dx < 0);
        updateWalkAnimation();
        applyGravityAndPlatforms();

        if ((dx > 0 && x >= stopX) || (dx < 0 && x <= stopX)) {
            x = stopX;
            startPacing();
        }
    }

    private void paceOnGround() {
        x += dx;
        facingLeft = (dx < 0);
        updateWalkAnimation();
        applyGravityAndPlatforms();
        stayInCorridor();
        tickShooting();

        if (tickPhaseTimer()) {
            phase = Phase.RISING;
            dy = -FLY_SPEED;
        }

        groundY = y; // keep groundY updated so descend lands at the right spot
    }

    private void rise() {
        x += dx;
        y += dy;
        facingLeft = (dx < 0);
        updateWalkAnimation();
        stayInCorridor();

        if (y <= flyY) {
            y = flyY;
            dy = 0;
            phase = Phase.FLYING;
            phaseTimer = 0;
        }
    }

    private void fly() {
        x += dx;
        facingLeft = (dx < 0);
        stayInCorridor();
        tickShooting();

        if (tickPhaseTimer()) {
            phase = Phase.DESCENDING;
            dy = FLY_SPEED;
        }
    }

    private void descend() {
        x += dx;
        y += dy;
        facingLeft = (dx < 0);
        stayInCorridor();
        applyGravityAndPlatforms();

        if (y >= groundY) {
            y = groundY;
            dy = 0;
            startPacing();
        }
    }

    private void startPacing() {
        dx = scaledSpeed(paceDirection * PACE_SPEED);
        phase = Phase.GROUND_PACE;
        phaseTimer = 0;
    }

    // bounce at the edges of the pacing corridor
    private void stayInCorridor() {
        if (x <= stopX - PACE_RANGE) {
            dx = scaledSpeed(PACE_SPEED);
            paceDirection = 1;
        }
        if (x >= stopX + PACE_RANGE) {
            dx = scaledSpeed(-PACE_SPEED);
            paceDirection = -1;
        }
    }

    private void tickShooting() {
        if (++shootTimer >= SHOOT_INTERVAL) {
            shootTimer = 0;
            shootAtTreasure();
        }
    }

    // true once the current phase has run its course
    private boolean tickPhaseTimer() {
        if (++phaseTimer < PHASE_DURATION)
            return false;
        phaseTimer = 0;
        return true;
    }

    private void tickFireballs() {
        for (Fireball fb : fireballs)
            fb.move();
        fireballs.removeIf(fb -> !fb.isActive());
    }

    private void shootAtTreasure() {
        int startX = x + width / 2;
        int startY = y + height / 2;
        int targetX = (int) treasure.getBoundingRectangle().getCenterX();
        int targetY = (int) treasure.getBoundingRectangle().getCenterY();

        double angle = Math.atan2(targetY - startY, targetX - startX);
        double speed = 6;

        fireballs.add(new Fireball(startX, startY, fireballImage, treasure, scaledDamage(FIREBALL_DAMAGE),
                Math.cos(angle) * speed, Math.sin(angle) * speed));
    }

    @Override
    public void respawn() {
        x = (paceDirection < 0) ? WorldConfig.WORLD_W + 50 : -50;
        y = groundY;
        dx = scaledSpeed((x < 0) ? 5 : -5);
        dy = 0;
        paceDirection = (x < 0) ? 1 : -1;
        facingLeft = (x >= 0);
        stopX = -1; // recalculate on next move so it tracks the treasure again
        phase = Phase.WALKING_TO_STOP;
        phaseTimer = 0;
        shootTimer = 0;
        soundManager.playClip("appear", false);
    }

    // airborne phases use a still fly sprite
    @Override
    protected Image currentSprite() {
        if (phase == Phase.FLYING || phase == Phase.RISING || phase == Phase.DESCENDING)
            return getCurrentFlyImage();
        return super.currentSprite();
    }

    @Override
    protected void drawExtras(Graphics2D g2) {
        for (Fireball fb : fireballs)
            fb.draw(g2);
    }

    @Override
    public boolean isImmuneToFire() {
        return true;
    }

    @Override
    protected void playDeathSound() {
        soundManager.playClip("fire_imp_die", false);
    }
}

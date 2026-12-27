package entities;

import java.awt.Graphics2D;
import java.awt.Image;
import java.awt.geom.Rectangle2D;
import javax.swing.JPanel;
import util.Animation;
import entities.bullets.Bullet;
import entities.bullets.BulletType;
import world.SolidObjectManager;
import world.WorldConfig;

public class Player {

    private final JPanel panel;
    private int x;
    private int y;
    private final int width;
    private final int height;

    // Horizontal movement
    private float velocityX = 0f;
    private boolean movingLeft = false;
    private boolean movingRight = false;
    private static final float MAX_SPEED_X = 14f;
    private static final float ACCELERATION = 1.5f;
    private static final float DECELERATION = 2.0f;

    // Vertical / jump physics
    private float velocityY = 0f;
    private static final float GRAVITY = 0.8f;
    private static final float JUMP_STRENGTH = -14f;
    private static final float MAX_FALL = 18f;

    private static final int GROUND_Y = WorldConfig.FLOOR_Y - 50;

    private boolean isOnGround = false;

    // Animations
    private enum FacingDirection {
        LEFT, RIGHT
    }

    // the same action facing either way
    private record Pose(Animation left, Animation right) {
        Animation facing(FacingDirection direction) {
            return direction == FacingDirection.RIGHT ? right : left;
        }
    }

    private FacingDirection facing = FacingDirection.RIGHT;

    private final Pose walking = loadPose(true, "Walking", "walking", 8, WALK_FRAME_MS);
    private final Pose jumping = loadPose(false, "Jumping", "jumping", 4, JUMP_FRAME_MS);
    private final Pose falling = loadPose(true, "Falling", "falling", 4, FALL_FRAME_MS);
    // single frame idle reuses the first walk frame as a still
    private final Pose idle = loadPose(true, "Walking", "walking", 1, 1000);

    private Animation currentAnimation;

    // Frame timing in ms
    private static final long WALK_FRAME_MS = 80;
    private static final long JUMP_FRAME_MS = 70;
    private static final long FALL_FRAME_MS = 70;

    private BulletType currentBulletType = BulletType.BASIC;
    private float damageMultiplier = 1.0f;

    // Player can land on platforms as well as shoot through them
    private SolidObjectManager solidObjectManager = null;

    public Player(JPanel p, int xPos, int yPos) {
        panel = p;
        x = xPos;
        y = GROUND_Y;
        width = 50;
        height = 50;

        setAnimation(idle.right());
    }

    // Animation loading

    private static Pose loadPose(boolean loop, String folder, String name, int count, long frameMs) {
        String prefix = "images/player/" + folder + "/";
        return new Pose(
                Animation.fromFiles(loop, prefix + "Left/player_" + name + "_left_", count, frameMs),
                Animation.fromFiles(loop, prefix + "Right/player_" + name + "_right_", count, frameMs));
    }

    private void setAnimation(Animation next) {
        if (next == currentAnimation)
            return;
        currentAnimation = next;
        currentAnimation.start();
    }

    // Animation state machine

    private void updateAnimation() {
        Pose pose;
        if (!isOnGround)
            pose = velocityY < 0 ? jumping : falling;
        else
            pose = (movingLeft ^ movingRight) ? walking : idle;

        setAnimation(pose.facing(facing));
        currentAnimation.update();
    }

    // Physics

    public void setSolidObjectManager(SolidObjectManager mgr) {
        solidObjectManager = mgr;
    }

    public void setMovingLeft(boolean held) {
        movingLeft = held;
    }

    public void setMovingRight(boolean held) {
        movingRight = held;
    }

    public void updatePhysics() {
        updateHorizontal();
        updateVertical();
        updateAnimation();
    }

    private void updateHorizontal() {
        if (movingLeft && !movingRight) {
            velocityX = Math.max(velocityX - ACCELERATION, -MAX_SPEED_X);
            facing = FacingDirection.LEFT;
        } else if (movingRight && !movingLeft) {
            velocityX = Math.min(velocityX + ACCELERATION, MAX_SPEED_X);
            facing = FacingDirection.RIGHT;
        } else {
            if (velocityX > 0)
                velocityX = Math.max(velocityX - DECELERATION, 0f);
            else if (velocityX < 0)
                velocityX = Math.min(velocityX + DECELERATION, 0f);
        }

        x += (int) velocityX;

        if (x < 0) {
            x = 0;
            velocityX = 0;
        }
        if (x > WorldConfig.WORLD_W - width) {
            x = WorldConfig.WORLD_W - width;
            velocityX = 0;
        }
    }

    private void updateVertical() {
        if (isOnGround) {
            // walked off a ledge
            if (y < landingY())
                isOnGround = false;
            return;
        }

        velocityY = Math.min(velocityY + GRAVITY, MAX_FALL);
        y += (int) velocityY;

        int groundY = landingY();
        if (y >= groundY) {
            y = groundY;
            velocityY = 0f;
            isOnGround = true;
        }
    }

    private int landingY() {
        return (solidObjectManager != null)
                ? solidObjectManager.getLandingY(x, width, y, height)
                : GROUND_Y;
    }

    public boolean isFalling() {
        return !isOnGround && velocityY > 0;
    }

    public void jump() {
        if (isOnGround) {
            velocityY = JUMP_STRENGTH;
            isOnGround = false;
            currentAnimation = null;
            setAnimation(jumping.facing(facing));
        }
    }

    public void bounce() {
        velocityY = JUMP_STRENGTH * 0.7f;
        isOnGround = false;
    }

    // Shooting

    public Bullet shoot(int worldMouseX, int worldMouseY) {
        boolean shootingLeft = worldMouseX < x + width / 2;

        facing = shootingLeft ? FacingDirection.LEFT : FacingDirection.RIGHT;

        int spawnX = shootingLeft ? x - width : x + width;
        int spawnY = y;

        double dirX = worldMouseX - spawnX;
        double dirY = worldMouseY - spawnY;
        double len = Math.hypot(dirX, dirY);
        if (len == 0)
            len = 1;
        dirX /= len;
        dirY /= len;

        Bullet bullet = currentBulletType.create(panel, spawnX, spawnY);
        bullet.launch(dirX, dirY, damageMultiplier);
        return bullet;
    }

    public int getCurrentCooldown() {
        return currentBulletType.getCooldown();
    }

    public void applyDamageBuff(float mult) {
        damageMultiplier = Math.min(damageMultiplier * mult, 8.0f);
    }

    public float getDamageMultiplier() {
        return damageMultiplier;
    }

    public void setBulletType(BulletType type) {
        currentBulletType = type;
    }

    public BulletType getCurrentBulletType() {
        return currentBulletType;
    }

    // Rendering

    public void draw(Graphics2D g2) {
        Image frame = currentAnimation.getImage();
        if (frame != null) {
            g2.drawImage(frame, x, y, width, height, null);
        }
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

    public Rectangle2D.Double getBoundingRectangle() {
        return new Rectangle2D.Double(x, y, width, height);
    }
}

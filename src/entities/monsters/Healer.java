package entities.monsters;

import java.awt.Image;
import javax.swing.JPanel;
import util.Animation;
import entities.Player;
import entities.Treasure;
import world.WorldConfig;

public class Healer extends Monster {

    private static final int STOP_DISTANCE = 330;
    private static final int TREASURE_DAMAGE = 200;
    private static final int HEAL_COOLDOWN = 60;
    private static final int HEAL_LINGER_TIME = 20;

    private enum Phase { WALKING, CHARGING_STRONG, CHARGING_WEAK, LINGER, COOLDOWN, ROGUE }
    private Phase phase = Phase.WALKING;

    private final Animation strongHealAnimation;
    private final Animation weakHealAnimation;
    private final Animation strongHealLeftAnimation;
    private final Animation weakHealLeftAnimation;

    private int healCooldown = 0;
    private int lingerTimer = 0;

    private boolean lastHealWasStrong = true;
    private boolean hasEnteredScreen = false;

    public Healer(JPanel p, int xPos, int yPos, Player player, Treasure treasure) {
        super(p, xPos, yPos, player, treasure, 0);

        width = 60;
        height = 70;
        hp = 80;
        maxHp = hp;

        dx = (xPos < 0) ? 2 : -2;
        facingLeft = (dx < 0);

        setWalkAnimations(
                Animation.fromFiles(true, "images/healer/left_walk/healer_left_walk_", 8, 100),
                Animation.fromFiles(true, "images/healer/right_walk/healer_right_walk_", 8, 100));
        deathLeftAnimation = Animation.fromFiles(false, "images/healer/dead/left_dead/healer_left_death_", 10, 100);
        deathRightAnimation = Animation.fromFiles(false, "images/healer/dead/right_dead/healer_right_death_", 10, 100);

        strongHealAnimation = Animation.fromFiles(false, "images/healer/strong_heal/healer_right_strong_heal_", 3, 120);
        strongHealLeftAnimation = Animation.fromFiles(false, "images/healer/strong_heal/healer_left_strong_heal_", 3, 120);
        weakHealAnimation = Animation.fromFiles(false, "images/healer/weak_heal/healer_right_weak_heal_", 3, 120);
        weakHealLeftAnimation = Animation.fromFiles(false, "images/healer/weak_heal/healer_left_weak_heal_", 3, 120);
    }

    private Animation getStrongHealAnimation() {
        return facingLeft ? strongHealLeftAnimation : strongHealAnimation;
    }

    private Animation getWeakHealAnimation() {
        return facingLeft ? weakHealLeftAnimation : weakHealAnimation;
    }

    private boolean hasValidTargets() {
        return sharedMonsterList != null
                && sharedMonsterList.stream().anyMatch(m -> m != this && !m.isDead() && !(m instanceof Healer));
    }

    private void healAll(int amount) {
        for (Monster m : sharedMonsterList) {
            if (m != this && !m.isDead() && !(m instanceof Healer))
                m.heal(amount);
        }
    }

    @Override
    protected void step() {
        if (!hasEnteredScreen) {
            walk();

            int worldCentre = WorldConfig.WORLD_W / 2;
            int margin = WorldConfig.WORLD_W / 4;
            if (x > worldCentre - margin && x < worldCentre + margin)
                hasEnteredScreen = true;
            return;
        }

        if (phase != Phase.ROGUE && !hasValidTargets())
            phase = Phase.ROGUE;

        if (touchesPlayer()) {
            collideWithPlayer();
            return;
        }

        switch (phase) {
            case WALKING -> {
                if (inHealingRange()) {
                    startCharging(true);
                } else {
                    walk();
                    tickAI();
                }
            }
            case CHARGING_STRONG -> charge(getStrongHealAnimation(), 30, true);
            case CHARGING_WEAK -> charge(getWeakHealAnimation(), 10, false);
            case LINGER -> {
                if (--lingerTimer <= 0) {
                    healCooldown = HEAL_COOLDOWN;
                    phase = Phase.COOLDOWN;
                }
            }
            case COOLDOWN -> {
                if (--healCooldown <= 0)
                    startCharging(!lastHealWasStrong);
            }
            case ROGUE -> {
                walk();
                tickAI();
                if (touchesTreasure())
                    sacrifice();
            }
        }
    }

    private void walk() {
        x += dx;
        if (dx != 0)
            facingLeft = (dx < 0);
        updateWalkAnimation();
        applyGravityAndPlatforms();
    }

    private boolean inHealingRange() {
        if (treasure == null || treasure.isDestroyed())
            return false;
        int tx = (int) treasure.getBoundingRectangle().getCenterX();
        return Math.abs(x - tx) <= STOP_DISTANCE;
    }

    // heals alternate between strong and weak
    private void startCharging(boolean strong) {
        (strong ? getStrongHealAnimation() : getWeakHealAnimation()).start();
        phase = strong ? Phase.CHARGING_STRONG : Phase.CHARGING_WEAK;
    }

    private void charge(Animation anim, int amount, boolean strong) {
        anim.update();
        if (anim.isStillActive())
            return;
        if (hasValidTargets())
            healAll(amount);
        lastHealWasStrong = strong;
        lingerTimer = HEAL_LINGER_TIME;
        phase = Phase.LINGER;
    }

    // with nobody left to heal it throws itself at the treasure
    private void sacrifice() {
        treasure.takeDamage(scaledDamage(TREASURE_DAMAGE));
        die();
    }

    @Override
    protected Image currentSprite() {
        return switch (phase) {
            case CHARGING_STRONG, LINGER -> getStrongHealAnimation().getImage();
            case CHARGING_WEAK -> getWeakHealAnimation().getImage();
            default -> super.currentSprite();
        };
    }

    @Override
    protected void collideWithPlayer() {
        phase = Phase.WALKING;
        super.collideWithPlayer();
    }

    @Override
    protected void playDeathSound() {
        soundManager.playClip("healer_die", false);
    }
}

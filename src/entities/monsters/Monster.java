package entities.monsters;

import entities.Player;
import entities.Treasure;
import entities.bullets.Bullet;
import fx.BurnFX;
import fx.ElectricFX;
import fx.FlickerDeathFX;
import fx.FreezeFX;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.Image;
import java.awt.geom.Rectangle2D;
import java.awt.image.BufferedImage;
import java.util.List;
import javax.swing.JPanel;
import util.Animation;
import util.SoundManager;
import world.SolidObjectManager;
import world.WorldConfig;

// Shared movement, damage, status effects and drawing for every monster.
// Subclasses override step() to move differently and the hooks to change details.
public abstract class Monster {

    private static final int AI_RETARGET_INTERVAL = 30;
    private static final int BURN_TICK_INTERVAL = 4;
    private static final double PUSH_FRICTION = 0.75;
    private static final float GRAVITY = 0.60f;
    private static final float MAX_FALL_SPEED = 16f;

    protected final JPanel panel;
    public List<Monster> sharedMonsterList;

    protected int x, y, width, height, dx, dy, hp, maxHp;
    protected int damage;
    protected final Player player;
    protected final Treasure treasure;
    protected final SoundManager soundManager = SoundManager.getInstance();
    protected SolidObjectManager solidObjectManager;

    protected Image monsterImageLeft;
    protected Image monsterImageRight;
    protected Animation walkLeftAnimation;
    protected Animation walkRightAnimation;
    protected Animation deathLeftAnimation;
    protected Animation deathRightAnimation;

    protected final BurnFX burnFX = new BurnFX();
    protected final FreezeFX freezeFX = new FreezeFX();
    protected final FlickerDeathFX flickerDeathFX = new FlickerDeathFX();
    protected final ElectricFX electricFX = new ElectricFX();

    // set by the game mode
    private double healthScale = 1;
    private double damageScale = 1;
    private double speedScale = 1;

    protected boolean facingLeft = false;
    protected boolean dying = false;
    protected boolean readyToRemove = false;

    private int aiTick = 0;
    private float gravityVelY = 0f;
    private float pushVelocity = 0f;

    private boolean burning = false;
    private int burnDamagePerStep = 0;
    private int burnStepsRemaining = 0;
    private int burnStepCounter = 0;

    private boolean frozen = false;
    private int freezeTicksRemaining = 0;
    private int savedDx = 0;

    private boolean electrocuted = false;

    public Monster(JPanel p, int xPos, int yPos, Player ply, Treasure trs, int dmg) {
        panel = p;
        x = xPos;
        y = yPos;
        damage = dmg;
        player = ply;
        treasure = trs;
    }

    protected void setWalkAnimations(Animation left, Animation right) {
        walkLeftAnimation = left;
        walkRightAnimation = right;
        walkLeftAnimation.start();
        walkRightAnimation.start();
    }

    // Difficulty

    // call once, straight after the monster is created
    public void applyDifficulty(double health, double power, double pace) {
        healthScale = health;
        damageScale = power;
        speedScale = pace;
        hp = maxHp = Math.max(1, (int) Math.round(maxHp * health));
        damage = scaledDamage(damage);
        dx = scaledSpeed(dx);
    }

    // for minis, which already inherit their parent's speed
    protected void inheritDifficulty(Monster parent) {
        int speed = dx;
        applyDifficulty(parent.healthScale, parent.damageScale, parent.speedScale);
        dx = speed;
    }

    protected int scaledDamage(int base) {
        return (int) Math.round(base * damageScale);
    }

    // keeps the direction and never rounds a moving monster down to zero
    protected int scaledSpeed(int base) {
        if (base == 0)
            return 0;
        return Integer.signum(base) * Math.max(1, (int) Math.round(Math.abs(base) * speedScale));
    }

    // Update

    public void move() {
        if (!panel.isVisible())
            return;

        applyStatusEffects();
        updateStats();

        if (dying) {
            tickDeath();
            return;
        }
        step();
    }

    // one tick of normal behaviour while alive
    protected void step() {
        x += dx;
        y += dy;
        applyGravityAndPlatforms();
        tickAI();

        if (dx != 0)
            facingLeft = dx < 0;

        updateWalkAnimation();

        if (sharedMonsterList != null)
            collideWithMonster(sharedMonsterList);

        if (handleCollisions())
            return;

        if (x < -2000 || x > WorldConfig.WORLD_W + 2000 || y > panel.getHeight())
            respawn();
    }

    // for monsters whose speed or damage changes during play
    protected void updateStats() {
    }

    private void tickDeath() {
        Animation anim = getDeathAnimation();
        if (anim != null) {
            anim.update();
            if (!anim.isStillActive())
                readyToRemove = true;
        } else {
            flickerDeathFX.tick();
            if (flickerDeathFX.isFinished())
                readyToRemove = true;
        }
    }

    protected void applyGravityAndPlatforms() {
        if (solidObjectManager == null || dying)
            return;

        gravityVelY = Math.min(gravityVelY + GRAVITY, MAX_FALL_SPEED);
        int newY = y + (int) gravityVelY;
        int landingY = solidObjectManager.getLandingY(x, width, y, height);

        if (newY >= landingY) {
            y = landingY;
            gravityVelY = 0f;
        } else {
            y = newY;
        }
    }

    protected void tickAI() {
        aiTick++;
        if (aiTick >= AI_RETARGET_INTERVAL) {
            aiTick = 0;
            faceTowardTreasure();
        }
    }

    private void faceTowardTreasure() {
        if (treasure == null || treasure.isDestroyed() || isDead())
            return;
        int tx = (int) treasure.getBoundingRectangle().getCenterX();
        int myCenter = x + width / 2;
        int speed = Math.max(1, Math.abs(dx));
        if (myCenter < tx && dx < 0) {
            dx = speed;
            facingLeft = false;
        } else if (myCenter > tx && dx > 0) {
            dx = -speed;
            facingLeft = true;
        }
    }

    protected void updateWalkAnimation() {
        Animation anim = getWalkAnimation();
        if (anim != null)
            anim.update();
    }

    protected Animation getWalkAnimation() {
        return facingLeft ? walkLeftAnimation : walkRightAnimation;
    }

    protected Animation getDeathAnimation() {
        return facingLeft ? deathLeftAnimation : deathRightAnimation;
    }

    // Collisions

    // returns true if the monster touched something this tick
    protected boolean handleCollisions() {
        if (touchesPlayer()) {
            collideWithPlayer();
            return true;
        }
        if (touchesTreasure()) {
            collideWithTreasure();
            return true;
        }
        return false;
    }

    protected boolean touchesPlayer() {
        return getBoundingRectangle().intersects(player.getBoundingRectangle());
    }

    protected boolean touchesTreasure() {
        return treasure != null && !treasure.isDestroyed()
                && getBoundingRectangle().intersects(treasure.getBoundingRectangle());
    }

    protected void collideWithPlayer() {
        soundManager.playClip("hit", false);
        respawn();
    }

    public void collideWithTreasure() {
        if (!touchesTreasure())
            return;
        treasure.takeDamage(damage);
        soundManager.playClip("hit", false);
        respawn();
    }

    // pushes apart monsters of the same type
    public void collideWithMonster(List<Monster> monsters) {
        if (monsters == null)
            return;
        Rectangle2D.Double myBox = getBoundingRectangle();
        for (Monster m : monsters) {
            if (m == this || m.isDead() || getClass() != m.getClass())
                continue;
            if (myBox.intersects(m.getBoundingRectangle())) {
                int shift = (x < m.x) ? -30 : 30;
                x += shift;
                m.x -= shift;
                myBox = getBoundingRectangle();
            }
        }
    }

    public void respawn() {
        int travelDx = frozen ? savedDx : dx;
        if (frozen) {
            frozen = false;
            dx = savedDx;
        }
        x = (travelDx < 0) ? WorldConfig.WORLD_W + 50 : -50;
        if (sharedMonsterList != null)
            collideWithMonster(sharedMonsterList);
        soundManager.playClip("appear", false);
    }

    // Damage and status effects

    public void takeDamage(int amount) {
        if (isDead())
            return;
        hp -= amount;
        if (hp <= 0)
            die();
    }

    protected void die() {
        hp = 0;
        dying = true;
        faceForDeath();
        if (deathLeftAnimation != null)
            deathLeftAnimation.start();
        if (deathRightAnimation != null)
            deathRightAnimation.start();
        playDeathSound();
    }

    // picks which way the death animation faces
    protected void faceForDeath() {
    }

    protected void applyStatusEffects() {
        if (burning && !isDead()) {
            burnStepCounter++;
            if (burnStepCounter >= BURN_TICK_INTERVAL) {
                burnStepCounter = 0;
                takeDamage(burnDamagePerStep);
                burnStepsRemaining--;
                if (burnStepsRemaining <= 0)
                    burning = false;
            }
        }

        if (frozen) {
            freezeTicksRemaining--;
            if (freezeTicksRemaining <= 0) {
                frozen = false;
                dx = savedDx;
            }
        }

        if (electricFX.isActive()) {
            electricFX.tick();
            // keep position locked to monster as it moves
            electricFX.updatePosition(x, y, width, height);
        }

        if (pushVelocity != 0f) {
            x += (int) pushVelocity;
            pushVelocity *= (float) PUSH_FRICTION;
            if (Math.abs(pushVelocity) < 0.5f) {
                pushVelocity = 0f;
                // restore movement only if still alive and not frozen
                if (!frozen && !dying && dx == 0 && savedDx != 0) {
                    dx = savedDx;
                    savedDx = 0;
                }
            }
        }
    }

    public void applyBurn(int dmgPerStep, int steps) {
        burning = true;
        burnDamagePerStep = dmgPerStep;
        burnStepsRemaining = steps;
        burnStepCounter = 0;
    }

    public void applyFreeze(int ticks) {
        if (!frozen)
            savedDx = dx;
        frozen = true;
        freezeTicksRemaining = ticks;
        dx = 0;
    }

    public void electrocute() {
        electrocuted = true;
        electricFX.trigger(x, y, width, height);
    }

    public void push(float amount, int directionX) {
        if (!frozen) {
            if (dx != 0)
                savedDx = dx;
            dx = 0;
        }
        pushVelocity = (directionX >= 0 ? 1 : -1) * amount;
    }

    public void heal(int amount) {
        if (isDead())
            return;
        hp = Math.min(hp + amount, maxHp);
    }

    // Traits, overridden where a monster differs

    public boolean isImmuneToFire() {
        return false;
    }

    public boolean isImmuneToElectricity() {
        return false;
    }

    public boolean isImmuneToFreeze() {
        return false;
    }

    public boolean isImmuneToExplosive() {
        return false;
    }

    public boolean isResistantToSpirit() {
        return true;
    }

    public boolean isResistantToPiercing() {
        return true;
    }

    // multiplier on fire and freeze bullet damage
    public int elementalDamageMultiplier() {
        return 1;
    }

    public boolean canBeStomped() {
        return true;
    }

    public void preventSplit() {
    }

    // true if something the monster carries stops the bullet
    public boolean blocks(Bullet bullet, Rectangle2D path) {
        return false;
    }

    public boolean isRemovable() {
        return readyToRemove;
    }

    public boolean countsAsKill() {
        return true;
    }

    // Drawing

    public void draw(Graphics2D g2) {
        if (dying)
            drawDeath(g2);
        else
            drawAlive(g2);
    }

    protected void drawAlive(Graphics2D g2) {
        drawBody(g2);
        drawExtras(g2);
        if (electricFX.isActive())
            electricFX.draw(g2);
        drawHealthBar(g2);
    }

    // anything drawn with the monster such as a shield or projectiles
    protected void drawExtras(Graphics2D g2) {
    }

    protected void drawBody(Graphics2D g2) {
        // an offscreen copy is only needed when a tint has to be applied
        if (!isBurning() && !isFrozen())
            g2.drawImage(currentSprite(), x, y, width, height, null);
        else
            g2.drawImage(tintedFrame(), x, y, width, height, null);
    }

    protected BufferedImage tintedFrame() {
        BufferedImage frame = spriteFrame();
        if (isBurning())
            frame = burnFX.applyToFrame(frame);
        if (isFrozen())
            frame = freezeFX.applyToFrame(frame);
        return frame;
    }

    private BufferedImage spriteFrame() {
        BufferedImage frame = new BufferedImage(width, height, BufferedImage.TYPE_INT_ARGB);
        Graphics2D fg = frame.createGraphics();
        fg.drawImage(currentSprite(), 0, 0, width, height, null);
        fg.dispose();
        return frame;
    }

    protected Image currentSprite() {
        Animation anim = getWalkAnimation();
        if (anim != null)
            return anim.getImage();
        return facingLeft ? monsterImageLeft : monsterImageRight;
    }

    private void drawDeath(Graphics2D g2) {
        Animation anim = getDeathAnimation();
        if (anim != null) {
            g2.drawImage(anim.getImage(), x, y, width, height, null);
            return;
        }
        BufferedImage flickered = flickerDeathFX.applyToFrame(spriteFrame());
        if (flickered != null)
            g2.drawImage(flickered, x, y, width, height, null);
    }

    protected void drawHealthBar(Graphics2D g2) {
        if (isDead())
            return;
        int barY = y - 10, barH = 6;
        float pct = (maxHp > 0) ? Math.min(1f, Math.max(0f, (float) hp / maxHp)) : 0f;
        g2.setColor(new Color(180, 30, 30));
        g2.fillRect(x, barY, width, barH);
        g2.setColor(new Color(40, 180, 40));
        g2.fillRect(x, barY, (int) (width * pct), barH);
        g2.setColor(new Color(0, 0, 0, 120));
        g2.drawRect(x, barY, width, barH);
    }

    protected abstract void playDeathSound();

    // Accessors

    public boolean isBurning() {
        return burning;
    }

    public boolean isFrozen() {
        return frozen;
    }

    public boolean isElectrocuted() {
        return electrocuted;
    }

    public boolean isDead() {
        return hp <= 0;
    }

    public int getX() {
        return x;
    }

    public int getY() {
        return y;
    }

    protected int getSavedDx() {
        return savedDx;
    }

    public int getDx() {
        return dx;
    }

    public void setDx(int v) {
        dx = v;
    }

    public void setSolidObjectManager(SolidObjectManager mgr) {
        solidObjectManager = mgr;
    }

    public Rectangle2D.Double getBoundingRectangle() {
        return new Rectangle2D.Double(x, y, width, height);
    }
}

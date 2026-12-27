package game;

import entities.Player;
import entities.bullets.Bullet;
import entities.monsters.MiniSlime;
import entities.monsters.Monster;
import entities.monsters.SplitSlime;
import java.awt.geom.Rectangle2D;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import util.SoundManager;

// Everything that hurts monsters: bullets in flight and stomps
public class Combat {

    private static final int STOMP_DAMAGE = 40;

    private final Player player;
    private final List<Monster> activeMonsters; // shared with the session
    private final SoundManager soundManager = SoundManager.getInstance();
    private final ArrayList<Bullet> bullets = new ArrayList<>();
    private long lastShotTime;

    Combat(Player player, List<Monster> activeMonsters) {
        this.player = player;
        this.activeMonsters = activeMonsters;
    }

    List<Bullet> bullets() {
        return bullets;
    }

    void clearBullets() {
        bullets.clear();
    }

    // fires at a point in the world, if the current bullet has cooled down
    void shoot(int worldX, int worldY) {
        long now = System.currentTimeMillis();
        if (now - lastShotTime >= player.getCurrentCooldown()) {
            bullets.add(player.shoot(worldX, worldY));
            soundManager.playClip("shoot", false);
            lastShotTime = now;
        }
    }

    void stomp() {
        if (!player.isFalling())
            return;
        Rectangle2D.Double pr = player.getBoundingRectangle();
        int feetY = (int) (pr.y + pr.height);
        for (Monster m : activeMonsters) {
            if (m.isDead() || !m.canBeStomped())
                continue;

            Rectangle2D.Double mr = m.getBoundingRectangle();
            int topY = (int) mr.y;
            boolean hOverlap = pr.x + pr.width > mr.x && pr.x < mr.x + mr.width;
            boolean stompZone = feetY >= topY && feetY <= topY + 40;
            if (hOverlap && stompZone) {
                m.takeDamage(STOMP_DAMAGE);
                player.bounce();
                soundManager.playClip("hit", false);
                break;
            }
        }
    }

    void moveBullets() {
        Iterator<Bullet> bi = bullets.iterator();
        while (bi.hasNext()) {
            Bullet b = bi.next();
            b.move();
            if (!b.isActive()) {
                bi.remove();
                continue;
            }

            if (b.canHit() && tryConsumeBullet(b) && b.isRemovedOnHit())
                bi.remove();
        }
    }

    private boolean tryConsumeBullet(Bullet b) {
        Rectangle2D path = b.getSweptArea();

        for (Monster m : activeMonsters) {
            if (m.isDead())
                continue;

            if (m.blocks(b, path)) {
                b.deactivate(); // electric bullets are not removed by the caller
                return true;
            }

            if (m instanceof SplitSlime ss && ss.hitMiniSlime(b, activeMonsters) && !b.isPiercing())
                return true;

            if (path.intersects(m.getBoundingRectangle())) {
                b.onHit(m, activeMonsters);
                if (!b.isPiercing())
                    return true;
            }
        }
        return false;
    }

    void tickBulletEffects() {
        for (Bullet b : bullets)
            b.tickEffects();
        bullets.removeIf(Bullet::isFinished);
    }

    // adds the mini slimes left behind by any that have just split
    void spawnPendingMinis() {
        ArrayList<Monster> toAdd = new ArrayList<>();
        for (Monster m : activeMonsters) {
            if (m instanceof SplitSlime ss && !(m instanceof MiniSlime)) {
                List<MiniSlime> minis = ss.drainPendingMinis();
                for (MiniSlime mini : minis)
                    mini.sharedMonsterList = activeMonsters;
                toAdd.addAll(minis);
            }
        }
        activeMonsters.addAll(toAdd);
    }

    // clears away the dead and returns how many count as kills
    int removeDeadMonsters() {
        int kills = 0;
        Iterator<Monster> mi = activeMonsters.iterator();
        while (mi.hasNext()) {
            Monster m = mi.next();
            if (!m.isRemovable())
                continue;
            if (m.countsAsKill())
                kills++;
            mi.remove();
        }
        return kills;
    }
}

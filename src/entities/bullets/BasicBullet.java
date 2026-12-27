package entities.bullets;

import java.util.List;
import javax.swing.JPanel;
import entities.monsters.Monster;

// Standard shot, key 1
public class BasicBullet extends AnimatedBullet {
    public BasicBullet(JPanel panel, int xPos, int yPos) {
        super(panel, xPos, yPos, "images/bullets/bullet.png", 8, 80);
        damage = 25;
    }

    @Override
    public double getSpeed() {
        return 30;
    }

    @Override
    public void onHit(Monster target, List<Monster> allMonsters) {

        target.takeDamage(damage);
    }
}

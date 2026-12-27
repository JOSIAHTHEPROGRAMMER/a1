package game;

import entities.DamagePack;
import entities.HealthPack;
import entities.Player;
import entities.Treasure;
import java.awt.Color;
import java.awt.geom.Rectangle2D;
import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;
import java.util.Set;
import util.SoundManager;
import world.Mode;
import world.WorldConfig;

// The underground: health packs, damage upgrades and the coins that buy them
public class Supplies {

    // positions as a fraction of the world width
    private static final double[] HEALTH_SPOTS = { 0.10, 0.33, 0.60, 0.87 };
    private static final double BRONZE_SPOT = 0.22, SILVER_SPOT = 0.50, GOLD_SPOT = 0.78;

    private final Mode mode;
    private final Player player;
    private final Treasure treasure;
    private final Notifier notifier;
    private final SoundManager soundManager = SoundManager.getInstance();

    private final ArrayList<HealthPack> healthPacks = new ArrayList<>();
    private final ArrayList<DamagePack> damagePacks = new ArrayList<>();
    private int healthPackRespawnTimer;
    private int coins;

    Supplies(Mode mode, Player player, Treasure treasure, Notifier notifier) {
        this.mode = mode;
        this.player = player;
        this.treasure = treasure;
        this.notifier = notifier;
        spawnHealthPacks();
        spawnDamagePacks();
    }

    private void spawnHealthPacks() {
        healthPacks.clear();
        int packY = WorldConfig.FLOOR_Y - HealthPack.SIZE - 8;
        for (double spot : HEALTH_SPOTS)
            healthPacks.add(new HealthPack((int) (WorldConfig.WORLD_W * spot), packY, mode.healAmount));
    }

    private void spawnDamagePacks() {
        addDamagePack(BRONZE_SPOT, DamagePack.Tier.BRONZE);
        addDamagePack(SILVER_SPOT, DamagePack.Tier.SILVER);
        addDamagePack(GOLD_SPOT, DamagePack.Tier.GOLD);
    }

    private void addDamagePack(double spot, DamagePack.Tier tier) {
        int packY = WorldConfig.FLOOR_Y - DamagePack.SIZE - 8;
        damagePacks.add(new DamagePack((int) (WorldConfig.WORLD_W * spot), packY, tier, mode.packCost));
    }

    // picks up or buys whatever the player is standing on
    void collect() {
        Rectangle2D.Double playerRect = player.getBoundingRectangle();
        collectHealthPacks(playerRect);
        buyDamagePacks(playerRect);
    }

    private void collectHealthPacks(Rectangle2D.Double playerRect) {
        for (HealthPack pack : healthPacks) {
            if (pack.checkCollision(playerRect)) {
                treasure.heal(pack.getHealAmount());
                notifier.showMessage("+" + pack.getHealAmount() + " Treasure HP!", new Color(80, 255, 120));
                soundManager.playClip("heal", false);
            }
        }
        healthPacks.removeIf(HealthPack::isCollected);
    }

    private void buyDamagePacks(Rectangle2D.Double playerRect) {
        for (DamagePack pack : damagePacks) {
            if (pack.isPurchased())
                continue;
            if (pack.tryPurchase(playerRect, coins)) {
                coins -= pack.getCost();
                player.applyDamageBuff(pack.getBuffMultiplier());
                int pct = Math.round((pack.getBuffMultiplier() - 1f) * 100);
                notifier.showMessage("Damage +" + pct + "%!  (" + pack.getCost() + " coins spent)",
                        new Color(255, 215, 0));
                soundManager.playClip("heal", false);
            }
        }
    }

    // health packs come back a while after the last one is taken
    void tickRespawns() {
        if (!healthPacks.isEmpty()) {
            healthPackRespawnTimer = 0;
            return;
        }
        healthPackRespawnTimer++;
        if (healthPackRespawnTimer >= mode.healthPackRespawn) {
            spawnHealthPacks();
            healthPackRespawnTimer = 0;
        }
    }

    public int packRespawnSeconds() {
        if (!healthPacks.isEmpty() || healthPackRespawnTimer <= 0)
            return 0;
        return (mode.healthPackRespawn - healthPackRespawnTimer) / 20 + 1;
    }

    void earn(int amount) {
        coins += amount;
    }

    public int coins() {
        return coins;
    }

    public List<HealthPack> healthPacks() {
        return healthPacks;
    }

    public List<DamagePack> damagePacks() {
        return damagePacks;
    }

    Set<DamagePack.Tier> upgrades() {
        Set<DamagePack.Tier> upgrades = EnumSet.noneOf(DamagePack.Tier.class);
        for (DamagePack pack : damagePacks) {
            if (pack.isPurchased())
                upgrades.add(pack.getTier());
        }
        return upgrades;
    }

    // coins and upgrades carried over from a saved game
    void restore(int savedCoins, Set<DamagePack.Tier> upgrades) {
        coins = savedCoins;
        for (DamagePack pack : damagePacks) {
            if (upgrades.contains(pack.getTier())) {
                pack.markPurchased();
                player.applyDamageBuff(pack.getBuffMultiplier());
            }
        }
    }
}

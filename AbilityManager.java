package eu.codexe.trimssmp;

import org.bukkit.Location;
import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.entity.Player;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;

import java.util.Map;

public final class AbilityManager {
    private final TrimsSMP plugin;

    public AbilityManager(TrimsSMP plugin) { this.plugin = plugin; }

    /** Returns remaining cooldown in seconds, or 0 if ready. */
    public long remaining(PlayerData d, int cooldownSeconds) {
        long elapsed = System.currentTimeMillis() - d.lastAbilityMillis();
        long left = cooldownSeconds * 1000L - elapsed;
        return left <= 0 ? 0 : (left + 999) / 1000;
    }

    /** Triggers the player's trim ability if it's off cooldown. */
    public void activate(Player p, PlayerData d) {
        TrimType trim = d.trim();
        int cd = plugin.trimCooldown(trim);
        long left = remaining(d, cd);
        if (left > 0) {
            plugin.msg(p, plugin.msgRaw("ability-cooldown").replace("%time%", String.valueOf(left)));
            plugin.playSound(p, "cooldown");
            return;
        }
        d.setLastAbilityMillis(System.currentTimeMillis());
        run(p, trim);
        plugin.playSound(p, "ability");
        plugin.msg(p, plugin.msgRaw("ability-used").replace("%trim%", trim.display()));
    }

    private void run(Player p, TrimType trim) {
        Location loc = p.getLocation().add(0, 1, 0);
        switch (trim) {
            case SENTRY -> {
                p.addPotionEffect(new PotionEffect(PotionEffectType.RESISTANCE, 100, 0));
                p.getWorld().spawnParticle(Particle.ENCHANT, loc, 30, 0.5, 0.5, 0.5, 0.1);
            }
            case DUNE -> {
                p.addPotionEffect(new PotionEffect(PotionEffectType.SLOWNESS, 60, 0));
                p.getWorld().spawnParticle(Particle.BLOCK, loc, 40, 1, 0.5, 1, 0.1, org.bukkit.Material.SAND.createBlockData());
            }
            case COAST -> {
                p.addPotionEffect(new PotionEffect(PotionEffectType.DOLPHINS_GRACE, 100, 0));
                p.getWorld().spawnParticle(Particle.SPLASH, loc, 40, 0.5, 0.5, 0.5, 0.1);
            }
            case WILD -> {
                p.addPotionEffect(new PotionEffect(PotionEffectType.SPEED, 100, 0));
                p.getWorld().spawnParticle(Particle.HAPPY_VILLAGER, loc, 30, 0.5, 0.5, 0.5, 0.1);
            }
            case WARD -> {
                p.addPotionEffect(new PotionEffect(PotionEffectType.ABSORPTION, 100, 0));
                p.getWorld().spawnParticle(Particle.END_ROD, loc, 30, 0.5, 0.5, 0.5, 0.05);
            }
            case EYE -> {
                p.addPotionEffect(new PotionEffect(PotionEffectType.NIGHT_VISION, 300, 0));
                p.getWorld().spawnParticle(Particle.GLOW, loc, 30, 0.5, 0.5, 0.5, 0.05);
            }
            case VEX -> {
                p.addPotionEffect(new PotionEffect(PotionEffectType.STRENGTH, 100, 0));
                p.getWorld().spawnParticle(Particle.SMOKE, loc, 25, 0.5, 0.5, 0.5, 0.05);
            }
            case TIDE -> {
                p.addPotionEffect(new PotionEffect(PotionEffectType.WATER_BREATHING, 200, 0));
                p.getWorld().spawnParticle(Particle.BUBBLE, loc, 30, 0.5, 0.5, 0.5, 0.1);
            }
            case SNOUT -> {
                p.addPotionEffect(new PotionEffect(PotionEffectType.NAUSEA, 60, 0));
                p.getWorld().spawnParticle(Particle.SPORE_BLOSSOM_AIR, loc, 25, 0.5, 0.5, 0.5, 0.05);
            }
            case RIB -> {
                p.addPotionEffect(new PotionEffect(PotionEffectType.REGENERATION, 60, 0));
                p.getWorld().spawnParticle(Particle.HEART, loc, 10, 0.5, 0.5, 0.5, 0.05);
            }
            case SPIRE -> {
                p.addPotionEffect(new PotionEffect(PotionEffectType.JUMP_BOOST, 100, 1));
                p.getWorld().spawnParticle(Particle.CLOUD, loc, 25, 0.5, 0.5, 0.5, 0.05);
            }
            case WAYFINDER -> {
                p.addPotionEffect(new PotionEffect(PotionEffectType.GLOWING, 200, 0));
                p.getWorld().spawnParticle(Particle.FIREWORK, loc, 20, 0.5, 0.5, 0.5, 0.05);
            }
            case SHAPER -> {
                p.addPotionEffect(new PotionEffect(PotionEffectType.HASTE, 100, 1));
                p.getWorld().spawnParticle(Particle.CRIT, loc, 25, 0.5, 0.5, 0.5, 0.1);
            }
            case SILENCE -> {
                p.addPotionEffect(new PotionEffect(PotionEffectType.INVISIBILITY, 80, 0));
                p.getWorld().spawnParticle(Particle.SMOKE, loc, 20, 0.5, 0.5, 0.5, 0.02);
            }
            case RAISER -> {
                p.addPotionEffect(new PotionEffect(PotionEffectType.STRENGTH, 100, 0));
                p.addPotionEffect(new PotionEffect(PotionEffectType.RESISTANCE, 100, 0));
                p.getWorld().spawnParticle(Particle.FLAME, loc, 25, 0.5, 0.5, 0.5, 0.05);
            }
            case HOST -> {
                p.addPotionEffect(new PotionEffect(PotionEffectType.REGENERATION, 100, 1));
                p.addPotionEffect(new PotionEffect(PotionEffectType.ABSORPTION, 200, 1));
                p.getWorld().spawnParticle(Particle.TOTEM_OF_UNDYING, loc, 40, 0.5, 0.5, 0.5, 0.2);
            }
            case FLOW -> {
                p.addPotionEffect(new PotionEffect(PotionEffectType.SPEED, 120, 1));
                p.getWorld().spawnParticle(Particle.DRIPPING_WATER, loc, 30, 0.5, 0.5, 0.5, 0.05);
            }
            case BOLT -> {
                p.addPotionEffect(new PotionEffect(PotionEffectType.SPEED, 80, 2));
                p.addPotionEffect(new PotionEffect(PotionEffectType.JUMP_BOOST, 80, 1));
                p.getWorld().spawnParticle(Particle.ELECTRIC_SPARK, loc, 40, 0.5, 0.5, 0.5, 0.2);
            }
        }
    }
}
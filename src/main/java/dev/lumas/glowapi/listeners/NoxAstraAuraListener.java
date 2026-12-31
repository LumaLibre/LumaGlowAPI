package dev.lumas.glowapi.listeners;

import dev.lumas.core.annotation.Autowire;
import dev.lumas.core.annotation.Register;
import dev.lumas.glowapi.LumaGlowAPI;
import dev.lumas.glowapi.effect.EffectPreset;
import dev.lumas.glowapi.model.GlowColorManager;
import dev.lumas.glowapi.model.GlowStyle;
import dev.lumas.glowapi.pixel.NoxAstraShards;
import dev.lumas.glowapi.pixel.Pixel;
import dev.lumas.glowapi.pixel.PixelArt;
import dev.lumas.glowapi.pixel.PixelFrame;
import io.papermc.paper.threadedregions.scheduler.ScheduledTask;
import org.bukkit.Bukkit;
import org.bukkit.Color;
import org.bukkit.GameMode;
import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.potion.PotionEffectType;
import org.bukkit.util.Vector;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ThreadLocalRandom;

@Register(Autowire.LISTENER)
public class NoxAstraAuraListener implements Listener {

    private static final Map<UUID, ScheduledTask> AURAS = new ConcurrentHashMap<>();

    private static final long PERIOD = 3L;
    private static final int SPARKLE_EVERY = 2;
    private static final int SHARD_EVERY = 14;
    private static final double EMBER_CHANCE = 0.55;
    private static final int BLOOM_TICKS = 3;
    private static final int SPARKLE_HOLD = 5;
    private static final int SHARD_HOLD = 8;
    private static final int FOLD_TICKS = 3;
    private static final double TILT = 0.3;
    private static final double NEAR = 0.8;
    private static final double FAR = 1.5;
    private static final double LOW = 0.3;
    private static final double HIGH = 2.0;
    private static final double EMBER_NEAR = 0.3;
    private static final double EMBER_FAR = 1.1;
    private static final double EMBER_RISE = 0.9;
    private static final double EMBER_SWAY = 0.2;
    private static final double VIEW_DISTANCE = 32.0;

    private record View(Player viewer, PixelFrame frame) {
    }

    public NoxAstraAuraListener() {
        Bukkit.getOnlinePlayers().forEach(NoxAstraAuraListener::attend);
    }

    @EventHandler
    public void onPlayerJoin(PlayerJoinEvent event) {
        attend(event.getPlayer());
    }

    @EventHandler
    public void onPlayerQuit(PlayerQuitEvent event) {
        ScheduledTask task = AURAS.remove(event.getPlayer().getUniqueId());
        if (task != null) {
            task.cancel();
        }
    }

    private static void attend(Player player) {
        UUID uuid = player.getUniqueId();
        int[] beat = {0};
        ScheduledTask task = player.getScheduler().runAtFixedRate(
                LumaGlowAPI.getInstance(),
                t -> pulse(player, beat[0]++),
                () -> AURAS.remove(uuid),
                PERIOD,
                PERIOD
        );
        if (task == null) {
            return;
        }
        ScheduledTask former = AURAS.put(uuid, task);
        if (former != null) {
            former.cancel();
        }
    }

    private static boolean shrouded(Player player) {
        if (!player.isGlowing() || player.isDead() || player.getGameMode() == GameMode.SPECTATOR) {
            return false;
        }
        if (player.hasPotionEffect(PotionEffectType.INVISIBILITY)) {
            return false;
        }
        GlowColorManager manager = GlowColorManager.getInstanceOrNull();
        if (manager == null) {
            return false;
        }
        return manager.getStyle(player) instanceof GlowStyle.Effect effect
                && (effect.preset() == EffectPreset.NOX_ASTRA || effect.preset() == EffectPreset.NEO_NOX_ASTRA);
    }

    private static void pulse(Player player, int beat) {
        if (!shrouded(player)) {
            return;
        }
        Location feet = player.getLocation();
        World world = feet.getWorld();
        ThreadLocalRandom random = ThreadLocalRandom.current();
        List<Player> viewers = List.copyOf(feet.getNearbyPlayers(VIEW_DISTANCE));

        if (random.nextDouble() < EMBER_CHANCE) {
            ember(world, viewers, feet, random);
        }
        if (beat % SHARD_EVERY == 0) {
            List<List<Pixel>> shards = NoxAstraShards.SHARDS;
            flourish(player, world, viewers, around(feet, random), shards.get(random.nextInt(shards.size())), SHARD_HOLD);
        } else if (beat % SPARKLE_EVERY == 0) {
            List<List<Pixel>> sparkles = NoxAstraShards.SPARKLES;
            flourish(player, world, viewers, around(feet, random), sparkles.get(random.nextInt(sparkles.size())), SPARKLE_HOLD);
        }
    }

    private static Vector around(Location feet, ThreadLocalRandom random) {
        double turn = random.nextDouble(2 * Math.PI);
        Vector out = new Vector(Math.cos(turn), random.nextDouble(-TILT, TILT), Math.sin(turn)).normalize();
        return feet.toVector()
                .add(new Vector(0.0, random.nextDouble(LOW, HIGH), 0.0))
                .add(out.multiply(random.nextDouble(NEAR, FAR)));
    }

    private static void ember(World world, List<Player> viewers, Location feet, ThreadLocalRandom random) {
        double turn = random.nextDouble(2 * Math.PI);
        double reach = random.nextDouble(EMBER_NEAR, EMBER_FAR);
        Vector from = feet.toVector().add(new Vector(Math.cos(turn) * reach, random.nextDouble(0.5), Math.sin(turn) * reach));
        Vector to = from.clone().add(new Vector(
                random.nextDouble(-EMBER_SWAY, EMBER_SWAY),
                random.nextDouble(EMBER_RISE * 0.5, EMBER_RISE),
                random.nextDouble(-EMBER_SWAY, EMBER_SWAY)
        ));
        List<Color> colors = NoxAstraShards.EMBERS;
        PixelArt.spawnPixel(world, viewers, from, to, colors.get(random.nextInt(colors.size())), random.nextInt(18, 27));
    }

    private static void flourish(Player player, World world, List<Player> viewers, Vector at, List<Pixel> shape, int hold) {
        List<View> views = new ArrayList<>();
        for (Player viewer : viewers) {
            Vector sight = at.clone().subtract(viewer.getEyeLocation().toVector());
            if (sight.lengthSquared() < 1.0e-4) {
                continue;
            }
            View view = new View(viewer, PixelFrame.facing(sight.normalize().toVector3f()));
            views.add(view);
            for (Pixel pixel : shape) {
                PixelArt.spawnPixel(world, List.of(viewer), at, at.clone().add(view.frame().offset(pixel)), pixel.color(), BLOOM_TICKS);
            }
        }
        if (views.isEmpty()) {
            return;
        }

        later(player, BLOOM_TICKS, () -> {
            for (View view : watching(views, world)) {
                PixelArt.spawnPixels(world, List.of(view.viewer()), shape, view.frame(), at, at, hold);
            }
        });
        later(player, BLOOM_TICKS + hold, () -> {
            for (View view : watching(views, world)) {
                for (Pixel pixel : shape) {
                    PixelArt.spawnPixel(world, List.of(view.viewer()), at.clone().add(view.frame().offset(pixel)), at, pixel.color(), FOLD_TICKS);
                }
            }
        });
    }

    private static List<View> watching(List<View> views, World world) {
        return views.stream().filter(view -> view.viewer().isOnline() && view.viewer().getWorld() == world).toList();
    }

    private static void later(Player player, long delay, Runnable task) {
        player.getScheduler().runDelayed(LumaGlowAPI.getInstance(), t -> task.run(), null, delay);
    }
}

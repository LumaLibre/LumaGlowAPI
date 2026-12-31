package dev.lumas.glowapi.pixel;

import org.bukkit.Color;
import org.bukkit.Particle;
import org.bukkit.World;
import org.bukkit.entity.Player;
import org.bukkit.util.Vector;
import org.jetbrains.annotations.NotNull;

import java.util.List;

public final class PixelArt {

    private static final double SPARK_START = 0.15;
    private static final double SPARK_TAIL = 0.07;

    private PixelArt() {
    }

    public static void spawnPixel(@NotNull World world, @NotNull List<Player> viewers, @NotNull Vector from, @NotNull Vector to, @NotNull Color color, int ticks) {
        world.spawnParticle(Particle.TRAIL, viewers, null, from.getX(), from.getY(), from.getZ(), 1, 0.0, 0.0, 0.0, 0.0,
                new Particle.Trail(to.toLocation(world), color, ticks), true);
    }

    public static void spawnPixels(@NotNull World world, @NotNull List<Player> viewers, @NotNull List<Pixel> pixels, @NotNull PixelFrame frame,
                                   @NotNull Vector from, @NotNull Vector to, int ticks) {
        for (Pixel pixel : pixels) {
            Vector offset = frame.offset(pixel);
            spawnPixel(world, viewers, from.clone().add(offset), to.clone().add(offset), pixel.color(), ticks);
        }
    }

    public static void spawnSparks(@NotNull World world, @NotNull List<Player> viewers, @NotNull Vector at, @NotNull List<Spark> sparks) {
        for (Spark spark : sparks) {
            Vector reach = Vector.fromJOML(spark.reach());
            Vector tail = reach.clone().normalize().multiply(SPARK_TAIL);
            Vector from = at.clone().add(reach.clone().multiply(SPARK_START));
            Vector to = at.clone().add(reach);
            spawnPixel(world, viewers, from, to, spark.color(), spark.ticks() + 1);
            spawnPixel(world, viewers, from.clone().subtract(tail), to.clone().subtract(tail), spark.color(), spark.ticks() + 1);
        }
    }
}

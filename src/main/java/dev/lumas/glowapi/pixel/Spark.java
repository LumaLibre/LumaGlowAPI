package dev.lumas.glowapi.pixel;

import org.bukkit.Color;
import org.jetbrains.annotations.NotNull;
import org.joml.Vector3f;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

public record Spark(@NotNull Vector3f reach, @NotNull Color color, int ticks) {

    public static @NotNull List<Spark> scatter(@NotNull Random random, int count, float near, float far, int quick, int slow, @NotNull List<Color> colors) {
        List<Spark> sparks = new ArrayList<>(count);
        for (int i = 0; i < count; i++) {
            float rise = random.nextFloat() * 2f - 1f;
            float turn = random.nextFloat() * (float) (2 * Math.PI);
            float flat = (float) Math.sqrt(1f - rise * rise);
            Vector3f reach = new Vector3f(flat * (float) Math.cos(turn), rise, flat * (float) Math.sin(turn))
                    .mul(near + (far - near) * random.nextFloat());
            sparks.add(new Spark(reach, colors.get(random.nextInt(colors.size())), random.nextInt(quick, slow)));
        }
        return List.copyOf(sparks);
    }
}

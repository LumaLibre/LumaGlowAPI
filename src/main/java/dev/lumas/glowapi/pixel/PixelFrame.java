package dev.lumas.glowapi.pixel;

import org.bukkit.util.Vector;
import org.jetbrains.annotations.NotNull;
import org.joml.Vector3f;

public final class PixelFrame {

    private final Vector right;
    private final Vector up;

    private PixelFrame(Vector right, Vector up) {
        this.right = right;
        this.up = up;
    }

    public @NotNull Vector offset(@NotNull Pixel pixel) {
        return right.clone().multiply(pixel.x()).add(up.clone().multiply(pixel.y()));
    }

    public static @NotNull PixelFrame upright(float yaw) {
        return new PixelFrame(Vector.fromJOML(new Vector3f(1f, 0f, 0f).rotateY(yaw)), new Vector(0, 1, 0));
    }

    public static @NotNull PixelFrame facing(@NotNull Vector3f heading) {
        Vector3f side = side(heading);
        Vector3f up = new Vector3f(side).cross(heading).normalize();
        return new PixelFrame(Vector.fromJOML(side), Vector.fromJOML(up));
    }

    public static @NotNull PixelFrame along(@NotNull Vector3f heading) {
        return new PixelFrame(Vector.fromJOML(side(heading)), Vector.fromJOML(heading));
    }

    private static Vector3f side(Vector3f heading) {
        Vector3f side = new Vector3f(heading).cross(0f, 1f, 0f);
        if (side.lengthSquared() < 1.0e-4f) {
            side.set(1f, 0f, 0f);
        }
        return side.normalize();
    }
}

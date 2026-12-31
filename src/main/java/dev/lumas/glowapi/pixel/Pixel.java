package dev.lumas.glowapi.pixel;

import org.bukkit.Color;
import org.jetbrains.annotations.NotNull;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

public record Pixel(float x, float y, @NotNull Color color) {

    public static final float SIZE = 0.065f;

    public static @NotNull List<Pixel> parse(@NotNull List<String> rows, @NotNull Map<Character, Color> palette, int base, float size) {
        List<Pixel> pixels = new ArrayList<>();
        for (int row = 0; row < rows.size(); row++) {
            String line = rows.get(row);
            for (int column = 0; column < line.length(); column++) {
                Color color = palette.get(line.charAt(column));
                if (color != null) {
                    pixels.add(new Pixel((column - line.length() / 2) * size, (base - row) * size, color));
                }
            }
        }
        return List.copyOf(pixels);
    }

    public static @NotNull List<Pixel> parse(@NotNull List<String> rows, @NotNull Map<Character, Color> palette) {
        return parse(rows, palette, rows.size() - 1, SIZE);
    }
}

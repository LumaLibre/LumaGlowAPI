package dev.lumas.glowapi.pixel;

import org.bukkit.Color;

import java.util.List;
import java.util.Map;

public final class NoxAstraShards {

    public static final Color HOT = Color.fromRGB(255, 214, 214);
    public static final Color TIP = Color.fromRGB(240, 60, 70);
    public static final Color BLOOD = Color.fromRGB(180, 16, 24);
    public static final Color PLUM = Color.fromRGB(124, 8, 82);
    public static final Color DUSK = Color.fromRGB(87, 0, 58);

    public static final List<Color> EMBERS = List.of(TIP, TIP, BLOOD, PLUM);

    private static final Map<Character, Color> PALETTE = Map.of('h', HOT, 'w', TIP, 'b', BLOOD, 'r', PLUM, 'c', DUSK);

    public static final List<List<Pixel>> SPARKLES = List.of(
            shape(
                    ".w.",
                    "whw",
                    ".w."
            ),
            shape(
                    "..w..",
                    "..w..",
                    "wwhww",
                    "..w..",
                    "..w.."
            ),
            shape(
                    "...b...",
                    "...w...",
                    "..rwr..",
                    "bwwhwwb",
                    "..rwr..",
                    "...w...",
                    "...b..."
            ),
            shape(
                    "..w..",
                    ".b.b.",
                    "w.h.w",
                    ".b.b.",
                    "..w.."
            )
    );

    public static final List<List<Pixel>> SHARDS = List.of(
            shape(
                    "....b....",
                    "....w....",
                    "....w....",
                    "...rwr...",
                    "bwwwhwwwb",
                    "...rwr...",
                    "....w....",
                    "....w....",
                    "....b...."
            ),
            shape(
                    "...w...",
                    "...w...",
                    "..wbw..",
                    "..wbw..",
                    ".wbrbw.",
                    ".wr.rw.",
                    "wb...bw",
                    "b.....b",
                    "r.....r"
            ),
            shape(
                    "..bbb..",
                    ".b.r.b.",
                    "b..r..b",
                    "brrhrrb",
                    "b..r..b",
                    ".b.r.b.",
                    "..bbb.."
            )
    );

    private NoxAstraShards() {
    }

    private static List<Pixel> shape(String... rows) {
        return Pixel.parse(List.of(rows), PALETTE, rows.length / 2, Pixel.SIZE);
    }
}

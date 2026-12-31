package dev.lumas.glowapi.pack;

import dev.lumas.glowapi.effect.GradientPalette;
import dev.lumas.glowapi.effect.HazeTint;
import net.kyori.adventure.key.Key;
import net.kyori.adventure.text.Component;
import org.jetbrains.annotations.NotNull;
import team.unnamed.creative.ResourcePack;
import team.unnamed.creative.base.CubeFace;
import team.unnamed.creative.base.Writable;
import team.unnamed.creative.metadata.overlays.OverlayEntry;
import team.unnamed.creative.metadata.overlays.OverlaysMeta;
import team.unnamed.creative.metadata.pack.PackFormat;
import team.unnamed.creative.model.Element;
import team.unnamed.creative.model.ElementFace;
import team.unnamed.creative.model.Model;
import team.unnamed.creative.model.ModelTexture;
import team.unnamed.creative.model.ModelTextures;
import team.unnamed.creative.texture.Texture;
import team.unnamed.creative.texture.TextureUV;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.function.ToIntFunction;

public final class GlowPack {

    public static final String NAMESPACE = "lumaglowapi";

    private static final int PACK_FORMAT = 88;
    private static final int MIN_FORMAT = 75;

    private static final int MAX_FORMAT = 199;

    private static final int SPIRV_FORMAT = 97;
    private static final String SPIRV_OVERLAY = "spirv";

    private static final int TRIANGLE_FORMAT = 104;
    private static final String TRIANGLE_OVERLAY = "screentriangle";
    private static final String QUAD_SHADER = "minecraft:core/screenquad";
    private static final String TRIANGLE_SHADER = "minecraft:core/screentriangle";
    private static final String POST_EFFECT = "assets/minecraft/post_effect/entity_outline.json";

    private static final int MARKER_ALPHA = 5;
    private static final float SPATIAL_MARKER_MODEL_HALF_WIDTH = 0.0625f;

    private static final String RESOURCE_ROOT = "pack/";

    private static final String PALETTE_TOKEN = "//__GRADIENT_PALETTE__";

    private static final String DEBUG_TOKEN = "//__DEBUG__";

    private static final String HAZE_TOKEN = "//__HAZE_TINTS__";

    private GlowPack() {
    }

    public static @NotNull ResourcePack build(@NotNull ClassLoader resources, @NotNull GradientPalette gradients,
                                             boolean debug) {
        return build(resources, gradients, debug, false);
    }

    public static @NotNull ResourcePack build(@NotNull ClassLoader resources, @NotNull GradientPalette gradients,
                                             boolean debug, boolean spatial) {
        ResourcePack pack = ResourcePack.resourcePack();
        pack.packMeta(PackFormat.format(PACK_FORMAT, MIN_FORMAT, MAX_FORMAT),
                Component.text("LumaGlowAPI - shader glow effects"));

        Key textureKey = Key.key(NAMESPACE, "item/marker.png");
        Key textureRef = Key.key(NAMESPACE, "item/marker");
        pack.texture(Texture.texture(textureKey, Writable.bytes(markerPng())));

        if (spatial) {
            for (int code = 0; code < 32; code++) {
                addMarkerModel(pack, textureRef, "marker_" + code, code);
                pack.unknownFile("assets/" + NAMESPACE + "/items/marker_" + code + ".json",
                        Writable.stringUtf8("{\"model\":{\"type\":\"minecraft:model\",\"model\":\""
                                + NAMESPACE + ":item/marker_" + code + "\"}}"));
            }
            addMarkerModel(pack, textureRef, "marker", 15);
        } else {
            addMarkerModel(pack, textureRef, "marker", -1);
        }
        bundled(pack, resources, "assets/" + NAMESPACE + "/items/marker.json", "items/marker.json");

        String variantRoot = spatial ? "spatial/" : "";
        String postEffect = read(resources, RESOURCE_ROOT + variantRoot + "post_effect/entity_outline.json");
        if (!postEffect.contains(QUAD_SHADER)) {
            throw new IllegalStateException("Bundled entity_outline.json no longer uses " + QUAD_SHADER);
        }
        pack.unknownFile(POST_EFFECT, Writable.stringUtf8(postEffect));
        pack.unknownFile(TRIANGLE_OVERLAY + "/" + POST_EFFECT,
                Writable.stringUtf8(postEffect.replace(QUAD_SHADER, TRIANGLE_SHADER)));

        String palette = paletteGlsl(gradients);
        Map<String, String> snippets = new HashMap<>();
        for (String[] shader : SHADERS) {
            String source = read(resources, RESOURCE_ROOT + variantRoot + shader[0])
                    .replace(PALETTE_TOKEN, palette)
                    .replace(DEBUG_TOKEN, debug ? "#define GLOW_DEBUG 1" : "");
            pack.unknownFile(shader[1], Writable.stringUtf8(expand(source, Dialect.LEGACY, resources, snippets)));

            pack.unknownFile(SPIRV_OVERLAY + "/" + shader[1],
                    Writable.stringUtf8(expand(source, Dialect.SPIRV, resources, snippets)));
        }
        String haze = hazeGlsl();
        for (String[] shader : SHARED_SHADERS) {
            String source = read(resources, RESOURCE_ROOT + shader[0]);
            // The token can sit in a snippet, so it is replaced after the snippets are expanded.
            pack.unknownFile(shader[1], Writable.stringUtf8(
                    expand(source, Dialect.LEGACY, resources, snippets).replace(HAZE_TOKEN, haze)));
            pack.unknownFile(SPIRV_OVERLAY + "/" + shader[1], Writable.stringUtf8(
                    expand(source, Dialect.SPIRV, resources, snippets).replace(HAZE_TOKEN, haze)));
        }
        pack.overlaysMeta(OverlaysMeta.of(
                OverlayEntry.of(PackFormat.format(SPIRV_FORMAT, SPIRV_FORMAT, MAX_FORMAT), SPIRV_OVERLAY),
                OverlayEntry.of(PackFormat.format(TRIANGLE_FORMAT, TRIANGLE_FORMAT, MAX_FORMAT), TRIANGLE_OVERLAY)));
        return pack;
    }

    private static void addMarkerModel(ResourcePack pack, Key texture, String name, int code) {
        List<Element> cells = new ArrayList<>();
        int count = code < 0 ? 1 : 27;
        for (int sample = 0; sample < count; sample++) {
            // Four texels carry the face corners explicitly. Do not encode metadata in
            // sub-texel UV fractions or infer corners from the client's vertex order.
            float u = sample * 0.5f;
            float v = Math.max(code, 0) * 0.5f;
            TextureUV uv = TextureUV.uv((u + 0.0625f) / 16f, (v + 0.0625f) / 16f,
                    (u + 0.4375f) / 16f, (v + 0.4375f) / 16f);
            ElementFace face = ElementFace.face().uv(uv).texture("#0").build();
            float halfWidth = code < 0 ? 1f : SPATIAL_MARKER_MODEL_HALF_WIDTH;
            cells.add(Element.element().from(8f - halfWidth, code < 0 ? 7f : 8f, 8f - halfWidth)
                    .to(8f + halfWidth, code < 0 ? 9f : 8f, 8f + halfWidth)
                    .faces(Map.of(CubeFace.UP, face)).build());
        }
        pack.model(Model.model().key(Key.key(NAMESPACE, "item/" + name))
                .textures(ModelTextures.builder().variables(Map.of("0", ModelTexture.ofKey(texture)))
                        .particle(ModelTexture.ofKey(texture)).build())
                .elements(cells).build());
    }

    private static final String[][] SHADERS = {
            {"shaders/core/rendertype_outline.vsh", "assets/minecraft/shaders/core/rendertype_outline.vsh"},
            {"shaders/core/rendertype_outline.fsh", "assets/minecraft/shaders/core/rendertype_outline.fsh"},
            {"shaders/post/glow_table.fsh", "assets/" + NAMESPACE + "/shaders/post/glow_table.fsh"},
            {"shaders/post/glow_resolve.fsh", "assets/" + NAMESPACE + "/shaders/post/glow_resolve.fsh"},
    };

    /** The haze post passes, identical in the ordinary and the spatial pack. */
    private static final String[][] SHARED_SHADERS = {
            {"shaders/post/haze_mask.fsh", "assets/" + NAMESPACE + "/shaders/post/haze_mask.fsh"},
            {"shaders/post/haze_clean.fsh", "assets/" + NAMESPACE + "/shaders/post/haze_clean.fsh"},
            {"shaders/post/haze_cells.fsh", "assets/" + NAMESPACE + "/shaders/post/haze_cells.fsh"},
            {"shaders/post/haze_reach.fsh", "assets/" + NAMESPACE + "/shaders/post/haze_reach.fsh"},
            {"shaders/post/haze.fsh", "assets/" + NAMESPACE + "/shaders/post/haze.fsh"},
    };

    private enum Dialect {

        LEGACY,

        SPIRV
    }

    private static String expand(String source, Dialect dialect, ClassLoader loader,
                                 Map<String, String> snippets) {
        StringBuilder out = new StringBuilder(source.length() + 256);
        for (String line : source.split("\n", -1)) {
            String directive = line.strip();
            if (!directive.startsWith("//!")) {
                out.append(line).append('\n');
                continue;
            }
            directive = directive.substring(3);

            String trailing = "";
            int comment = directive.indexOf("//");
            if (comment >= 0) {
                trailing = "  " + directive.substring(comment);
                directive = directive.substring(0, comment).strip();
            }

            String[] parts = directive.split("\\s+");
            switch (parts[0]) {
                case "version" -> {
                    out.append("#version 330\n");
                    if (dialect == Dialect.SPIRV) {
                        out.append("#extension GL_ARB_separate_shader_objects : require\n");
                    }
                    out.append("#define GLOW_VERTEX_ID ")
                            .append(dialect == Dialect.SPIRV ? "gl_VertexIndex" : "gl_VertexID")
                            .append('\n');
                }
                case "import" -> out.append(dialect == Dialect.SPIRV ? "#include" : "#moj_import")
                        .append(" <minecraft:").append(parts[1]).append(".glsl>\n");

                case "snippet" -> out.append(snippets.computeIfAbsent(parts[1],
                        name -> read(loader, RESOURCE_ROOT + "shaders/include/" + name + ".glsl")));
                case "in", "out" -> {
                    if (dialect == Dialect.SPIRV) {
                        out.append("layout(location = ").append(Integer.parseInt(parts[1])).append(") ");
                    }
                    int typeIndex = 2;
                    if (parts[typeIndex].equals("flat")) {
                        out.append("flat ");
                        typeIndex++;
                    }
                    out.append(parts[0]);
                    for (int i = typeIndex; i < parts.length; i++) {
                        out.append(' ').append(parts[i]);
                    }
                    out.append(';').append(trailing).append('\n');
                }
                default -> throw new IllegalStateException("Unknown shader directive: " + line);
            }
        }
        return out.toString();
    }

    private static String paletteGlsl(GradientPalette palette) {
        List<GradientPalette.Gradient> gradients = palette.all();

        StringBuilder stops = new StringBuilder();
        StringBuilder starts = new StringBuilder();
        StringBuilder speeds = new StringBuilder();
        int offset = 0;
        for (GradientPalette.Gradient gradient : gradients) {
            starts.append(starts.isEmpty() ? "" : ", ").append(offset);
            speeds.append(speeds.isEmpty() ? "" : ", ")
                    .append(String.format(Locale.ROOT, "%.4f", gradient.speed()));
            for (int rgb : gradient.stops()) {
                stops.append(stops.isEmpty() ? "" : ",\n        ").append(vec3(rgb));
            }
            offset += gradient.stops().size();
        }
        starts.append(starts.isEmpty() ? "" : ", ").append(offset);

        int stopCount = Math.max(offset, 1);
        int startCount = gradients.isEmpty() ? 1 : gradients.size() + 1;
        if (gradients.isEmpty()) {
            stops.append("vec3(0.0, 0.0, 0.0)");
            starts.setLength(0);
            starts.append(0);
            speeds.append("1.0");
        }
        int speedCount = Math.max(gradients.size(), 1);

        StringBuilder out = new StringBuilder();
        out.append("const int GRADIENT_COUNT = ").append(gradients.size()).append(";\n");

        out.append("const int GRADIENT_START[").append(startCount).append("] = int[").append(startCount)
                .append("](").append(starts).append(");\n");
        out.append("const vec3 GRADIENT_STOPS[").append(stopCount).append("] = vec3[").append(stopCount)
                .append("](\n        ").append(stops).append(");\n");
        out.append("const float GRADIENT_SPEED[").append(speedCount).append("] = float[").append(speedCount)
                .append("](").append(speeds).append(");\n");
        out.append("""

                float paletteSpeed(int paletteIndex) {
                    if (paletteIndex < 0 || paletteIndex >= GRADIENT_COUNT) {
                        return 1.0;
                    }
                    return GRADIENT_SPEED[paletteIndex];
                }

                vec3 paletteColor(int paletteIndex, float blend) {
                    if (paletteIndex < 0 || paletteIndex >= GRADIENT_COUNT) {
                        return vec3(-1.0);
                    }
                    int firstStop = GRADIENT_START[paletteIndex];
                    int stopCount = GRADIENT_START[paletteIndex + 1] - firstStop;
                    if (stopCount < 2) {
                        return GRADIENT_STOPS[firstStop];
                    }
                    float stopPosition = clamp(blend, 0.0, 1.0) * float(stopCount - 1);
                    int segment = min(int(floor(stopPosition)), stopCount - 2);
                    return mix(GRADIENT_STOPS[firstStop + segment], GRADIENT_STOPS[firstStop + segment + 1],
                            stopPosition - float(segment));
                }
                """.stripIndent());
        return out.toString();
    }

    private static String hazeGlsl() {
        HazeTint[] tints = HazeTint.values();
        StringBuilder out = new StringBuilder();
        out.append("const int HAZE_TINTS = ").append(tints.length).append(";\n");
        hazeColors(out, "HAZE_SIGNATURE", tints, HazeTint::signature);
        hazeColors(out, "HAZE_SHADOW", tints, HazeTint::shadow);
        hazeColors(out, "HAZE_DEEP", tints, HazeTint::deep);
        hazeColors(out, "HAZE_PALE", tints, HazeTint::pale);
        hazeColors(out, "HAZE_SMOKE", tints, HazeTint::smoke);
        out.append("const float HAZE_STYLE[").append(tints.length).append("] = float[").append(tints.length).append("](");
        for (int i = 0; i < tints.length; i++) {
            out.append(i == 0 ? "" : ", ").append(tints[i].style().ordinal()).append(".0");
        }
        out.append(");\n");
        return out.toString();
    }

    private static void hazeColors(StringBuilder out, String name, HazeTint[] tints, ToIntFunction<HazeTint> color) {
        out.append("const vec3 ").append(name).append('[').append(tints.length).append("] = vec3[")
                .append(tints.length).append("](");
        for (int i = 0; i < tints.length; i++) {
            out.append(i == 0 ? "\n        " : ",\n        ").append(vec3(color.applyAsInt(tints[i])));
        }
        out.append(");\n");
    }

    private static String vec3(int rgb) {
        return String.format(Locale.ROOT, "vec3(%.5f, %.5f, %.5f)",
                ((rgb >> 16) & 0xFF) / 255f, ((rgb >> 8) & 0xFF) / 255f, (rgb & 0xFF) / 255f);
    }

    private static String read(ClassLoader loader, String name) {
        try (InputStream in = loader.getResourceAsStream(name)) {
            if (in == null) {
                throw new IllegalStateException("Missing bundled pack resource: " + name);
            }
            return new String(in.readAllBytes(), StandardCharsets.UTF_8);
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    private static void bundled(ResourcePack pack, ClassLoader loader, String packPath, String resource) {
        String name = RESOURCE_ROOT + resource;
        if (loader.getResource(name) == null) {
            throw new IllegalStateException("Missing bundled pack resource: " + name);
        }
        pack.unknownFile(packPath, Writable.resource(loader, name));
    }

    private static byte[] markerPng() {
        BufferedImage image = new BufferedImage(64, 64, BufferedImage.TYPE_INT_ARGB);
        for (int code = 0; code < 32; code++) {
            for (int sample = 0; sample < 27; sample++) {
                for (int corner = 0; corner < 4; corner++) {
                    int x = sample * 2 + (corner >= 2 ? 1 : 0);
                    int y = code * 2 + (corner == 1 || corner == 2 ? 1 : 0);
                    image.setRGB(x, y, (MARKER_ALPHA << 24) | ((240 + corner) << 16)
                            | (sample << 8) | code);
                }
            }
        }
        try (ByteArrayOutputStream out = new ByteArrayOutputStream()) {
            ImageIO.write(image, "png", out);
            return out.toByteArray();
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }
}

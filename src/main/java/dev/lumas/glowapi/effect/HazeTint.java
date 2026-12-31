package dev.lumas.glowapi.effect;

import org.jetbrains.annotations.NotNull;

/**
 * A color of the haze effect. The haze shaders recognize an outline by its {@link #signature()}
 * and repaint it with this tint's palette, so the generated pack carries one entry per constant.
 */
public enum HazeTint {

    PURPLE(0x110022, 0x030008, 0x330F57, 0x8042BD, 0x0B0017),
    RED(0x220011, 0x080002, 0x570F1A, 0xC74A55, 0x170005),
    ORANGE(0x221100, 0x080300, 0x52260A, 0xD98A45, 0x170900),
    YELLOW(0x222200, 0x070600, 0x453B0C, 0xD9C45A, 0x151200),
    GREEN(0x002211, 0x010802, 0x0F4720, 0x5CC46B, 0x021707),
    AQUA(0x002222, 0x000707, 0x0D4A4F, 0x57C7C9, 0x001516),
    BLUE(0x001122, 0x000308, 0x0F2A66, 0x4F8AD9, 0x000A1A),
    PINK(0x220022, 0x080006, 0x570F45, 0xD957B0, 0x170012),
    WHITE(0x222211, 0x050506, 0x3D4047, 0xC9CED9, 0x101113),
    NOX_ASTRA(0x330011, 0x0A0006, 0x57003A, 0xC41426, 0x1C0012, Style.STARRY),
    NEO_NOX_ASTRA(0x440011, 0x05000A, 0x57003A, 0xD61C28, 0x2E001E, Style.ORBIT);

    /** How the shaders draw a tint. The ordinal is what the generated pack carries. */
    public enum Style {
        /** Drifting smoke over a body repainted from the scene behind it. */
        SMOKE,
        /** Smoke, with glinting stars drifting up through it. */
        STARRY,
        /** The body left as it is, circled by stars that pass in front of and behind it. */
        ORBIT
    }


    private final int signature;
    private final int shadow;
    private final int deep;
    private final int pale;
    private final int smoke;
    private final Style style;

    HazeTint(int signature, int shadow, int deep, int pale, int smoke) {
        this(signature, shadow, deep, pale, smoke, Style.SMOKE);
    }

    HazeTint(int signature, int shadow, int deep, int pale, int smoke, Style style) {
        // The non-spatial renderer carries solid colors as RGB444, so only a color whose
        // channels are each a repeated hex digit reaches the shader unchanged.
        if (((signature >> 4) & 0x0F0F0F) != (signature & 0x0F0F0F)) {
            throw new IllegalArgumentException(String.format("haze signature #%06X is not an RGB444 color", signature));
        }
        this.signature = signature;
        this.shadow = shadow;
        this.deep = deep;
        this.pale = pale;
        this.smoke = smoke;
        this.style = style;
    }

    /** The solid outline color that marks an entity as hazed in this tint. */
    public int signature() {
        return signature;
    }

    /** The body color over the darkest parts of the scene. */
    public int shadow() {
        return shadow;
    }

    /** The body color over mid-tones, and the bright end of the surrounding smoke. */
    public int deep() {
        return deep;
    }

    /** The body color over the brightest parts of the scene, and its rim highlight. */
    public int pale() {
        return pale;
    }

    /** The dark end of the smoke drifting around the body. */
    public int smoke() {
        return smoke;
    }

    public @NotNull Style style() {
        return style;
    }

    public @NotNull GlowEffect effect() {
        return GlowEffect.solid(signature);
    }
}

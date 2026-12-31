//!version

//!snippet haze_marks

uniform sampler2D InSampler;
uniform sampler2D RawSampler;

layout(std140) uniform HazeConfig {
    float RawInset;
    float BlackSpirit;
};

layout(std140) uniform AnchorConfig {
    float Anchored;
};

//!in 0 vec2 texCoord

//!out 0 vec4 fragColor

void main() {
    vec4 resolved = texture(InSampler, texCoord);
    int tint = hazeSpirit(resolved, BlackSpirit);
    if (tint >= 0) {
        float owner = 0.0;
        if (Anchored > 0.5) {
            ivec2 size = textureSize(RawSampler, 0);
            ivec2 pixel = clamp(ivec2(texCoord * vec2(size)), ivec2(0), size - 1);
            pixel.y = max(pixel.y, min(1, size.y - 1));
            int tagged = int(texelFetch(RawSampler, pixel, 0).r * 255.0 + 0.5);
            if ((tagged >> 4) == 4) {
                owner = float((tagged & 15) + 1) / 255.0;
            }
        }
        fragColor = vec4(float(tint) / 255.0, owner, 0.0, resolved.a);
        return;
    }
    fragColor = (hazeMarker(resolved.rgb) && hazeDrawnRaw(RawSampler, texCoord, RawInset, resolved)) ? resolved : vec4(0.0);
}

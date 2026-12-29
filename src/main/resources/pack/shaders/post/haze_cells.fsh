//!version

//!snippet haze_cells

uniform sampler2D MaskSampler;

//!in 0 vec2 texCoord

//!out 0 vec4 fragColor

void main() {
    ivec2 size = textureSize(MaskSampler, 0);
    ivec2 origin = ivec2(texCoord * vec2(size)) * HAZE_CELL;
    fragColor = vec4(0.0);
    if (origin.x >= size.x || origin.y >= size.y) {
        return;
    }
    for (int y = 0; y < HAZE_CELL; y++) {
        for (int x = 0; x < HAZE_CELL; x++) {
            if (hazeBody(texelFetch(MaskSampler, min(origin + ivec2(x, y), size - 1), 0))) {
                fragColor = vec4(1.0);
                return;
            }
        }
    }
}

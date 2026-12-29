//!version

//!snippet haze_cells

uniform sampler2D InSampler;

//!in 0 vec2 texCoord

//!out 0 vec4 fragColor

void main() {
    ivec2 size = textureSize(InSampler, 0);
    ivec2 cell = ivec2(texCoord * vec2(size));
    ivec2 last = (size - 1) / HAZE_CELL;
    fragColor = vec4(0.0);
    if (cell.x > last.x || cell.y > last.y) {
        return;
    }
    int reach = int(ceil(HAZE_REACH * float(size.y) / HAZE_REFERENCE_HEIGHT / float(HAZE_CELL))) + 1;
    for (int y = -reach; y <= reach; y++) {
        for (int x = -reach; x <= reach; x++) {
            ivec2 at = cell + ivec2(x, y);
            if (at.x < 0 || at.y < 0 || at.x > last.x || at.y > last.y) {
                continue;
            }
            if (texelFetch(InSampler, at, 0).a > 0.5) {
                fragColor = vec4(1.0);
                return;
            }
        }
    }
}

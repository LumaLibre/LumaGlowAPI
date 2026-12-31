//__HAZE_TINTS__
const float RAW_MATCH = 0.006;
const float RAW_OPAQUE = 0.99;
const float SPIRIT_DARK = 0.03;
const float SIGNATURE_MATCH = 0.006;

bool hazeUntouched(vec4 raw, vec4 resolved) {
    vec3 gap = abs(raw.rgb - resolved.rgb);
    return raw.a > RAW_OPAQUE && max(gap.r, max(gap.g, gap.b)) < RAW_MATCH;
}

int hazeSpirit(vec4 resolved, float blackSpirit) {
    if (resolved.a <= 0.1) {
        return -1;
    }
    if (blackSpirit > 0.5) {
        return max(resolved.r, max(resolved.g, resolved.b)) < SPIRIT_DARK ? 0 : -1;
    }
    for (int tint = 0; tint < HAZE_TINTS; tint++) {
        vec3 gap = abs(resolved.rgb - HAZE_SIGNATURE[tint]);
        if (max(gap.r, max(gap.g, gap.b)) < SIGNATURE_MATCH) {
            return tint;
        }
    }
    return -1;
}

bool hazeMarker(vec3 color) {
    bool veil = color.r > 0.97 && color.b > 0.38 && color.b < 0.72;
    bool cloud = color.g > 0.97 && color.r > 0.69 && color.r < 0.72 && color.b < 0.3;
    bool sigil = color.b > 0.97 && color.r > 0.69 && color.r < 0.72;
    return veil || cloud || sigil;
}

bool hazeDrawnRaw(sampler2D rawSampler, vec2 uv, float inset, vec4 resolved) {
    float rowHeight = 1.0 / float(textureSize(rawSampler, 0).y);
    vec2 rawUv = vec2(uv.x, inset + uv.y * (1.0 - 2.0 * inset));
    for (int row = -1; row <= 1; row++) {
        if (hazeUntouched(texture(rawSampler, rawUv + vec2(0.0, float(row) * rowHeight)), resolved)) {
            return true;
        }
    }
    return false;
}

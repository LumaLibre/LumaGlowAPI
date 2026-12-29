//!version

//!import globals
//!snippet haze_loading
//!snippet haze_cells

uniform sampler2D InSampler;
uniform sampler2D MaskSampler;
uniform sampler2D MainSampler;
uniform sampler2D NearSampler;

//!in 0 vec2 texCoord

//!out 0 vec4 fragColor

const int RING_TAPS = 12;
const int STREAK_TAPS = 5;
const float TAU = 6.2831853;
const vec3 VOID_BLACK = vec3(0.012, 0.0, 0.03);
const vec3 DEEP_PURPLE = vec3(0.2, 0.06, 0.34);
const vec3 PALE_VIOLET = vec3(0.5, 0.26, 0.74);
const vec3 SMOKE = vec3(0.045, 0.0, 0.09);
const int BEHIND_DIRS = 8;
const float MIN_DENSITY = 0.22;
const float MAX_DENSITY = 0.8;
const int CLOUD_DIRS = 8;
const int CLOUD_RINGS = 2;
const float CLOUD_REACH = 2.2;
const float CLOUD_BEND = 22.0;
const float CLOUD_OPACITY = 0.9;
const vec3 BLOOD = vec3(0.34, 0.02, 0.11);
const float WOUND_BEAT = 1.0;
const float WOUND_OPACITY = 0.85;

float hash(vec2 p) {
    p = fract(p * vec2(123.34, 456.21));
    p += dot(p, p + 45.32);
    return fract(p.x * p.y);
}

float noise(vec2 p) {
    vec2 cell = floor(p);
    vec2 local = fract(p);
    vec2 blend = local * local * (3.0 - 2.0 * local);
    float a = hash(cell);
    float b = hash(cell + vec2(1.0, 0.0));
    float c = hash(cell + vec2(0.0, 1.0));
    float d = hash(cell + vec2(1.0, 1.0));
    return mix(mix(a, b, blend.x), mix(c, d, blend.x), blend.y);
}

float fbm(vec2 p) {
    float total = 0.0;
    float weight = 0.5;
    for (int i = 0; i < 3; i++) {
        total += noise(p) * weight;
        p = p * 2.03 + 17.1;
        weight *= 0.5;
    }
    return total / 0.875;
}

float spirit(vec2 uv) {
    vec4 mask = texture(MaskSampler, uv);
    return (mask.a > 0.1 && max(mask.r, max(mask.g, mask.b)) < 0.03) ? 1.0 : 0.0;
}

vec2 haze(vec2 uv) {
    vec4 mask = texture(MaskSampler, uv);
    bool marked = mask.a > 0.1 && mask.r > 0.97 && mask.b > 0.38 && mask.b < 0.72;
    if (!marked) {
        return vec2(0.0);
    }
    float level = mask.g < 0.006 ? 0.0 : clamp(mask.g / 0.784, 0.0, 1.0);
    return vec2(level, clamp((0.706 - mask.b) / 0.298, 0.0, 1.0));
}

float cloud(vec2 uv) {
    vec4 mask = texture(MaskSampler, uv);
    return (mask.a > 0.1 && mask.g > 0.97 && mask.r > 0.69 && mask.r < 0.72 && mask.b < 0.3) ? 1.0 : 0.0;
}

float sigil(vec2 uv) {
    vec4 mask = texture(MaskSampler, uv);
    bool marked = mask.a > 0.1 && mask.b > 0.97 && mask.r > 0.69 && mask.r < 0.72;
    return marked ? clamp(mask.g / 0.784, 0.0, 1.0) : 0.0;
}

void main() {
    vec2 size = vec2(textureSize(MaskSampler, 0));
    vec2 texel = 1.0 / size;
    float scale = size.y / 1080.0;
    float time = GameTime * 1200.0;

    vec4 outline = texture(InSampler, texCoord);
    vec2 marks = haze(texCoord);
    marks = max(marks, haze(vec2(0.5, 0.5)));
    marks = max(marks, max(haze(vec2(0.06, 0.06)), haze(vec2(0.94, 0.06))));
    marks = max(marks, max(haze(vec2(0.06, 0.94)), haze(vec2(0.94, 0.94))));
    float loading = sigil(texCoord);
    loading = max(loading, sigil(vec2(0.5, 0.5)));
    loading = max(loading, max(sigil(vec2(0.06, 0.06)), sigil(vec2(0.94, 0.06))));
    loading = max(loading, max(sigil(vec2(0.06, 0.94)), sigil(vec2(0.94, 0.94))));
    bool near = texelFetch(NearSampler, ivec2(texCoord * size) / HAZE_CELL, 0).a > 0.5;
    if (!near && marks.x <= 0.0 && marks.y <= 0.0 && loading <= 0.0) {
        fragColor = outline;
        return;
    }

    vec2 field = texCoord * size / (60.0 * scale);
    float wisps = fbm(field + vec2(0.0, -time * 0.8));
    vec2 warp = vec2(
        fbm(field * 1.6 + vec2(time * 0.3, 0.0)),
        fbm(field * 1.6 + vec2(7.3, -time * 0.25))
    ) - 0.5;

    float alpha = outline.a;
    vec3 color = outline.rgb;
    if (near) {
    float inside = spirit(texCoord);

    float ring = 0.0;
    for (int i = 0; i < RING_TAPS; i++) {
        float angle = TAU * float(i) / float(RING_TAPS);
        vec2 dir = vec2(cos(angle), sin(angle));
        ring += spirit(texCoord + (dir * 3.0 + warp * 3.0) * texel * scale);
        ring += spirit(texCoord + (dir * 7.0 + warp * 7.0) * texel * scale);
    }
    ring /= float(RING_TAPS * 2);

    float streak = 0.0;
    for (int i = 1; i <= STREAK_TAPS; i++) {
        float reach = float(i) * 6.0;
        vec2 offset = vec2(warp.x * reach * 0.8, -reach) * texel * scale;
        streak += spirit(texCoord + offset) * (1.0 - float(i) / float(STREAK_TAPS + 1));
    }
    streak /= float(STREAK_TAPS) * 0.5;

    vec4 ghost = vec4(0.0);
    if (inside > 0.5) {
    vec3 scene = texture(MainSampler, texCoord + warp * texel * 1.5 * scale * inside).rgb;
    float luma = dot(scene, vec3(0.299, 0.587, 0.114));
    float tone = smoothstep(0.02, 0.85, luma);
    vec3 body = mix(VOID_BLACK, DEEP_PURPLE, smoothstep(0.0, 0.55, tone));
    body = mix(body, PALE_VIOLET, smoothstep(0.55, 1.0, tone) * 0.8);
    body *= mix(0.8, 1.1, wisps);
    body += PALE_VIOLET * inside * (1.0 - ring) * 0.35;

    vec3 behind = vec3(0.0);
    float found = 0.0;
    float total = 0.0;
    for (int i = 0; i < BEHIND_DIRS; i++) {
        float angle = TAU * (float(i) + 0.5) / float(BEHIND_DIRS);
        vec2 dir = vec2(cos(angle), sin(angle)) * texel * scale;
        for (int j = 0; j < 3; j++) {
            float reach = 16.0 + 22.0 * float(j) * float(j + 1) * 0.5;
            float weight = 1.0 / reach;
            vec2 uv = texCoord + dir * reach + warp * texel * scale * 6.0;
            float open = 1.0 - spirit(uv);
            behind += texture(MainSampler, uv).rgb * open * weight;
            found += open * weight;
            total += weight;
        }
    }
    behind /= max(found, 0.0001);
    float through = smoothstep(0.0, 0.3, found / total);
    float drift = fbm(field * 2.2 + vec2(warp.x * 2.0, -time * 1.4));
    float density = mix(MIN_DENSITY, MAX_DENSITY, smoothstep(0.3, 0.72, drift));
    density = max(density, 1.0 - through);
    body = mix(behind, body, density);
    ghost = vec4(body, inside * 0.97);
    } else {
    float halo = (1.0 - inside) * clamp(ring * 1.3 + streak * smoothstep(0.35, 0.8, wisps), 0.0, 1.0);
    float haloAlpha = halo * mix(0.3, 0.85, wisps);
    vec3 haloColor = mix(SMOKE, DEEP_PURPLE, smoothstep(0.5, 1.0, wisps) * 0.6);

    ghost = vec4(haloColor, haloAlpha);
    }

    alpha = ghost.a + outline.a * (1.0 - ghost.a);
    color = (ghost.rgb * ghost.a + outline.rgb * outline.a * (1.0 - ghost.a)) / max(alpha, 0.0001);

    vec2 curl = vec2(
        fbm(field * 0.8 + vec2(time * 0.5, 3.1)),
        fbm(field * 0.8 + vec2(9.7, -time * 0.4))
    ) - 0.5;
    vec2 bent = texCoord + (curl * CLOUD_BEND + warp * CLOUD_BEND * 0.4) * texel * scale;
    float mass = cloud(bent) * 2.0;
    float massTotal = 2.0;
    for (int i = 0; i < CLOUD_DIRS; i++) {
        float angle = TAU * (float(i) + 0.25) / float(CLOUD_DIRS);
        vec2 dir = vec2(cos(angle), sin(angle));
        for (int j = 1; j <= CLOUD_RINGS; j++) {
            float weight = 1.0 / float(j);
            mass += cloud(bent + dir * CLOUD_REACH * float(j) * texel * scale) * weight;
            massTotal += weight;
        }
    }
    mass /= massTotal;
    if (mass > 0.0) {
        float strands = fbm(vec2(field.x * 0.6, field.y * 2.4) * 2.0 + warp * 2.0 + vec2(time * 0.9, -time * 0.5));
        float core = smoothstep(0.08, 0.55, mass);
        float frayed = mix(0.25, 1.0, smoothstep(0.3, 0.62, strands));
        float smokeAlpha = core * frayed * CLOUD_OPACITY;
        vec3 smokeColor = mix(SMOKE, DEEP_PURPLE, smoothstep(0.4, 0.85, strands) * 0.8);
        smokeColor = mix(smokeColor, PALE_VIOLET, (1.0 - core) * 0.35);
        float covered = smokeAlpha + alpha * (1.0 - smokeAlpha);
        color = (smokeColor * smokeAlpha + color * alpha * (1.0 - smokeAlpha)) / max(covered, 0.0001);
        alpha = covered;
    }
    }

    float hazed = marks.x;
    float wounded = marks.y;
    if (wounded > 0.0) {
        vec2 centered = (texCoord - 0.5) * vec2(1.15, 1.0);
        float rim = smoothstep(0.26, 0.78, length(centered));
        float phase = fract(time * WOUND_BEAT);
        float thump = exp(-phase * 7.0) + 0.55 * exp(-fract(phase + 0.72) * 9.0);
        float throb = mix(0.5, 1.0, clamp(thump, 0.0, 1.0));
        float seep = fbm(field * 0.6 + vec2(-time * 0.3, time * 0.4) + warp);
        float wound = clamp(wounded * throb * rim * mix(0.7, 1.15, seep), 0.0, WOUND_OPACITY);
        vec3 woundColor = mix(BLOOD, VOID_BLACK, rim * 0.75);
        float covered = wound + alpha * (1.0 - wound);
        color = (woundColor * wound + color * alpha * (1.0 - wound)) / max(covered, 0.0001);
        alpha = covered;
    }
    if (hazed > 0.0) {
        vec2 centered = (texCoord - 0.5) * vec2(1.15, 1.0);
        float vignette = smoothstep(0.12, 0.62, length(centered));
        float smoke = fbm(field * 0.45 + vec2(time * 0.5, -time * 0.9) + warp * 1.5);
        float pulse = 0.88 + 0.12 * sin(time * 5.0);
        float veil = hazed * pulse * clamp(mix(0.34, 1.0, vignette) * mix(0.55, 1.15, smoke), 0.0, 0.96);
        vec3 veilColor = mix(VOID_BLACK, DEEP_PURPLE, smoothstep(0.35, 0.85, smoke) * (1.0 - vignette * 0.6));
        float covered = veil + alpha * (1.0 - veil);
        color = (veilColor * veil + color * alpha * (1.0 - veil)) / max(covered, 0.0001);
        alpha = covered;
    }

    if (loading > 0.0) {
        vec4 screen = paleLoadingScreen(texCoord, size, time, loading);
        float covered = screen.a + alpha * (1.0 - screen.a);
        color = (screen.rgb * screen.a + color * alpha * (1.0 - screen.a)) / max(covered, 0.0001);
        alpha = covered;
    }
    fragColor = vec4(color, alpha);
}

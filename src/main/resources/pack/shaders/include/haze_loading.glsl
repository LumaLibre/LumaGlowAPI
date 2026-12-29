const vec3 PALE_LOAD_VOID = vec3(0.012, 0.0, 0.03);
const vec3 PALE_LOAD_DEEP = vec3(0.2, 0.06, 0.34);
const vec3 PALE_LOAD_VIOLET = vec3(0.5, 0.26, 0.74);
const vec3 PALE_LOAD_PALE = vec3(0.86, 0.78, 1.0);
const vec3 PALE_LOAD_GLOW = vec3(0.17, 0.03, 0.36);
const float PALE_LOAD_MOON_RADIUS = 0.118;
const float PALE_LOAD_LIGHT_RADIUS = 0.112;
const float PALE_LOAD_LIGHT_SWAY = 0.012;
const float PALE_LOAD_LIGHT_START = 0.5;
const float PALE_LOAD_LIGHT_REACH = 1.5;
const float PALE_LOAD_BREATH_SPEED = 1.1;
const float PALE_LOAD_RIM_SHARPNESS = 240.0;
const float PALE_LOAD_RIM_START = 0.42;
const float PALE_LOAD_CORE_FALLOFF = 70.0;
const float PALE_LOAD_INNER_FALLOFF = 15.0;
const float PALE_LOAD_OUTER_FALLOFF = 4.6;
const float PALE_LOAD_HALO_FALLOFF = 3.6;
const float PALE_LOAD_STREAM_STRETCH = 2.4;
const float PALE_LOAD_STREAM_SPEED = 0.55;
const float PALE_LOAD_SHAFT_SPEED = 0.05;
const float PALE_LOAD_COVER_SPREAD = 0.3;
const float PALE_LOAD_COVER_SOFT = 0.25;
const float PALE_LOAD_COVER_RAGGED = 0.7;
const int PALE_LOAD_MOTE_LAYERS = 3;
const float PALE_LOAD_MOTE_DENSITY = 5.0;
const float PALE_LOAD_MOTE_DENSITY_STEP = 3.5;
const float PALE_LOAD_MOTE_RISE = 0.2;
const float PALE_LOAD_MOTE_RISE_STEP = 0.08;
const float PALE_LOAD_MOTE_SWAY = 0.22;
const float PALE_LOAD_MOTE_RARITY = 0.74;
const float PALE_LOAD_DITHER = 0.006;

float paleLoadHash(vec2 p) {
    p = fract(p * vec2(123.34, 456.21));
    p += dot(p, p + 45.32);
    return fract(p.x * p.y);
}

float paleLoadGrain(vec2 p) {
    return fract(sin(dot(p, vec2(12.9898, 78.233))) * 43758.5453);
}

float paleLoadNoise(vec2 p) {
    vec2 cell = floor(p);
    vec2 local = fract(p);
    vec2 blend = local * local * (3.0 - 2.0 * local);
    float a = paleLoadHash(cell);
    float b = paleLoadHash(cell + vec2(1.0, 0.0));
    float c = paleLoadHash(cell + vec2(0.0, 1.0));
    float d = paleLoadHash(cell + vec2(1.0, 1.0));
    return mix(mix(a, b, blend.x), mix(c, d, blend.x), blend.y);
}

float paleLoadFbm(vec2 p) {
    float total = 0.0;
    float weight = 0.5;
    for (int i = 0; i < 3; i++) {
        total += paleLoadNoise(p) * weight;
        p = p * 2.03 + 17.1;
        weight *= 0.5;
    }
    return total / 0.875;
}

float paleLoadMotes(vec2 p, float time) {
    float total = 0.0;
    for (int i = 0; i < PALE_LOAD_MOTE_LAYERS; i++) {
        float layer = float(i);
        vec2 q = p * (PALE_LOAD_MOTE_DENSITY + layer * PALE_LOAD_MOTE_DENSITY_STEP);
        q.y -= time * (PALE_LOAD_MOTE_RISE + layer * PALE_LOAD_MOTE_RISE_STEP);
        q.x += sin(q.y * 0.9 + time * 0.5 + layer * 2.1) * PALE_LOAD_MOTE_SWAY;
        q += layer * 19.7;
        vec2 cell = floor(q);
        vec2 local = fract(q) - 0.5;
        float seed = paleLoadHash(cell + 3.1);
        vec2 offset = (vec2(paleLoadHash(cell + 11.3), paleLoadHash(cell + 27.9)) - 0.5) * 0.6;
        float radius = mix(0.028, 0.052, paleLoadHash(cell + 5.5));
        float twinkle = 0.55 + 0.45 * sin(time * (1.5 + seed * 2.5) + seed * 40.0);
        float away = length(local - offset) / radius;
        total += step(PALE_LOAD_MOTE_RARITY, seed) * twinkle * exp(-away * away) * (1.0 - layer * 0.25);
    }
    return total;
}

vec4 paleLoadingScreen(vec2 uv, vec2 size, float time, float presence) {
    float scale = size.y / 1080.0;
    vec2 field = uv * size / (60.0 * scale);
    vec2 warp = vec2(
        paleLoadFbm(field * 1.6 + vec2(time * 0.3, 0.0)),
        paleLoadFbm(field * 1.6 + vec2(7.3, -time * 0.25))
    ) - 0.5;

    vec2 p = (uv - 0.5) * vec2(size.x / size.y, 1.0);
    float pixel = 1.0 / size.y;
    float reach = length(p);
    float within = max(PALE_LOAD_MOON_RADIUS - reach, 0.0);
    float moon = 1.0 - smoothstep(PALE_LOAD_MOON_RADIUS - 1.5 * pixel, PALE_LOAD_MOON_RADIUS + 1.5 * pixel, reach);
    float sky = 1.0 - moon;

    float span = length((uv - 0.5) * vec2(1.7, 2.0));
    float edge = smoothstep(0.22, 0.95, span);
    float mist = paleLoadFbm(field * 0.4 + vec2(time * 0.35, -time * 0.55) + warp * 1.4);
    float lining = edge * mix(0.3, 1.0, smoothstep(0.25, 0.8, mist));
    vec3 screen = mix(PALE_LOAD_VOID, PALE_LOAD_DEEP, lining * 0.85);
    screen += PALE_LOAD_VIOLET * pow(lining, 3.0) * 0.12;

    float delay = clamp(1.0 - smoothstep(0.0, 1.15, span) + (mist - 0.5) * PALE_LOAD_COVER_RAGGED, 0.0, 1.0);
    float cover = smoothstep(delay * PALE_LOAD_COVER_SPREAD, delay * PALE_LOAD_COVER_SPREAD + PALE_LOAD_COVER_SOFT, presence);

    float lit = smoothstep(PALE_LOAD_LIGHT_START, 1.0, presence);
    float breath = 0.5 + 0.5 * sin(time * PALE_LOAD_BREATH_SPEED);
    vec2 lean = vec2(sin(time * 0.21), 0.6 * cos(time * 0.16) + 0.5) * PALE_LOAD_LIGHT_SWAY;
    vec2 behind = p - lean;
    float spread = length(behind);
    vec2 dir = behind / max(spread, 0.0001);
    float beyond = max(spread - PALE_LOAD_LIGHT_RADIUS, 0.0);

    float drift = beyond * PALE_LOAD_STREAM_STRETCH - time * PALE_LOAD_STREAM_SPEED;
    float streams = paleLoadFbm(dir * 3.2 + vec2(0.37, 1.0) * drift + warp * 0.3);
    float threads = paleLoadNoise(dir * 8.0 + vec2(-1.0, 0.45) * drift * 1.7);
    float beams = smoothstep(0.3, 0.8, mix(streams, threads, 0.3));
    float shafts = smoothstep(0.3, 0.85, paleLoadNoise(dir * 2.2 + vec2(time, -time * 0.8) * PALE_LOAD_SHAFT_SPEED));

    float front = lit * PALE_LOAD_LIGHT_REACH;
    float flowed = 1.0 - smoothstep(front * 0.5, front + 0.02, beyond + (streams - 0.5) * 0.12 * lit);
    float core = exp(-beyond * PALE_LOAD_CORE_FALLOFF);
    float inner = exp(-beyond * PALE_LOAD_INNER_FALLOFF) * mix(0.2, 1.0, beams);
    float outer = exp(-beyond * PALE_LOAD_OUTER_FALLOFF) * mix(0.12, 1.0, shafts) * mix(0.55, 1.0, streams);
    float halo = exp(-beyond * PALE_LOAD_HALO_FALLOFF);

    vec3 light = PALE_LOAD_PALE * core * 1.1;
    light += mix(PALE_LOAD_VIOLET, PALE_LOAD_PALE, 0.35) * inner * 0.8;
    light += PALE_LOAD_VIOLET * outer * 0.42;
    light += PALE_LOAD_GLOW * halo * 0.6;
    light *= flowed * sqrt(lit) * (0.88 + 0.12 * breath);

    float motes = paleLoadMotes(p + warp * 0.01, time);
    float facing = dot(p / max(reach, 0.0001), lean / PALE_LOAD_LIGHT_SWAY);
    float rim = exp(-abs(reach - PALE_LOAD_MOON_RADIUS) * PALE_LOAD_RIM_SHARPNESS);
    rim *= mix(0.3, 1.0, smoothstep(-0.6, 1.0, facing)) * mix(0.5, 1.0, beams);
    rim *= smoothstep(PALE_LOAD_RIM_START, 0.8, presence);

    screen += light * sky;
    screen += mix(PALE_LOAD_VIOLET, PALE_LOAD_PALE, 0.55) * motes * 0.5 * sky * lit;
    screen = mix(screen, PALE_LOAD_VOID * 0.35, moon);
    screen += PALE_LOAD_DEEP * exp(-within * 42.0) * 0.45 * moon * lit;
    screen += PALE_LOAD_PALE * rim * (0.8 + 0.2 * breath);
    screen += (paleLoadGrain(floor(uv * size)) - 0.5) * PALE_LOAD_DITHER;
    return vec4(clamp(screen, 0.0, 1.0), cover);
}

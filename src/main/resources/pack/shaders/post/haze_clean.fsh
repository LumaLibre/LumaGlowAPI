//!version

//!snippet haze_marks

uniform sampler2D InSampler;
uniform sampler2D RawSampler;

layout(std140) uniform HazeConfig {
    float RawInset;
    float BlackSpirit;
};

//!in 0 vec2 texCoord

//!out 0 vec4 fragColor

void main() {
    vec4 resolved = texture(InSampler, texCoord);
    fragColor = (hazeSpirit(resolved, BlackSpirit) >= 0 || (hazeMarker(resolved.rgb) && hazeDrawnRaw(RawSampler, texCoord, RawInset, resolved))) ? vec4(0.0) : resolved;
}

const int HAZE_CELL = 8;
const float HAZE_REACH = 40.0;
const float HAZE_REFERENCE_HEIGHT = 1080.0;

bool hazeBody(vec4 mask) {
    if (mask.a <= 0.1) {
        return false;
    }
    bool spirit = max(mask.r, max(mask.g, mask.b)) < 0.03;
    bool cloud = mask.g > 0.97 && mask.r > 0.69 && mask.r < 0.72 && mask.b < 0.3;
    return spirit || cloud;
}

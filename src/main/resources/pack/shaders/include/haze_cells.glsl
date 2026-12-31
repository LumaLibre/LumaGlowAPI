const int HAZE_CELL = 8;
const float HAZE_REACH = 40.0;
const float HAZE_REFERENCE_HEIGHT = 1080.0;

bool hazeSpiritMask(vec4 mask) {
    return mask.a > 0.1 && mask.r < 0.5 && mask.g < 0.1 && mask.b < 0.03;
}

bool hazeBody(vec4 mask) {
    if (mask.a <= 0.1) {
        return false;
    }
    bool cloud = mask.g > 0.97 && mask.r > 0.69 && mask.r < 0.72 && mask.b < 0.3;
    return hazeSpiritMask(mask) || cloud;
}

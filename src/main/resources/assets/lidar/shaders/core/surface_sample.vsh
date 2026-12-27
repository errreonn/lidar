#version 150

in vec3 Position; // source pixel x/y, output sample index
uniform sampler2D SceneDepth;
uniform sampler2D TranslucentDepth;
uniform sampler2D ItemDepth;
uniform sampler2D SceneColor;
uniform sampler2D TranslucentColor;
uniform sampler2D ItemColor;
uniform int CaptureColor;
uniform sampler2D EntityMask;
uniform int EntityMaskEnabled;
uniform sampler2D AnomalySurface;
uniform int AnomalyEnabled;
uniform mat4 InverseViewProjection;
uniform vec2 InputSize;
uniform float OutputWidth;
uniform float OutputHeight;
uniform float MaxRange;
flat out vec4 sampledSurface;

float depthAt(ivec2 pixel) {
    return min(texelFetch(SceneDepth, pixel, 0).r,
           min(texelFetch(TranslucentDepth, pixel, 0).r, texelFetch(ItemDepth, pixel, 0).r));
}

vec3 reconstruct(ivec2 pixel, float depth) {
    vec2 ndc = (vec2(pixel) + vec2(0.5)) / InputSize * 2.0 - 1.0;
    vec4 position = InverseViewProjection * vec4(ndc, depth * 2.0 - 1.0, 1.0);
    return position.xyz / position.w;
}

void main() {
    gl_Position = vec4((mod(Position.z,OutputWidth)+0.5)/OutputWidth*2.0-1.0,
                      (floor(Position.z/OutputWidth)+0.5)/OutputHeight*2.0-1.0,0.0,1.0);
    gl_PointSize = 1.0;
    sampledSurface = vec4(0.0);
    ivec2 pixel = ivec2(Position.xy);
    if (any(lessThan(pixel, ivec2(0))) || any(greaterThanEqual(pixel, ivec2(InputSize)))) return;
    float depth = depthAt(pixel);
    if(AnomalyEnabled!=0) {
        vec4 anomaly=texelFetch(AnomalySurface,pixel,0);
        if(anomaly.w!=0.0) {
            float distance=length(anomaly.xyz);
            float worldDistance=(depth>0.0 && depth<1.0)?length(reconstruct(pixel,depth)):1e20;
            if(distance>=0.04 && distance<=MaxRange && distance<worldDistance-0.004) {
                sampledSurface=vec4(anomaly.xyz,anomaly.w>0.0?-8000000.0-anomaly.w:-4000000.0+anomaly.w);
                return;
            }
        }
    }
    if (depth >= 1.0 || depth <= 0.0) return;
    vec3 hit = reconstruct(pixel, depth);
    float distance = length(hit);
    if (distance > MaxRange || distance < 0.04) return;
    if (EntityMaskEnabled != 0) {
        float id = dot(round(texelFetch(EntityMask, pixel, 0).rgb * 255.0), vec3(65536.0, 256.0, 1.0));
        if (id > 0.0) { sampledSurface = vec4(hit, -id); return; }
    }
    float packedColor = 1.0;
    if (CaptureColor != 0) {
        vec3 color = texelFetch(SceneColor, pixel, 0).rgb;
        float mainDepth = texelFetch(SceneDepth, pixel, 0).r;
        float waterDepth = texelFetch(TranslucentDepth, pixel, 0).r;
        float itemDepth = texelFetch(ItemDepth, pixel, 0).r;
        if (waterDepth < mainDepth && waterDepth <= itemDepth) color = texelFetch(TranslucentColor, pixel, 0).rgb;
        if (itemDepth < min(mainDepth, waterDepth)) color = texelFetch(ItemColor, pixel, 0).rgb;
        // pack rgb into one float (+1 so 0 means no colour)
        packedColor = dot(round(clamp(color, 0.0, 1.0) * 255.0), vec3(65536.0, 256.0, 1.0)) + 1.0;
    }
    sampledSurface = vec4(hit, packedColor);
}

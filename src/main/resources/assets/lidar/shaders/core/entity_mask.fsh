#version 150
uniform sampler2D Sampler0;
uniform sampler2D SceneDepth;
uniform sampler2D TranslucentDepth;
uniform sampler2D ItemDepth;
in vec2 texCoord;
flat in vec4 entityId;
out vec4 fragColor;
void main() {
    if (texture(Sampler0, texCoord).a * entityId.a < 0.1) discard;
    ivec2 pixel = ivec2(gl_FragCoord.xy);
    float surface = min(texelFetch(SceneDepth, pixel, 0).r,
                    min(texelFetch(TranslucentDepth, pixel, 0).r, texelFetch(ItemDepth, pixel, 0).r));
    // only tag pixels where the entity is the visible surface
    if (abs(gl_FragCoord.z - surface) > 0.000002) discard;
    fragColor = vec4(entityId.rgb, 1.0);
}

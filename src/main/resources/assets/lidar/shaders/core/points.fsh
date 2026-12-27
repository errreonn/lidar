#version 150

in vec4 vertexColor;
in float distanceFromCamera;
in float pixelCoverage;
uniform float MaxDistance;
uniform float PointHalo;
out vec4 fragColor;

void main() {
    if (distanceFromCamera > MaxDistance) discard;
    vec2 p = gl_PointCoord - vec2(0.5);
    // soft round dot
    float radial = smoothstep(0.0, 1.0, clamp((1.0 - length(p) / 0.5) / (1.0 - 0.5), 0.0, 1.0));
    float fade = max(0.0, 1.0 - pow(max(distanceFromCamera, 0.0) / 25.0, 0.1));
    float halo = PointHalo * exp(-8.0 * dot(p, p));
    float opacity = clamp((radial + halo) * fade * vertexColor.a, 0.0, 1.0);
    if (opacity <= 0.0) discard;
    vec3 color = vertexColor.rgb;
    // pure red = entity points: keep them untouched
    if (!(color.r > 0.99 && color.g < 0.001 && color.b < 0.001)) {
        float depth = smoothstep(2.0, 22.0, distanceFromCamera);
        color *= mix(vec3(1.06, 1.02, 0.96), vec3(0.62, 0.80, 1.12), depth);
        color += color * 0.25 * exp(-24.0 * dot(p, p));
    }
    fragColor = vec4(clamp(color, 0.0, 1.0) * pixelCoverage, opacity);
}

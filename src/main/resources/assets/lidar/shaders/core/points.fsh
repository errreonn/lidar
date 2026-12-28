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
    float radial = clamp((1.0 - length(p) / 0.5) / (1.0 - 0.5), 0.0, 1.0);
    float fade = max(0.0, 1.0 - pow(max(distanceFromCamera, 0.0) / 25.0, 0.1));
    float halo = PointHalo * exp(-8.0 * dot(p, p));
    float opacity = clamp((radial + halo) * fade * vertexColor.a, 0.0, 1.0);
    if (opacity <= 0.0) discard;
    fragColor = vec4(vertexColor.rgb * pixelCoverage, opacity);
}

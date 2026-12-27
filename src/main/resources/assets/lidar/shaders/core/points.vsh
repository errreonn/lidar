#version 150

in vec3 Position;
in vec4 Color;
uniform mat4 ModelViewMat;
uniform mat4 ProjMat;
uniform float PointSize;
uniform float PixelScale;
out vec4 vertexColor;
out float distanceFromCamera;
out float pixelCoverage;

void main() {
    vec4 view = ModelViewMat * vec4(Position, 1.0);
    gl_Position = ProjMat * view;
    vertexColor = Color;
    // boost pure red entity points a bit
    if(Color.r>0.99 && Color.g<0.001 && Color.b<0.001) vertexColor.a*=mix(1.0,1.8,smoothstep(2.0,8.0,length(view.xyz)));
    distanceFromCamera = length(view.xyz);
    // point size in cm -> pixels
    float diameter = PointSize * 0.01 * 400.0 * PixelScale * ProjMat[1][1] / max(-view.z, 0.01);
    gl_PointSize = max(1.0, diameter);
    // fade out sub-pixel points
    pixelCoverage = min(1.0, diameter * diameter);
}

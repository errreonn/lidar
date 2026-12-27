#version 150
in vec3 surfacePosition;
uniform float SourceId;
uniform float Density;
uniform float ClipBottom;
uniform float ClipTop;
out vec4 fragColor;
void main() {
    if(surfacePosition.y<ClipBottom || surfacePosition.y>ClipTop) discard;
    float pattern=fract(sin(dot(floor(gl_FragCoord.xy),vec2(12.9898,78.233))+SourceId)*43758.5453);
    if(pattern>Density) discard;
    fragColor=vec4(surfacePosition,SourceId);
}

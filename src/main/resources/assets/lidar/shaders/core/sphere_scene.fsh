#version 150
uniform sampler2D Sampler0;
uniform int SourceId;
uniform int CaptureColor;
uniform int SurfaceAreaPass;
in vec3 surfacePosition;
in vec4 vertexColor;
in vec2 texCoord;
out vec4 fragColor;
void main() {
    // derivatives before discard
    vec3 normal=cross(dFdx(surfacePosition),dFdy(surfacePosition));
    vec4 color = texture(Sampler0, texCoord) * vertexColor;
    if (color.a < 0.1) discard;
    if(SurfaceAreaPass!=0) {
        float distance=length(surfacePosition),n=length(normal);
        float cosine=n>1e-12?abs(dot(normal/n,surfacePosition/max(distance,1e-8))):1.0;
        fragColor=vec4(distance*distance/max(.002,cosine),0.0,0.0,1.0);
        return;
    }
    float code = 1.0;
    if (SourceId > 0) code = -float(SourceId);
    else if (CaptureColor != 0) code = dot(round(clamp(color.rgb,0.0,1.0)*255.0),vec3(65536.0,256.0,1.0))+1.0;
    fragColor = vec4(surfacePosition,code);
}

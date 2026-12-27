#version 150
in vec3 Position;
in vec4 Color;
in vec2 UV0;
uniform mat4 ModelViewMat;
uniform mat4 ProjMat;
uniform mat4 TextureMat;
uniform vec3 OriginOffset;
out vec3 surfacePosition;
out vec4 vertexColor;
out vec2 texCoord;
void main() {
    surfacePosition = Position + OriginOffset;
    gl_Position = ProjMat * ModelViewMat * vec4(surfacePosition, 1.0);
    vertexColor = Color;
    texCoord = (TextureMat * vec4(UV0, 0.0, 1.0)).xy;
}

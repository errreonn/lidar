#version 150

flat in vec4 sampledSurface;
out vec4 fragColor;

void main() { fragColor = sampledSurface; }

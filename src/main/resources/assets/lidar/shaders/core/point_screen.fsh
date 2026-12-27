#version 150
flat in vec3 pointColor;
out vec4 fragColor;
void main(){float r=length(gl_PointCoord-.5);if(r>.5)discard;fragColor=vec4(pointColor,1.0-smoothstep(.35,.5,r));}

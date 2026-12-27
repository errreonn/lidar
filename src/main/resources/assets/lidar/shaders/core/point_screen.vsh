#version 150
uniform sampler2D Image;
uniform mat4 FrozenPlane;
uniform mat4 View;
uniform mat4 Projection;
uniform vec2 Grid;
uniform float PointSize;
uniform int Kind;
flat out vec3 pointColor;
void main(){
    vec2 cell=vec2(mod(float(gl_VertexID),Grid.x),floor(float(gl_VertexID)/Grid.x));
    float random=fract(sin(dot(cell,vec2(12.9898,78.233)))*43758.5453);
    vec2 uv=(cell+.5+vec2(random-.5,fract(random*17.3)-.5)*.22)/Grid;
    vec2 sampleUV=Kind==2?uv:vec2(uv.x,1.0-uv.y);
    vec3 color=texture(Image,sampleUV).rgb;
    pointColor=Kind==2?pow(max(color,vec3(0)),vec3(1.0/2.2)):color;
    vec4 at=View*FrozenPlane*vec4(uv*2.0-1.0,-1,1);
    gl_Position=Projection*at;
    gl_PointSize=clamp(PointSize*4.0/max(.1,-at.z),1.0,64.0);
    if(max(pointColor.r,max(pointColor.g,pointColor.b))<.007)gl_Position=vec4(2,2,2,1);
}

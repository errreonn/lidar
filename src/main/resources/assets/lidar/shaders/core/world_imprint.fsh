#version 150
uniform sampler2D Image;
uniform int Kind;
in vec2 uv;
out vec4 fragColor;
bool eye(vec2 p,vec2 c,vec2 r){vec2 d=(p-c)/r;return dot(d,d)<1.0;}
void main(){
    vec2 p=vec2(uv.x,1.0-uv.y);
    if(Kind==2){vec3 rgb=pow(max(texture(Image,uv).rgb,vec3(0)),vec3(1.0/2.2))*1.2;float a=clamp(max(rgb.r,max(rgb.g,rgb.b))*7.0,0.0,1.0);if(a<.012)discard;fragColor=vec4(rgb,a);}
    else if(Kind==7){
        vec2 n=vec2((p.x-.5)/.24,(.45-p.y)/.32),r=vec2(106.5+n.x*38.0,94.5-n.y*45.0);
        float mx=r.x-108.0,mw=mx/25.0,mid=126.5-.032*mx*mx,mh=1.0+9.0*sqrt(max(0.0,1.0-mw*mw));
        if(!eye(r,vec2(94,85),vec2(7,6)) && !eye(r,vec2(118,83),vec2(7,7)) && !(abs(mw)<1.0 && abs(r.y-mid)<mh))discard;
        vec3 c=texture(Image,r/vec2(228,265)).rgb;float light=clamp((max(c.r,max(c.g,c.b))-12.0/255.0)*6.0,0.0,.88);
        if(light<.02)discard;fragColor=vec4(light,0,0,clamp(light*3.0,0.0,1.0));
    } else {
        vec3 c=vec3(.10,.008,.025);float a=.75;
        if(p.x>.24 && p.x<.76 && ((p.y>.55 && p.y<.65)||(p.y>.70 && p.y<.79)))c=vec3(.27,.22,.24);
        if(fract(p.y*23.0)<.09 || (p.x>.67 && p.y<.25))discard;
        fragColor=vec4(c,a);
    }
}

#version 150
uniform sampler2D SphereScene;
uniform sampler2D SphereHidden;
uniform sampler2D SphereFactors;
uniform float MaxRange;
out float surfaceArea;

ivec2 cubePixel(vec3 ray) {
    vec3 a=abs(ray);vec2 uv;int face;
    if(a.x>=a.y && a.x>=a.z) {face=ray.x>0.0?0:1;uv=vec2(ray.x>0.0?ray.z:-ray.z,ray.y)/a.x;}
    else if(a.y>=a.z) {face=ray.y>0.0?2:3;uv=vec2(-ray.x,ray.y>0.0?-ray.z:ray.z)/a.y;}
    else {face=ray.z>0.0?4:5;uv=vec2(ray.z>0.0?-ray.x:ray.x,ray.y)/a.z;}
    return ivec2(face%3,face/3)*512+clamp(ivec2((uv*.5+.5)*512.0),ivec2(0),ivec2(511));
}
vec4 hitAt(ivec2 pixel) {
    vec4 hit=texelFetch(SphereScene,pixel,0),hidden=texelFetch(SphereHidden,pixel,0);
    if(hidden.w!=0.0 && (hit.w==0.0 || length(hidden.xyz)<length(hit.xyz)-.004))
        hit=vec4(hidden.xyz,hidden.w>0.0?-8000000.0-hidden.w:-4000000.0+hidden.w);
    return hit;
}
vec3 neighbour(ivec2 pixel,ivec2 offset,vec4 hit) {
    ivec2 low=pixel/512*512;
    vec4 a=hitAt(clamp(pixel+offset,low,low+511));
    vec4 b=hitAt(clamp(pixel-offset,low,low+511));
    vec3 da=a.xyz-hit.xyz,db=hit.xyz-b.xyz;
    float aa=a.w==0.0 || dot(da,da)<1e-12?1e20:dot(da,da);
    float bb=b.w==0.0 || dot(db,db)<1e-12?1e20:dot(db,db);
    return aa<bb?da:db;
}
void main() {
    // area per texel = d^2 / cos(incidence)
    float y=gl_FragCoord.y/512.0*2.0-1.0,angle=gl_FragCoord.x/1024.0*6.28318530718;
    float radius=sqrt(max(0.0,1.0-y*y));
    ivec2 pixel=cubePixel(vec3(radius*cos(angle),y,radius*sin(angle)));
    vec4 hit=hitAt(pixel);float distance=length(hit.xyz);
    surfaceArea=0.0;
    if(hit.w==0.0 || distance<.04 || distance>MaxRange)return;
    if(hit.w> -4000000.0) {
        surfaceArea=texelFetch(SphereFactors,pixel,0).r;
        return;
    }
    vec3 dx=neighbour(pixel,ivec2(1,0),hit),dy=neighbour(pixel,ivec2(0,1),hit);
    vec3 n=cross(dx,dy);float nLength=length(n);
    float cosine=1.0;
    if(nLength>1e-10) {
        n/=nLength;
        ivec2 low=pixel/512*512;
        vec4 a=hitAt(clamp(pixel+ivec2(1,0),low,low+511)),b=hitAt(clamp(pixel-ivec2(1,0),low,low+511));
        vec4 c=hitAt(clamp(pixel+ivec2(0,1),low,low+511)),d=hitAt(clamp(pixel-ivec2(0,1),low,low+511));
        float tolerance=.002+.0002*distance;
        bool plane=(a.w==0.0 || abs(dot(n,a.xyz-hit.xyz))<tolerance) && (b.w==0.0 || abs(dot(n,b.xyz-hit.xyz))<tolerance)
                && (c.w==0.0 || abs(dot(n,c.xyz-hit.xyz))<tolerance) && (d.w==0.0 || abs(dot(n,d.xyz-hit.xyz))<tolerance);
        if(plane)cosine=abs(dot(n,hit.xyz/distance));
    }
    surfaceArea=distance*distance/max(.002,cosine);
}

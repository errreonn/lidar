#version 150
in vec3 Position;
uniform sampler2D SphereScene;
uniform sampler2D SphereHidden;
uniform sampler2D SphereWeights;
uniform int Weighted;
uniform int ScreenSamples;
uniform mat4 InverseViewProjection;
uniform mat4 AimRotation;
uniform vec2 InputSize;
uniform vec3 AimTarget;
uniform float AimAmount;
uniform float OutputWidth;
uniform float OutputHeight;
uniform float MaxRange;
flat out vec4 sampledSurface;
vec3 requestedRay;
ivec2 rayPixel(vec3 ray){vec3 a=abs(ray);
    requestedRay=ray;
    vec2 uv;int face;
    if(a.x>=a.y && a.x>=a.z){face=ray.x>0.0?0:1;uv=vec2(ray.x>0.0?ray.z:-ray.z,ray.y)/a.x;}
    else if(a.y>=a.z){face=ray.y>0.0?2:3;uv=vec2(-ray.x,ray.y>0.0?-ray.z:ray.z)/a.y;}
    else {face=ray.z>0.0?4:5;uv=vec2(ray.z>0.0?-ray.x:ray.x,ray.y)/a.z;}
    return ivec2(face%3,face/3)*512+clamp(ivec2((uv*.5+.5)*512.0),ivec2(0),ivec2(511));
}
ivec2 surfacePixel() {
    if(ScreenSamples!=0){vec4 end=InverseViewProjection*vec4((Position.xy+.5)/InputSize*2.0-1.0,1,1);vec3 ray=normalize(end.xyz/end.w);return rayPixel(normalize(mat3(AimRotation)*ray));}
    if(Weighted==0)return ivec2(Position.xy);
    ivec2 tile=ivec2(Position.xy);
    float random=fract(Position.x);
    for(int level=1;level>=0;level--) {
        ivec2 child=tile*2;
        vec4 weights=vec4(texelFetch(SphereWeights,child,level).r,texelFetch(SphereWeights,child+ivec2(1,0),level).r,
                          texelFetch(SphereWeights,child+ivec2(0,1),level).r,texelFetch(SphereWeights,child+ivec2(1,1),level).r);
        float value=random*dot(weights,vec4(1.0));int selected=3;
        if(value<weights.x){selected=0;random=value/max(weights.x,1e-20);}
        else if(value<weights.x+weights.y){selected=1;random=(value-weights.x)/max(weights.y,1e-20);}
        else if(value<weights.x+weights.y+weights.z){selected=2;random=(value-weights.x-weights.y)/max(weights.z,1e-20);}
        else random=(value-weights.x-weights.y-weights.z)/max(weights.w,1e-20);
        tile=child+ivec2(selected%2,selected/2);
    }
    float jitter=fract(sin(dot(vec2(Position.x,Position.z),vec2(12.9898,78.233)))*43758.5453);
    float y=(float(tile.y)+clamp(random,.0001,.9999))/512.0*2.0-1.0,angle=(float(tile.x)+jitter)/1024.0*6.28318530718;
    float radius=sqrt(max(0.0,1.0-y*y));vec3 ray=vec3(radius*cos(angle),y,radius*sin(angle)),a=abs(ray);
    if(AimAmount>0.0)ray=normalize(mix(ray,AimTarget,AimAmount));
    return rayPixel(ray);

}
vec4 hitAt(ivec2 pixel) {
    vec4 hit=texelFetch(SphereScene,pixel,0),hidden=texelFetch(SphereHidden,pixel,0);
    if(hidden.w!=0.0 && (hit.w==0.0 || length(hidden.xyz)<length(hit.xyz)-.004))
        hit=vec4(hidden.xyz,hidden.w>0.0?-8000000.0-hidden.w:-4000000.0+hidden.w);
    return hit;
}
vec4 refinePlane(vec4 hit,ivec2 pixel) {
    if(Weighted==0 || hit.w==0.0)return hit;
    ivec2 local=pixel%512;
    if(local.x==0 || local.y==0 || local.x==511 || local.y==511)return hit;
    vec4 a=hitAt(pixel+ivec2(1,0)),b=hitAt(pixel-ivec2(1,0)),c=hitAt(pixel+ivec2(0,1)),d=hitAt(pixel-ivec2(0,1));
    if(a.w==0.0 || b.w==0.0 || c.w==0.0 || d.w==0.0)return hit;
    vec3 normal=cross(a.xyz-b.xyz,c.xyz-d.xyz);float n=length(normal);
    if(n<1e-10)return hit;normal/=n;
    float tolerance=.00001+.0000005*length(hit.xyz);
    // neighbours must be collinear and coplanar
    vec3 da=a.xyz-hit.xyz,db=b.xyz-hit.xyz,dc=c.xyz-hit.xyz,dd=d.xyz-hit.xyz;
    if(dot(da,db)>=0.0 || dot(dc,dd)>=0.0
            || length(cross(da,db))>tolerance*(length(da)+length(db))
            || length(cross(dc,dd))>tolerance*(length(dc)+length(dd)))return hit;
    if(max(max(abs(dot(normal,a.xyz-hit.xyz)),abs(dot(normal,b.xyz-hit.xyz))),
           max(abs(dot(normal,c.xyz-hit.xyz)),abs(dot(normal,d.xyz-hit.xyz))))>tolerance)return hit;
    float denominator=dot(normal,requestedRay);
    if(abs(denominator)<.001)return hit;
    float distance=dot(normal,hit.xyz)/denominator;
    vec3 position=requestedRay*distance;
    vec3 first=cross(da,dc),second=cross(db,dd),shift=position-hit.xyz;
    if(length(first)<1e-10 || length(second)<1e-10
            || abs(dot(first,shift))>tolerance*length(first)
            || abs(dot(second,shift))>tolerance*length(second))return hit;
    float neighbourhood=max(length(a.xyz-b.xyz),length(c.xyz-d.xyz));
    if(distance<=0.0 || distance>MaxRange || length(position-hit.xyz)>neighbourhood)return hit;
    return vec4(position,hit.w);
}
void main() {
    gl_Position=vec4((mod(Position.z,OutputWidth)+0.5)/OutputWidth*2.0-1.0,
                    (floor(Position.z/OutputWidth)+0.5)/OutputHeight*2.0-1.0,0.0,1.0);
    gl_PointSize=1.0;
    ivec2 pixel=surfacePixel();
    vec4 hit=refinePlane(hitAt(pixel),pixel);
    float distance=length(hit.xyz);
    sampledSurface=distance<0.04 || distance>MaxRange?vec4(0.0):hit;
}

#version 150

uniform sampler2D CloudSampler;
uniform sampler2D HistorySampler;
uniform int HitKind;
uniform float HitProgress;
uniform float HitStrength;
uniform float HitRecovery;
uniform vec2 HitShift;
uniform vec2 SourceSize;
uniform vec2 DisplaySize;
uniform float PixelScale;
uniform float Time;
uniform float Strength;
uniform float Softness;
uniform float AnomalyNoise;
in vec2 texCoord;
out vec4 fragColor;

float noise(vec2 p) {
    vec3 a = fract(vec3(p.xyx) * 0.1031);
    a += dot(a, a.yzx + 33.33);
    return fract((a.x + a.y) * a.z);
}

void main() {
    vec2 pixel = 1.0 / SourceSize;
    float effect = clamp(Strength / 0.4, 0.0, 2.0);
    float frame = floor(Time * 60.0);
    // tracking wobble
    float row = floor(texCoord.y * 120.0);
    float trackingGate = step(0.95, noise(vec2(row, floor(Time * 8.0))));
    float tracking = trackingGate * pow(max(0.0, 1.0 - abs(fract(texCoord.y * 120.0) - 0.5) * 2.0), 3.0);
    float belt = sin(texCoord.y * 6.2831853 + Time * 0.01) * 0.1;
    float displacement = (belt + tracking * (noise(vec2(row, frame)) - 0.5) * 0.386667) * effect;
    vec2 uv = clamp(texCoord + vec2(displacement * PixelScale / DisplaySize.x, 0.0), pixel * 0.5, 1.0 - pixel * 0.5);
    // random tearing
    float tear=step(0.82,noise(vec2(floor(texCoord.y*24.0),floor(Time*9.0))));
    uv.x=clamp(uv.x+tear*(noise(vec2(frame,row))-0.5)*AnomalyNoise*0.032,pixel.x*0.5,1.0-pixel.x*0.5);

    float hitFade=HitStrength*(1.0-smoothstep(.35,1.0,HitProgress));
    float brokenRow=fract(.37+HitShift.y*.7+sin(Time*3.0)*.015);
    float brokenBand=1.0-smoothstep(.006,.035,abs(texCoord.y-brokenRow));
    if(HitKind==1)uv.x=clamp(uv.x+(sin(row*.8+Time*50.0)*.019+brokenBand*HitShift.x*.25)*hitFade,0.0,1.0);
    if(HitKind==9 && HitProgress>.45)uv.x=clamp(uv.x+sin(Time*200.0)*.028*(1.0-HitProgress),0.0,1.0);

    vec3 center = texture(CloudSampler, uv).rgb;
    // blur
    vec2 blur = pixel * PixelScale * (0.65 + Softness * 0.65);
    vec3 soft = center * 0.48;
    soft += texture(CloudSampler, uv + vec2(blur.x, 0.0)).rgb * 0.17;
    soft += texture(CloudSampler, uv - vec2(blur.x, 0.0)).rgb * 0.17;
    soft += texture(CloudSampler, uv + vec2(0.0, blur.y)).rgb * 0.09;
    soft += texture(CloudSampler, uv - vec2(0.0, blur.y)).rgb * 0.09;
    vec3 color = mix(center, soft, Softness * 0.35);

    // chromatic split
    float chromaOffset = 0.0004 * effect+(HitKind==1?.012*hitFade:0.0);
    float red = texture(CloudSampler, uv + vec2(chromaOffset, 0.0)).r;
    float blue = texture(CloudSampler, uv - vec2(chromaOffset, 0.0)).b;
    float colorSplit=max(min(1.0,effect)*.6,HitKind==1?hitFade*.85:0.0);
    color.r = mix(color.r, red, colorSplit);
    color.b = mix(color.b, blue, colorSplit);
    if(HitKind==1)color=mix(color,texture(HistorySampler,clamp(vec2(texCoord.x-HitShift.x*.3,texCoord.y),0.0,1.0)).rgb,brokenBand*.94*hitFade);
    if(HitKind==2){
        vec2 border=min(texCoord-vec2(.20,.20),vec2(.72,.76)-texCoord);
        float hitPatch=smoothstep(0.0,.018,min(border.x,border.y));
        hitPatch*=step(HitRecovery,noise(floor(texCoord*vec2(24.0,16.0))));
        color=mix(color,texture(HistorySampler,texCoord).rgb,hitPatch*.97*(1.0-smoothstep(.65,1.0,HitProgress)));
    }
    if(HitKind==9 && HitProgress<=.45)color=texture(HistorySampler,texCoord).rgb;
    float lines = 0.5 + 0.5 * cos(texCoord.y * 120.0 * 6.2831853);
    // scanlines
    color *= 1.0 - clamp(effect * 0.736508, 0.0, 0.95) * lines;
    vec2 cell = fract(uv * vec2(100.0, 50.0));
    float phosphor = (1.0 - smoothstep(0.88, 1.0, cell.x)) * (1.0 - smoothstep(0.85, 1.0, cell.y));
    color *= mix(1.0, phosphor, 0.1 * min(effect, 1.5));
    // vignette
    vec2 edge = texCoord * 2.0 - 1.0;
    color *= 1.0 - min(1.0, effect) * 0.1 * dot(edge, edge);
    float grain = noise(gl_FragCoord.xy + vec2(frame * 17.0, frame * 3.0)) - 0.5;
    // convert to display gamma
    color = pow(max(color, vec3(0.0)), vec3(1.0 / 2.2)) * 1.2;
    color = color * 0.97 + vec3(0.03 * min(1.0, effect));
    // grain and rolling line
    float trace = pow(0.5 + 0.5 * cos((uv.y - Time * 8.0) * 6.2831853), 96.0);
    color += grain * 0.05 * effect;
    color += vec3(trace * 0.4 * 0.035 * effect + tracking * 0.386667 * 0.025 * effect);
    fragColor = vec4(clamp(color, 0.0, 1.0), 1.0);
}

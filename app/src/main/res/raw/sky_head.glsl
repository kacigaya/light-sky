#version 300 es
precision highp float;
out vec4 o;
uniform vec2 uRes, uCam, uSun, uW, uBand;
uniform float uHz, uT, uCover, uDens, uDark, uWet, uSnow, uFog, uFlash, uFx, uNight, uLim, uMode, uGround, uStars, uGlass, uSide, uTrees, uSeed, uRel;
uniform vec3 uZen, uHor, uSunC, uAmb, uMoon;
uniform sampler2D uNoise, uCloud, uCloudNext, uScene;
uniform float uMix;
float H1(float n){
    return fract(sin(n*127.1)*43758.5453);
}
float H2(vec2 p){
    p=fract(p*vec2(123.34,456.21));
    p+=dot(p,p+45.32);
    return fract(p.x*p.y);
}
float IG(vec2 p){
    return fract(52.9829189*fract(dot(p,vec2(.06711056,.00583715))));
}
vec3 H3(vec2 p){
    float n=H2(p);
    return vec3(n,H2(p+n+3.1),H2(p+n+7.7));
}
float N3(vec3 x){
    vec3 p=floor(x),f=fract(x);
    f=f*f*(3.-2.*f);
    vec2 u=p.xy+vec2(37.,239.)*p.z+f.xy;
    vec2 r=textureLod(uNoise,(u+.5)/256.,0.).yx;
    return mix(r.x,r.y,f.z);
}
float N2(vec2 x){
    vec2 p=floor(x),f=fract(x);
    f=f*f*(3.-2.*f);
    return textureLod(uNoise,(p+f+.5)/256.,0.).x;
}
float F2(vec2 p){
    return .5*N2(p)+.25*N2(p*2.03+7.)+.125*N2(p*4.1+3.)+.0625*N2(p*8.2+1.);
}
vec2 Scr(){
    return (gl_FragCoord.xy-vec2(.5*uRes.x,uHz*uRes.y))/uRes.x;
}
vec3 Ray(vec2 s){
    return normalize(vec3(s.x*1.1,s.y,1.));
}
vec3 Sky(vec3 d,vec3 sd){
    float e=clamp(d.y*1.5,0.,1.),mu=max(dot(d,sd),0.);
    vec3 c=mix(uHor,uZen,pow(e,.55));
    return c+uSunC*(.10*pow(mu,5.)*(1.-e*.6)+.22*pow(mu,40.));
}

float Ridge(float x,float k,float s){
    return F2(vec2(x*k+s,s))-.47;
}
float Tree(vec2 p,float sd){
    float c=0.;
    for(int j=-1; j<=1; j++){
        float id=floor(p.x)+float(j);
        vec3 r=H3(vec2(id,sd));
        float ht=.7+1.7*r.x*r.x+.5*r.y,x=abs(p.x-(id+.5+(r.z-.5)*.7)),y=p.y;
        float saw=fract((ht-y)*(3.4+r.y));
        float w=max((ht-y)*.23,0.)*(.55+.6*saw)+.02*step(y,ht);
        w*=step(y,ht);
        float e=fwidth(p.x)*1.2+.02;
        c=max(c,(1.-smoothstep(w-e,w+e*.3,x))*step(y,ht));
    }
    return c;
}
vec3 Moon(vec2 q,float f,out float a){
    float r=length(q);
    a=1.-smoothstep(.985,1.01,r);
    float z=sqrt(max(1.-r*r,0.));
    vec3 n=vec3(q,z);
    float th=6.28318*f;
    vec3 l=vec3(sin(th),0.,-cos(th));
    vec3 b=vec3(0.);
    float alb=.0;
    vec2 u=q*(1.+.25*r*r);
    float m=smoothstep(.40,.56,F2(u*1.7+vec2(3.3,8.1)))*.42;
    for(int k=0; k<4; k++){
        float sc=2.6*pow(1.9,float(k));
        vec2 g=u*sc+float(k)*11.3,id=floor(g);
        for(int j=0; j<9; j++){
            vec2 c=id+vec2(float(j%3)-1.,float(j/3)-1.);
            vec3 h=H3(c+float(k)*17.);
            if(h.z<.45)continue;
            vec2 v=g-c-.15-.7*h.xy;
            float R=.12+.26*h.z*h.z,e=length(v)/R;
            if(e<1.5){
                float rim=smoothstep(.55,1.,e)*(1.-smoothstep(1.,1.45,e));
                float w=1./(1.+float(k)*.45);
                b.xy+=v/R*(e<1.?-1.:.6)*rim*w*.55;
                alb+=rim*.07*w-(1.-smoothstep(0.,.9,e))*.045*w;
            }
        }
    }
    n=normalize(n+vec3(b.xy,0.));
    alb+=.80-m+.20*(F2(u*9.)-.47);
    float ray=pow(max(0.,1.-length(u-vec2(-.12,-.62))*1.1),2.)*.22;
    alb+=ray*(.6+.8*N2(vec2(atan(u.y+.62,u.x+.12)*9.,2.)));
    float li=smoothstep(-.02,.13,dot(n,l))*(.62+.38*max(dot(n,l),0.));
    return vec3(1.,.965,.90)*alb*(li*1.7+.045);
}
vec3 Tone(vec3 c){
    c*=.66;
    c=(c*(2.51*c+.03))/(c*(2.43*c+.59)+.14);
    return pow(clamp(c,0.,1.),vec3(1./2.2));
}
void main(){
    vec2 s=Scr();
    float px=1./uRes.x;
    if(uMode>.5){
        vec2 q=(gl_FragCoord.xy-.5*uRes)/uRes.x;
        float a;
        vec2 c=(q-uSun)/uMoon.y;
        float t=.35;
        c=mat2(cos(t),-sin(t),sin(t),cos(t))*c;
        vec3 m=Moon(c,uMoon.z,a);
        vec3 bg=vec3(.004,.006,.012);
        vec2 g=gl_FragCoord.xy/uRes.x*26.;
        vec3 h=H3(floor(g));
        bg+=smoothstep(.12,.0,length(fract(g)-.2-.6*h.xy))*step(.72,h.z)*vec3(.5,.55,.7);
        bg+=vec3(.05,.055,.07)*exp(-3.*max(length(c)-1.,0.));
        o=vec4(Tone(mix(bg,m,a)),1.);
        return;
    }
    vec2 sc=s+uCam*.05;
    vec3 d=Ray(vec2(sc.x,max(sc.y,0.))),sd=Ray(uSun);
    vec3 c=Sky(d,sd);
    if(uStars>.01){
        vec2 g=(s+uCam*.02)*46.;
        vec3 h=H3(floor(g));
        float tw=.7+.3*sin(uT*(1.5+3.*h.x)+h.y*40.);
        float b=pow(h.z,14.);
        float st=smoothstep(.06+.10*b,.0,length(fract(g)-.15-.7*h.xy))*step(.84,h.z)*(.18+2.6*b)*tw;
        vec2 g2=(s+uCam*.02)*105.;
        vec3 h2=H3(floor(g2)+9.);
        st+=smoothstep(.22,.0,length(fract(g2)-.2-.6*h2.xy))*step(.90,h2.z)*.12;
        float ty=(uRes.y-gl_FragCoord.y)/uRes.x;
        if(uLim>.5)st*=mix(.3,1.,max(smoothstep(uBand.x-.05,uBand.x+.15,ty),smoothstep(.58,.75,gl_FragCoord.x/uRes.x)));
        vec2 mq=mat2(.80,.60,-.60,.80)*(s-vec2(.05,.75));
        float band=exp(-mq.x*mq.x*16.);
        float dust=F2(mq*vec2(6.,2.5)+4.),lane=smoothstep(.30,.62,F2(mq*vec2(9.,2.2)+20.)+.10-.10*exp(-mq.x*mq.x*90.));
        float mw=band*(.25+1.5*dust*dust)*(.35+.65*lane);
        st*=1.+band*1.2;
        c+=uStars*smoothstep(.02,.45,s.y)*(st*mix(vec3(1.,.86,.72),vec3(.76,.86,1.),h.x)+mw*vec3(.050,.055,.085));
    }
    if(uMoon.x>.01){
        float a;
        vec2 q=(sc-uSun)/uMoon.y;
        vec3 m=Moon(q,uMoon.z,a);
        c=mix(c,max(c,m*uMoon.x),a);
        c+=uMoon.x*(.02+.5*(.5-.5*cos(6.28318*uMoon.z)))*vec3(.10,.12,.17)*exp(-1.2*max(length(q)-1.,0.));
    }
    float sunR=length(sc-uSun);
    if(uMoon.x<.01)c+=uSunC*(1.-uNight)*(1.-uDark)*(9.*(1.-smoothstep(.018,.034,sunR))+1.5*exp(-sunR*19.));
    vec2 uv=gl_FragCoord.xy/uRes;
    vec4 k=mix(textureLod(uCloud,uv,0.),textureLod(uCloudNext,uv,0.),uMix);
    c=c*(1.-k.a)+k.rgb*k.rgb*4.;
    if(uFlash>.01)c+=vec3(.75,.82,1.)*uFlash*k.a*(.15+k.rgb.g)*1.1*exp(-3.2*length(vec2(s.x-uFx*.35,s.y-.42)));
    if(uMoon.x<.01)c+=uSunC*(1.-uNight)*.16*exp(-sunR*5.5)*(1.-.75*uDark);
    if(uFlash>.01){
        float y=s.y,x=uFx*.35+(F2(vec2(y*5.,uFx*9.))-.47)*.42+(N2(vec2(y*34.,uFx*5.))-.5)*.035;
        float w=abs(s.x-x);
        float on=smoothstep(.0,.03,y)*smoothstep(.56,.50,y);
        c+=uFlash*on*(vec3(.8,.87,1.)*(.0011/(w+.0007))+vec3(.35,.42,.8)*.016/(w+.05));
        c+=uFlash*vec3(.10,.12,.18);
    }
    float fg=smoothstep(.30,.0,s.y)*(.12*min(1.,uCover*2.)+.88*uFog);
    c=mix(c,uHor*(1.-.25*uDark),fg*.8);
    if(uGround>.01){
        vec3 lit=uAmb*.55+uSunC*(.10+.25*max(uSun.y,0.));
        vec3 haze=uHor*(1.-.22*uDark);
        vec3 g1=mix(vec3(.10,.13,.16),vec3(.75,.80,.88),uSnow*.8),g2=mix(vec3(.055,.085,.062),vec3(.50,.56,.62),uSnow*.7),g3=mix(vec3(.030,.052,.034),vec3(.26,.30,.34),uSnow*.6);
        float X=uSeed+s.x+uCam.x*.02,h,m;
        h=.055*uRel+.20*uRel*Ridge(X,2.2,3.7)+.03*Ridge(X,11.,8.);
        m=1.-smoothstep(-px,px,s.y-h);
        c=mix(c,mix(g1*lit,haze,.70-.12*smoothstep(h-.10,h,s.y)),m);
        X=uSeed+s.x+uCam.x*.035;
        h=.005+.22*uRel*Ridge(X,2.9,12.3)+.04*Ridge(X,16.,2.);
        m=1.-smoothstep(-px,px,s.y-h);
        c=mix(c,mix(g1*lit*.8,haze,clamp(.50+(h-s.y)*1.6+uFog*.3,0.,.92)),m);
        if(uNight>.2){
            vec2 g=vec2(X*90.,(s.y-h)*90.);
            vec3 r=H3(floor(g));
            float on=step(.80,r.z)*smoothstep(-.10,-.02,s.y-h)*step(s.y-h,-.006)*smoothstep(.45,.6,F2(vec2(X*5.,3.)));
            c+=uNight*on*smoothstep(.34,.0,length(fract(g)-.5))*vec3(1.,.62,.28)*(.8+.9*r.x)*(.85+.15*sin(uT*2.+r.y*50.));
        }
        float bk=uFog*.5;
        X=uSeed+s.x+uCam.x*.06;
        for(int i=0; i<3; i++){
            float k=float(i);
            h=-.050-.030*k+.24*uRel*Ridge(X+k*.07,2.4,21.7);
            float S=70.-8.*k;
            m=1.-smoothstep(-px,px,s.y-h);
            if(uTrees>.5)m=max(m,Tree(vec2(X*S+k*7.3,(s.y-h)*S+.3),1.+k));
            c=mix(c,mix(g2*lit*(1.-.12*k),haze,clamp(.42-.10*k+bk+(h-s.y)*2.2,0.,.86)),m);
        }
        X=uSeed+s.x+uCam.x*.10;
        for(int i=0; i<4; i++){
            float k=float(i);
            h=-.150-.045*k+.20*uRel*Ridge(X+k*.11,1.9,33.1);
            float S=34.-4.5*k;
            m=1.-smoothstep(-px,px,s.y-h);
            if(uTrees>.5)m=max(m,Tree(vec2(X*S+k*5.1,(s.y-h)*S+.35),5.+k));
            float tx=.75+.5*N2(vec2(X*190.,s.y*120.));
            c=mix(c,mix(g3*lit*(1.-.17*k)*tx,haze,clamp(.17-.055*k+bk*.6+(h-s.y)*.9,0.,.6)),m);
        }
    }
    o=vec4(Tone(c),1.);
}

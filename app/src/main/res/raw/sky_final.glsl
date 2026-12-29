vec3 Bead(vec2 p,float S,float sd,float amt){
    vec2 g=p*S+sd,id=floor(g),f=fract(g)-.5;
    vec3 r=H3(id+sd);
    if(r.z>amt)return vec3(0.);
    float life=fract(uT*(.02+.03*r.x)+r.y),R=mix(.10,.36,r.x*r.x)*smoothstep(0.,.12,life)*smoothstep(1.,.9,life);
    vec2 v=f-(r.xy-.5)*(1.-2.*R)*.9;
    v.y*=.88;
    v.x*=1.+.15*sin(r.x*30.+atan(v.y,v.x)*2.);
    float e=length(v)/max(R,.001);
    return e<1.?vec3(v/R,1.-e*e):vec3(0.);
}
vec3 Run(vec2 p,float S,float sd,float amt,out float clr){
    clr=0.;
    vec2 g=vec2(p.x*S,p.y*S*.22);
    float col=floor(g.x);
    float r0=H1(col+sd);
    g.y+=uT*(.10+.12*r0)+r0*9.;
    vec2 id=vec2(col,floor(g.y));
    vec3 r=H3(id+sd);
    if(r.z>amt)return vec3(0.);
    vec2 f=vec2(fract(g.x)-.5,fract(g.y));
    float y=f.y;
    float wob=sin(p.y*34.+r.x*20.)*.06+sin(p.y*13.+r.y*9.)*.10;
    float x0=(r.x-.5)*.42+wob;
    float tt=fract(uT*(.13+.1*r.y)+r.x);
    float yc=.80-.62*(tt+.05*sin(tt*25.));
    float R=.13+.07*r.y;
    vec2 v=vec2(f.x-x0,(y-yc)/.22);
    v.y*=v.y>0.?.62:1.;
    float e=length(v)/R;
    float tr=smoothstep(yc,yc+.03,y)*smoothstep(yc+.55,yc+.08,y);
    clr=tr*smoothstep(.16,.09,abs(f.x-x0));
    vec3 a=e<1.?vec3(v/R,1.-e*e):vec3(0.);
    if(a.z<=0.&&tr>.02){
        float by=p.y*S*1.9;
        vec3 q=H3(vec2(floor(by),col));
        vec2 w=vec2(f.x-x0-(q.x-.5)*.09,(fract(by)-.5)/1.9);
        float rr=.025+.05*q.y;
        float ee=length(w)/rr;
        if(ee<1.&&q.z>.35)a=vec3(w/rr,(1.-ee*ee)*tr);
    }
    return a;
}
float Streak(vec2 p,float S,float sp,float sd){
    p.x+=p.y*.10;
    vec2 g=vec2(p.x*S,p.y*S*.055+uT*sp);
    float c=floor(g.x);
    g.y+=H1(c+sd)*13.;
    vec3 r=H3(vec2(c,floor(g.y))+sd);
    float x=abs(fract(g.x)-.2-.6*r.x),y=fract(g.y);
    return step(.45,r.z)*smoothstep(.09,.0,x)*smoothstep(.0,.35,y)*smoothstep(.75,.35,y);
}
void main(){
    vec2 uv=gl_FragCoord.xy/uRes,p=gl_FragCoord.xy/uRes.x;
    vec3 c;
    float yt=(uRes.y-gl_FragCoord.y)/uRes.x;
    if(uGlass>.01){
        float quiet=uLim>.5?mix(.17,1.,smoothstep(uBand.x-.10,uBand.x+.15,yt+max(uv.x-.60,0.)*1.1)):1.;
        float am=uGlass*quiet,c1,c2;
        vec3 a=Run(p,5.,3.,am*.62,c1),b=Run(p+.37,8.,11.,am*.5,c2),k=a.z>0.?a:b;
        if(k.z<=0.)k=Bead(p,13.,5.,am*.42);
        if(k.z<=0.)k=Bead(p,26.,2.,am*.5);
        if(k.z<=0.)k=Bead(p,48.,8.,am*.42);
        float clr=max(c1,c2),lod=mix(0.,2.5,uGlass)*(1.-clr*.8);
        lod=max(lod-1.*step(uRes.x,300.),0.);
        c=textureLod(uScene,uv,lod).rgb;
        c=mix(c,vec3(dot(c,vec3(.3,.6,.1))),.10*uGlass*(1.-clr))+.018*uGlass*(1.-clr);
        c+=.10*uWet*(Streak(p,34.,2.6,1.)+.7*Streak(p,60.,3.2,5.)+.5*Streak(p,95.,3.6,9.));
        if(k.z>0.){
            float z=sqrt(max(k.z,0.));
            vec2 n=k.xy;
            vec2 u=uv-n*(1.2-z)*vec2(.34,.30)*uRes.x/uRes.yy;
            u.y=mix(u.y,uHz+.24,.25);
            vec3 q=textureLod(uScene,clamp(u,.01,.99),1.2).rgb;
            float rim=smoothstep(.0,.45,k.z);
            q*=mix(.38,1.08,rim);
            q*=1.-.28*n.y*(1.-z*.5);
            q+=.55*smoothstep(.30,.0,length(n-vec2(-.34,.46)))*max(max(uHor.r,uHor.g),.05);
            c=mix(c,q,smoothstep(0.,.12,k.z));
        }
    }
    else c=textureLod(uScene,uv,0.).rgb;
    if(uGlass<=.01&&uWet>.01)c+=.10*uWet*(Streak(p,34.,2.6,1.)+.7*Streak(p,60.,3.2,5.)+.5*Streak(p,95.,3.6,9.));
    if(uSnow>.01){
        float f=0.;
        for(int i=0; i<6; i++){
            float k=float(i),S=5.+k*4.2;
            vec2 g=p*S;
            g.y+=uT*(.75+.10*k);
            g.x+=sin(uT*.45+k*2.+g.y*.35)*.55+uT*.12*(k-1.);
            vec2 id=floor(g);
            vec3 r=H3(id+k*31.);
            float R=(.05+.11*r.z)*(i<1?1.5:1.),e=length(fract(g)-.2-.6*r.xy);
            f+=step(.50,r.z)*smoothstep(R,i<2?0.:R*.4,e)*(i<1?.45:.92-.07*k);
        }
        vec3 w=mix(vec3(.62,.68,.80),vec3(1.),clamp(uAmb.g*2.,0.,1.));
        c=mix(c,w,clamp(f,0.,1.)*uSnow);
    }
    c+=(IG(gl_FragCoord.xy)-.5)*.010;
    if(uLim>.5){
        vec3 l=pow(max(c,0.),vec3(2.2));
        float L=dot(l,vec3(.2126,.7152,.0722));
        vec2 sn=vec2(uSun.x+.5,(1.-uHz)*uRes.y/uRes.x-uSun.y);
        float glow=exp(-9.*length(vec2(uv.x,yt)-sn))*max(smoothstep(uEnd,uEnd+.16,uv.x)*smoothstep(.26,.34,yt),smoothstep(uBand.x,uBand.x+.12,yt));
        float side=uSide*smoothstep(uEnd,uEnd+.16,uv.x)*(.44*exp(-17.*(1.04-uv.x)*(1.04-uv.x)-2.2*(yt-.66)*(yt-.66))*smoothstep(.20,.42,yt)+1.1*glow*glow+.35*glow);
        float lim=min(mix(.136+side,.85+.15*glow,smoothstep(uBand.x,uBand.x+.36,yt)),1.);
        lim=min(lim,mix(1.,.105,smoothstep(uBand.y-.15,uBand.y+.01,yt)));
        float kk=mix(1./(1.+L*(1./lim-1.)),min(1.,lim*pow(max(L,1e-4),-.42)),smoothstep(.2,.6,uCover));
        l*=kk;
        l=max(mix(vec3(L*kk),l,1.+.55*(1.-kk)),0.);
        l*=mix(vec3(1.),vec3(.80,1.10,1.26),(1.-kk)*mix(.5,.85,smoothstep(.1,.5,uCover)));
        l*=min(1.,L*kk/max(dot(l,vec3(.2126,.7152,.0722)),1e-5));
        c=pow(l,vec3(1./2.2));
    }
    o=vec4(c,1.);
}

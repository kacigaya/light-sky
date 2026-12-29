const float B=1.2,TH=1.1;
float D(vec3 p,int k){
    float h=(p.y-B)/TH;
    vec3 q=p*vec3(1.5,2.,1.5)+vec3(uW.x,uT*.012,uW.y);
    float f=.5*N3(q);
    q=q*2.02+1.7;
    f+=.25*N3(q);
    if(k>2){
        q=q*2.03+vec3(0.,uT*.03,0.);
        f+=.125*N3(q);
    }
    if(k>3){
        q=q*2.01;
        f+=.070*N3(q);
        q=q*2.3;
        f+=.045*N3(q);
    }
    else f+=k>2?.055:.118;
    float g=N2(p.xz*.23+uW*.25)-.5;
    float s=smoothstep(0.,.14,h)*smoothstep(1.,.3,h);
    return clamp((f+g*.16-mix(.70,.30,uCover)-(1.-s)*.34)*uDens,0.,1.);
}
void main(){
    vec2 s=Scr()+uCam*.05;
    vec3 d=Ray(s),sd=Ray(uSun);
    if(d.y<.015||uCover<.02){
        o=vec4(0.);
        return;
    }
    float t0=B/d.y,t1=min((B+TH)/d.y,t0+9.),mu=dot(d,sd);
    const int N=44;
    float dt=(t1-t0)/float(N),t=t0+dt*IG(gl_FragCoord.xy);
    float hg=mix(.6*.51/pow(1.49-1.4*mu,1.5),.32,.45);
    vec3 col=vec3(0.);
    float T=1.;
    vec3 L=normalize(vec3(sd.x*1.2,max(sd.y,.12)+.25,sd.z*.55));
    for(int i=0; i<N; i++){
        if(T<.02||t>40.)break;
        vec3 p=d*t;
        float n=D(p,4);
        if(n>.004){
            float h=(p.y-B)/TH;
            float l=D(p+L*.12,3)*.8+D(p+L*.32,3)+D(p+L*.7,2)*1.3;
            float beer=max(exp(-l*2.6),.22*exp(-l*.6));
            float pow_=1.-exp(-n*5.);
            vec3 c=uSunC*beer*hg*mix(1.,pow_,.45)*2.3+uAmb*mix(.30,1.15,h*h)*(1.-.62*uDark*(1.-h*.7));
            c=mix(uHor,c,exp(-max(t-3.,0.)*(.055+.12*uFog)));
            float a=1.-exp(-n*dt*6.5);
            col+=T*a*c;
            T*=1.-a;
        }
        t+=dt;
    }
    float fade=smoothstep(.015,.10,d.y);
    o=vec4(sqrt(clamp(col*fade/4.,0.,1.)),(1.-T)*fade);
}

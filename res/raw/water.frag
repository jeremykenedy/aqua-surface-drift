precision highp float;
varying vec2 vUv;
uniform float uTime,uAspect,uWater,uLight,uRipples,uShimmer,uClose,uDepth,uHeight,uReflection,uCaustics;
float hash(vec2 p){return fract(sin(dot(p,vec2(127.1,311.7)))*43758.5453);}
float noise(vec2 p){vec2 i=floor(p),f=fract(p);f=f*f*(3.0-2.0*f);return mix(mix(hash(i),hash(i+vec2(1,0)),f.x),mix(hash(i+vec2(0,1)),hash(i+vec2(1)),f.x),f.y);}
float wave(vec2 p){float t=uTime;float h=0.0;float a=0.15;mat2 turn=mat2(.8,-.6,.6,.8);for(int i=0;i<5;i++){vec2 q=p+vec2(t*.62,-t*.41);h+=a*(sin(q.x+sin(q.y*.77))*.65+sin(q.y*.94+cos(q.x*.63))*.35);p=turn*p*1.93;t*=1.13;a*=mix(.38,.56,uRipples*.5);}return h*uHeight;}
vec3 sky(vec3 d){float dusk=step(.5,uLight)*(1.0-step(1.5,uLight));float night=step(1.5,uLight);vec3 top=mix(vec3(.13,.38,.63),vec3(.23,.16,.28),dusk);top=mix(top,vec3(.012,.025,.07),night);vec3 horizon=mix(vec3(.76,.88,.91),vec3(1.0,.51,.27),dusk);horizon=mix(horizon,vec3(.08,.13,.24),night);vec3 c=mix(horizon,top,smoothstep(-.05,.8,d.y));vec2 cloud=d.xz/max(.1,d.y+.15);float n=noise(cloud*.8+uTime*.018)*.6+noise(cloud*1.7-uTime*.013)*.3;c=mix(c,mix(vec3(.95,.97,1),vec3(.08,.12,.2),night),smoothstep(.46,.76,n)*.68);return c;}
float caustic(vec2 p){vec2 q=p;float v=0.0;for(int i=0;i<3;i++){q=mat2(.8,-.6,.6,.8)*q*1.63+vec2(uTime*.22,-uTime*.17);float n=abs(sin(q.x+sin(q.y))+sin(q.y+cos(q.x)));v+=pow(max(0.0,1.0-n),9.0)*.45;}return v;}
void main(){
 vec2 uv=(vUv-.5)*vec2(uAspect,1);vec3 ro=vec3(uTime*.035, mix(3.8,2.7,uClose),uTime*.055);vec3 rd=normalize(vec3(uv.x,uv.y*.9-mix(.95,1.8,uClose),-1.15));
 float dist=-ro.y/rd.y;vec3 p=ro+rd*dist;for(int i=0;i<3;i++){dist=(wave(p.xz)-ro.y)/rd.y;p=ro+rd*dist;}
 float e=.018;float h=wave(p.xz);vec3 n=normalize(vec3(h-wave(p.xz+vec2(e,0)),e,h-wave(p.xz+vec2(0,e))));
 vec3 reflection=sky(reflect(rd,n));vec3 sun=normalize(vec3(-.42,.65,-.25));float night=step(1.5,uLight);float dusk=step(.5,uLight)*(1.0-night);sun=normalize(mix(sun,vec3(-.55,.25,-.65),dusk));
 float fresnel=.025+.975*pow(1.0-max(0.0,dot(-rd,n)),5.0);
 vec3 deep=vec3(.013,.13,.19);if(uWater>.5)deep=vec3(.015,.29,.25);if(uWater>1.5)deep=vec3(.015,.27,.37);
 vec3 sand=vec3(.65,.66,.49);if(uWater>1.5){vec2 tile=fract((p.xz+n.xz*.7)*.52);float grout=(1.0-smoothstep(.014,.025,min(min(tile.x,1.0-tile.x),min(tile.y,1.0-tile.y))));sand=mix(vec3(.34,.68,.72),vec3(.12,.28,.32),grout*.65);}else{float grains=noise(p.xz*57.0);float dunes=sin(p.x*4.1+sin(p.z*1.7))*.05;sand*=.82+grains*.2+dunes;}
 float depth=mix(.25,1.8,uDepth);vec3 transmittance=exp(-vec3(.7,.19,.09)*depth*dist*.27);float ca=caustic(p.xz+n.xz*1.4);vec3 below=mix(deep,sand*vec3(.64,.87,.84),transmittance)*(.66+.4*max(0.,dot(n,sun)));below+=ca*transmittance*uCaustics*vec3(.46,.7,.56);
 vec3 color=mix(below,reflection,clamp(fresnel*uReflection,0.,.94));float spec=pow(max(0.0,dot(reflect(-sun,n),-rd)),110.0);color+=spec*mix(vec3(1.0,.99,.85),vec3(1.0,.55,.27),dusk)*uShimmer*1.8;
 color*=mix(1.0,.3,night);float vignette=1.0-.19*dot(uv/vec2(uAspect,1),uv/vec2(uAspect,1));color*=vignette;color=vec3(1.0)-exp(-color*1.25);color=pow(max(color,vec3(0)),vec3(.4545));gl_FragColor=vec4(color,1);
}

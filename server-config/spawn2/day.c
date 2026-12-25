// voxel preview renderer: sun, shadows, sky light, fog. usage: day vol W H L table ex ey ez yaw pitch fov w h ss sunyaw sunpitch fogdist out.ppm [ortho]
#include <stdio.h>
#include <stdlib.h>
#include <math.h>
#include <string.h>
typedef struct{float b[6],up[3],sd[3],a,glow;}Box; typedef struct{int n,full;Box *q;}Blk;
static unsigned short*V;static int W,H,L;static Blk*T;static unsigned char*C;static int cw,ch,cl;
#define ID(x,y,z) V[((size_t)(x)*H+(y))*L+(z)]
static inline unsigned h3(int x,int y,int z){unsigned h=x*374761393u+y*668265263u+z*2147483647u;h=(h^(h>>13))*1274126177u;return h^(h>>16);}
typedef struct{float t;int ax,sg;const Box*b;int x,y,z;}Hit;
static int trace(const float*o,const float*d,float tmax,Hit*h,int shadow,int skipwater,float*wat){
  float inv[3];int s[3];for(int i=0;i<3;i++){float q=fabsf(d[i])<1e-7f?1e-7f:d[i];inv[i]=1/q;s[i]=q>0?1:-1;}
  float t=0;int dim[3]={W,H,L};float t0=0,t1=tmax;int eax=1;
  for(int i=0;i<3;i++){float a=(0-o[i])*inv[i],b=(dim[i]-o[i])*inv[i];if(a>b){float c=a;a=b;b=c;}if(a>t0){t0=a;eax=i;}if(b<t1)t1=b;}
  if(t0>=t1)return 0;t=t0+1e-4f;int p[3];float tn[3];
  for(int i=0;i<3;i++){p[i]=(int)floorf(o[i]+d[i]*t);if(p[i]<0)p[i]=0;if(p[i]>=dim[i])p[i]=dim[i]-1;}
  int ax=eax;
  while(t<t1){
    if(!C[((p[0]>>3)*ch+(p[1]>>3))*cl+(p[2]>>3)]){ // skip empty brick
      float te=1e9;int ea=0;for(int i=0;i<3;i++){float e=((s[i]>0?((p[i]>>3)+1)*8:(p[i]>>3)*8)-o[i])*inv[i];if(e<te){te=e;ea=i;}}
      t=(te>t?te:t)+1e-4f;ax=ea;int ok=1;for(int i=0;i<3;i++){int po=p[i];p[i]=(int)floorf(o[i]+d[i]*t);if(s[i]>0?p[i]<po:p[i]>po)p[i]=po;if(i==ea){p[i]=s[i]>0?((int)roundf(o[i]+d[i]*te)):((int)roundf(o[i]+d[i]*te)-1);}if(p[i]<0||p[i]>=dim[i])ok=0;}
      if(!ok)return 0;continue;}
    for(int i=0;i<3;i++)tn[i]=((s[i]>0?p[i]+1:p[i])-o[i])*inv[i];
    int id=ID(p[0],p[1],p[2]);
    if(id){Blk*B=&T[id];
      if(B->full){ if(shadow)return 1; h->t=t;h->ax=ax;h->sg=-s[ax];h->b=B->q;h->x=p[0];h->y=p[1];h->z=p[2];return 1;}
      float best=1e9;int ba=0;const Box*bb=0;
      for(int k=0;k<B->n;k++){const Box*q=&B->q[k];
        if(q->a<.99f){ if(q->a>.7f&&q->a<.73f){ if(shadow||skipwater){ if(wat&&*wat>1e8f){float a=((p[1]+q->b[4])-o[1])*inv[1];*wat=a>t?a:t;} continue;} } else { unsigned r=h3(p[0]*7+(int)((o[0]+d[0]*t)*8),p[1]*5+(int)((o[1]+d[1]*t)*8),p[2]*3+(int)((o[2]+d[2]*t)*8))%1000; if(r>q->a*1000*(shadow?.8f:1.f))continue;} }
        float a0=-1e9,a1=1e9;int aa=0;for(int i=0;i<3;i++){float u=(p[i]+q->b[i]-o[i])*inv[i],v=(p[i]+q->b[i+3]-o[i])*inv[i];if(u>v){float c=u;u=v;v=c;}if(u>a0){a0=u;aa=i;}if(v<a1)a1=v;}
        if(a0<a1&&a1>0&&a0<best&&a0>-1e-3f){best=a0;ba=aa;bb=q;}}
      if(bb){ if(shadow)return 1; h->t=best;h->ax=ba;h->sg=-s[ba];h->b=bb;h->x=p[0];h->y=p[1];h->z=p[2];return 1;}}
    ax=tn[0]<tn[1]?(tn[0]<tn[2]?0:2):(tn[1]<tn[2]?1:2);t=tn[ax];p[ax]+=s[ax];if(p[ax]<0||p[ax]>=dim[ax])return 0;}
  return 0;}
static float S[3];static float FOG;
static void skyc(const float*d,float*c){float u=d[1]<0?0:d[1];float k=powf(1-u,3);c[0]=.30f+.55f*k;c[1]=.52f+.36f*k;c[2]=.88f+.07f*k;float sd=d[0]*S[0]+d[1]*S[1]+d[2]*S[2];if(sd>0){float g=powf(sd,60)*.5f+powf(sd,8)*.18f;c[0]+=g;c[1]+=g*.85f;c[2]+=g*.6f;}}
static void shade(const float*o,const float*d,float*c,int depth){Hit h;float wat=1e9;if(!trace(o,d,3000,&h,0,1,&wat)){skyc(d,c);if(wat<1e8f)goto water;return;}
  {float P[3],n[3]={0,0,0};n[h.ax]=h.sg;for(int i=0;i<3;i++)P[i]=o[i]+d[i]*h.t+n[i]*.003f;
  const float*k=h.ax==1&&h.sg>0?h.b->up:h.b->sd;float v=.9f+.2f*((h3(h.x*16+(int)((P[0]-h.x)*8),h.y*16+(int)((P[1]-h.y)*8),h.z*16+(int)((P[2]-h.z)*8))&255)/255.f);
  float a[3];for(int i=0;i<3;i++)a[i]=powf(k[i]/255.f,2.2f)*v;
  if(h.b->glow>0){for(int i=0;i<3;i++)c[i]=a[i]*2.2f+.1f;}
  else{float nd=n[0]*S[0]+n[1]*S[1]+n[2]*S[2];float su=0;Hit q;if(nd>0&&!trace(P,S,400,&q,1,0,0))su=nd;
    float sk=0;static const float dirs[5][3]={{0,1,0},{.8f,.5f,.3f},{-.7f,.5f,.5f},{.3f,.5f,-.8f},{-.4f,.6f,-.7f}};float tw=0;
    for(int m=0;m<5;m++){float D[3]={dirs[m][0]+n[0]*.6f,dirs[m][1]+n[1]*.6f,dirs[m][2]+n[2]*.6f};float l=sqrtf(D[0]*D[0]+D[1]*D[1]+D[2]*D[2]);for(int i=0;i<3;i++)D[i]/=l;float w=D[0]*n[0]+D[1]*n[1]+D[2]*n[2];if(w<=0)continue;tw+=w;if(!trace(P,D,14,&q,1,0,0))sk+=w;}
    sk=tw>0?sk/tw:0;sk=.18f+.82f*sk;c[0]=a[0]*(su*2.5f+sk*.55f);c[1]=a[1]*(su*2.25f+sk*.66f);c[2]=a[2]*(su*1.8f+sk*.85f);}
  float f=1-expf(-h.t/FOG);f*=f;float s[3];skyc(d,s);for(int i=0;i<3;i++)c[i]=c[i]*(1-f)+s[i]*f;}
  if(!(wat<h.t))return;
  water:{float dep=0;Hit g;if(trace(o,d,3000,&g,0,1,0))dep=g.t-wat;else dep=20;float ab=expf(-dep*.22f);float w[3]={.045f,.20f,.27f};for(int i=0;i<3;i++)c[i]=c[i]*ab*.8f+w[i]*(1-ab);
   if(depth<1&&d[1]<0){float P[3],D[3]={d[0],-d[1],d[2]},r[3];for(int i=0;i<3;i++)P[i]=o[i]+d[i]*wat;P[1]+=.01f;shade(P,D,r,1);float fr=.06f+.8f*powf(1-D[1],4);for(int i=0;i<3;i++)c[i]=c[i]*(1-fr)+r[i]*fr;}}
}
int main(int c,char**v){W=atoi(v[2]);H=atoi(v[3]);L=atoi(v[4]);size_t n=(size_t)W*H*L;V=malloc(n*2);FILE*f=fopen(v[1],"rb");if(fread(V,2,n,f)!=n)return 1;fclose(f);
  f=fopen(v[5],"r");int N;if(!fscanf(f,"%d",&N))return 1;T=calloc(N,sizeof(Blk));for(int i=0;i<N;i++){if(fscanf(f,"%d %d",&T[i].n,&T[i].full)!=2)return 2;T[i].q=calloc(T[i].n+1,sizeof(Box));for(int k=0;k<T[i].n;k++){float*q=(float*)&T[i].q[k];for(int j=0;j<14;j++)if(!fscanf(f,"%f",q+j))return 3;}}fclose(f);
  cw=(W+7)>>3;ch=(H+7)>>3;cl=(L+7)>>3;C=calloc((size_t)cw*ch*cl,1);for(int x=0;x<W;x++)for(int y=0;y<H;y++)for(int z=0;z<L;z++)if(ID(x,y,z))C[((x>>3)*ch+(y>>3))*cl+(z>>3)]=1;
  float e[3]={atof(v[6]),atof(v[7]),atof(v[8])},yaw=atof(v[9])*M_PI/180,pit=atof(v[10])*M_PI/180,fov=atof(v[11]);int w=atoi(v[12]),hh=atoi(v[13]),ss=atoi(v[14]);float sy=atof(v[15])*M_PI/180,sp=atof(v[16])*M_PI/180;FOG=atof(v[17]);int ortho=c>19;
  S[0]=cosf(sy)*cosf(sp);S[1]=sinf(sp);S[2]=sinf(sy)*cosf(sp);
  float F[3]={cosf(yaw)*cosf(pit),sinf(pit),sinf(yaw)*cosf(pit)},R[3]={-sinf(yaw),0,cosf(yaw)},U[3]={R[1]*F[2]-R[2]*F[1],R[2]*F[0]-R[0]*F[2],R[0]*F[1]-R[1]*F[0]};
  if(U[1]<0||(fabsf(U[1])<1e-6f&&0))for(int i=0;i<3;i++)U[i]=-U[i];
  float k=tanf(fov*M_PI/360);unsigned char*o=malloc((size_t)w*hh*3);
  #pragma omp parallel for schedule(dynamic,4)
  for(int y=0;y<hh;y++)for(int x=0;x<w;x++){float a[3]={0,0,0};for(int i=0;i<ss;i++)for(int j=0;j<ss;j++){float px=((x+(i+.5f)/ss)/w*2-1),py=(1-(y+(j+.5f)/ss)/hh*2)*hh/w;float O[3],D[3],q[3];
      if(ortho){for(int m=0;m<3;m++){O[m]=e[m]+(R[m]*px+U[m]*py)*fov/2;D[m]=F[m];}}else{for(int m=0;m<3;m++){O[m]=e[m];D[m]=F[m]+(R[m]*px+U[m]*py)*k;}float l=sqrtf(D[0]*D[0]+D[1]*D[1]+D[2]*D[2]);for(int m=0;m<3;m++)D[m]/=l;}
      shade(O,D,q,0);for(int m=0;m<3;m++)a[m]+=q[m];}
    for(int m=0;m<3;m++){float z=a[m]/(ss*ss)*1.05f;z=z*(2.51f*z+.03f)/(z*(2.43f*z+.59f)+.14f);z=z<0?0:z>1?1:z;o[(y*w+x)*3+m]=(unsigned char)(powf(z,1/2.2f)*255+.5f);}}
  f=fopen(v[18],"wb");fprintf(f,"P6\n%d %d\n255\n",w,hh);fwrite(o,1,(size_t)w*hh*3,f);fclose(f);return 0;}

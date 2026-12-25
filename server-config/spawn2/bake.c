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

static float S[3];
static unsigned short*CU,*CS; // colour index per palette entry (first box) for top / side
int main(int c,char**v){W=atoi(v[2]);H=atoi(v[3]);L=atoi(v[4]);size_t n=(size_t)W*H*L;V=malloc(n*2);FILE*f=fopen(v[1],"rb");if(fread(V,2,n,f)!=n)return 1;fclose(f);
  f=fopen(v[5],"r");int N;if(!fscanf(f,"%d",&N))return 1;T=calloc(N,sizeof(Blk));for(int i=0;i<N;i++){if(fscanf(f,"%d %d",&T[i].n,&T[i].full)!=2)return 2;T[i].q=calloc(T[i].n+1,sizeof(Box));for(int k=0;k<T[i].n;k++){float*q=(float*)&T[i].q[k];for(int j=0;j<14;j++)if(!fscanf(f,"%f",q+j))return 3;}}fclose(f);
  int *off=malloc(sizeof(int)*N);unsigned char*ci;{int t=0;for(int i=0;i<N;i++){off[i]=t;t+=T[i].n;}ci=malloc(t*2);f=fopen(v[6],"rb");if(fread(ci,1,t*2,f)!=(size_t)t*2)return 4;fclose(f);}
  unsigned char*kind=calloc(N,1);f=fopen(v[7],"rb");if(fread(kind,1,N,f)!=(size_t)N)return 5;fclose(f); // 1 leaves, 2 water
  cw=(W+7)>>3;ch=(H+7)>>3;cl=(L+7)>>3;C=calloc((size_t)cw*ch*cl,1);for(int x=0;x<W;x++)for(int y=0;y<H;y++)for(int z=0;z<L;z++)if(ID(x,y,z))C[((x>>3)*ch+(y>>3))*cl+(z>>3)]=1;
  float sy=atof(v[8])*M_PI/180,sp=atof(v[9])*M_PI/180;S[0]=cosf(sy)*cosf(sp);S[1]=sinf(sp);S[2]=sinf(sy)*cosf(sp);
  int TS=50;FILE*o=fopen(v[10],"wb");int tiles=((W+TS-1)/TS)*((L+TS-1)/TS);int*cnt=calloc(tiles,4);unsigned long long**buf=calloc(tiles,8);int*cap=calloc(tiles,4);
  #pragma omp parallel for schedule(dynamic,1)
  for(int t=0;t<tiles;t++){int tx=t/((L+TS-1)/TS),tz=t%((L+TS-1)/TS);
   for(int x=tx*TS;x<W&&x<(tx+1)*TS;x++)for(int z=tz*TS;z<L&&z<(tz+1)*TS;z++)for(int y=0;y<H;y++){int id=ID(x,y,z);if(!id)continue;Blk*B=&T[id];
    for(int k=0;k<B->n;k++){Box*q=&B->q[k];
     for(int a=0;a<3;a++)for(int g=0;g<2;g++){int p[3]={x,y,z};p[a]+=g?1:-1;float e=g?q->b[a+3]:q->b[a];int bound=g?e>.999f:e<.001f;
       if(kind[id]==2&&!(a==1&&g))continue;
       if(p[0]<0||p[1]<0||p[2]<0||p[0]>=W||p[1]>=H||p[2]>=L){if(bound&&!(a==1&&!g))continue;}
       else if(bound){int m=ID(p[0],p[1],p[2]);if(T[m].full)continue;if(kind[id]&&kind[m]==kind[id])continue;}
       int u=(a+1)%3,w=(a+2)%3;float cp[3]={x+(q->b[0]+q->b[3])/2,y+(q->b[1]+q->b[4])/2,z+(q->b[2]+q->b[5])/2};cp[a]=(a==0?x:a==1?y:z)+e+(g?.004f:-.004f);
       float nn[3]={0,0,0};nn[a]=g?1:-1;Hit hq;float nd=nn[0]*S[0]+nn[1]*S[1]+nn[2]*S[2];int sun=nd>0&&!trace(cp,S,400,&hq,1,0,0);
       static const float dirs[5][3]={{0,1,0},{.8f,.5f,.3f},{-.7f,.5f,.5f},{.3f,.5f,-.8f},{-.4f,.6f,-.7f}};float tw=0,sk=0;
       for(int m=0;m<5;m++){float D[3]={dirs[m][0]+nn[0]*.6f,dirs[m][1]+nn[1]*.6f,dirs[m][2]+nn[2]*.6f};float l=sqrtf(D[0]*D[0]+D[1]*D[1]+D[2]*D[2]);for(int i=0;i<3;i++)D[i]/=l;float ww=D[0]*nn[0]+D[1]*nn[1]+D[2]*nn[2];if(ww<=0)continue;tw+=ww;if(!trace(cp,D,14,&hq,1,0,0))sk+=ww;}
       int am=tw>0?(int)(sk/tw*15+.5f):0;
       int b0[3],sz[3];for(int i=0;i<3;i++){int P0=(i==0?x:i==1?y:z)*16;int lo=(int)roundf(q->b[i]*16),hi=(int)roundf(q->b[i+3]*16);if(hi<=lo)hi=lo+1;b0[i]=P0+lo;sz[i]=hi-lo;}
       if(g)b0[a]+=sz[a];
       unsigned long long r=0;r|=(unsigned long long)b0[0]|(unsigned long long)b0[2]<<13;r|=(unsigned long long)(a*2+g)<<26|(unsigned long long)sun<<29;
       unsigned hi=(unsigned)b0[1]|(unsigned)(sz[u]-1)<<12|(unsigned)(sz[w]-1)<<16|(unsigned)am<<20|(unsigned)ci[(off[id]+k)*2+((a==1&&g)?0:1)]<<24;r|=(unsigned long long)hi<<32;
       if(cnt[t]==cap[t]){cap[t]=cap[t]?cap[t]*2:4096;buf[t]=realloc(buf[t],cap[t]*8ull);}buf[t][cnt[t]++]=r;}}}}
  int head[4]={W,H,L,tiles};fwrite(head,4,4,o);fwrite(cnt,4,tiles,o);long tot=0;for(int t=0;t<tiles;t++){fwrite(buf[t],8,cnt[t],o);tot+=cnt[t];}fclose(o);printf("%ld faces\n",tot);return 0;}

// CaveKit Renderer: Voxel-Raytracer mit Minecraft-artigem farbigem Blocklicht.
// Aufruf: render vol.bin blocks.txt W H L mode(p|o) cx cy cz yaw pitch fov_or_width imgW imgH ss amb fogd out.ppm [cut.bin]
#include <stdio.h>
#include <stdlib.h>
#include <math.h>
#include <string.h>
#include <stdint.h>

typedef struct { float r,g,b,r2,g2,b2; int pat; float b0[3],b1[3]; float alpha; int emit,lcol,opaque,selflit,present; } Blk;
static int W,H,L; static uint16_t *vol; static Blk *blk; static int nblk;
static uint8_t *light[4]; static int16_t *cut = 0;
#define IDX(x,y,z) (((size_t)(x)*H + (size_t)(y))*L + (size_t)(z))

static inline uint32_t hsh(uint32_t a){ a^=a>>16; a*=0x7feb352dU; a^=a>>15; a*=0x846ca68bU; a^=a>>16; return a; }
static inline float rnd6(int x,int y,int z,int f,int u,int v){
  uint32_t h = hsh((uint32_t)x*73856093u ^ hsh((uint32_t)y*19349663u ^ hsh((uint32_t)z*83492791u ^ (uint32_t)f*2654435761u ^ hsh((uint32_t)u*97u + (uint32_t)v*6151u + 17u))));
  return (h & 0xFFFFFF) / 16777216.0f;
}

static void flood(int k){
  size_t N=(size_t)W*H*L; uint8_t *lt=light[k]; memset(lt,0,N);
  size_t cap=1u<<25, mask=cap-1, head=0, tail=0; uint32_t *q=malloc(cap*4);
  for(size_t i=0;i<N;i++){ Blk *b=&blk[vol[i]]; if(b->emit>0 && b->lcol==k){ lt[i]=b->emit; q[tail++&mask]=i; } }
  while(head<tail){
    uint32_t i=q[head++&mask]; int l=lt[i]; if(l<=1) continue;
    int z=i%L, y=(i/L)%H, x=i/((size_t)L*H);
    int nx[6]={x+1,x-1,x,x,x,x}, ny[6]={y,y,y+1,y-1,y,y}, nz[6]={z,z,z,z,z+1,z-1};
    for(int d=0;d<6;d++){
      if(nx[d]<0||ny[d]<0||nz[d]<0||nx[d]>=W||ny[d]>=H||nz[d]>=L) continue;
      size_t j=IDX(nx[d],ny[d],nz[d]); if(blk[vol[j]].opaque) continue;
      if(lt[j] < l-1){ lt[j]=l-1; q[tail++&mask]=j; }
    }
  }
  free(q);
}

static inline int solidcell(int x,int y,int z){
  if(x<0||y<0||z<0||x>=W||y>=H||z>=L) return 1;
  if(cut && y>cut[x*L+z]) return 0;
  return blk[vol[IDX(x,y,z)]].opaque;
}
static void sample_light(float px,float py,float pz,float out[4]){
  float fx=px-0.5f, fy=py-0.5f, fz=pz-0.5f; int x0=(int)floorf(fx), y0=(int)floorf(fy), z0=(int)floorf(fz);
  float tx=fx-x0, ty=fy-y0, tz=fz-z0; float acc[4]={0,0,0,0}; float wsum=0;
  for(int c=0;c<8;c++){
    int x=x0+(c&1), y=y0+((c>>1)&1), z=z0+((c>>2)&1);
    if(x<0||y<0||z<0||x>=W||y>=H||z>=L) continue;
    size_t i=IDX(x,y,z); if(blk[vol[i]].opaque && !(cut && y>cut[x*L+z])) continue;
    float w=((c&1)?tx:1-tx)*(((c>>1)&1)?ty:1-ty)*(((c>>2)&1)?tz:1-tz);
    for(int k=0;k<4;k++) acc[k]+=w*light[k][i]; wsum+=w;
  }
  for(int k=0;k<4;k++) out[k]= wsum>1e-4f? acc[k]/wsum : 0;
}
static float texfac(Blk *b,int x,int y,int z,int f,int u,int v,int *sec){
  *sec=0; float r=rnd6(x,y,z,f,u,v);
  switch(b->pat){
    case 1:{ int row=v/4, off=(row%2)*4; if(v%4==0 || (u+off)%8==0) return 0.62f;
             float bb=rnd6(x,y,z,f,(u+off)/8+50,row+50); return 0.86f+0.22f*bb+0.06f*(r-0.5f); }
    case 2:{ if(u%4==0||v%4==0) return 0.58f; float bb=rnd6(x,y,z,f,u/4+60,v/4+60); return 0.85f+0.25f*bb+0.06f*(r-0.5f); }
    case 3:{ if(u==0||v==0||u==15||v==15) return 0.74f; return 0.97f+0.06f*(r-0.5f); }
    case 4:{ int d=(int)fmaxf(fabsf(u-7.5f),fabsf(v-7.5f)); if(d==7||d==4||d==1) return 0.62f; return 0.98f+0.08f*(r-0.5f); }
    case 7: return 0.9f+0.15f*r;
    case 5:{ float s=rnd6(x,y,z,f,u/3+70,v/3+70); if(s<0.22f){ *sec=1; return 0.85f+0.3f*r; } return 0.85f+0.28f*r; }
    case 6:{ float bb=rnd6(x,y,z,f,u/4+80,(v+((u/4)%2)*2)/4+80); if(u%4==0 && r<0.7f) return 0.6f; if((v+((u/4)%2)*2)%4==0 && r<0.7f) return 0.62f; return 0.75f+0.38f*bb; }
    default:{ float bb=rnd6(x,y,z,f,u/5+90,v/5+90); return (0.84f+0.3f*r)*(0.93f+0.14f*bb); }
  }
}
static const float LC[4][3]={{1.0f,0.91f,0.8f},{0.74f,0.88f,1.0f},{0.88f,0.74f,1.0f},{0.8f,0.95f,0.86f}};
static float AMB=0.03f, FOGD=70.f; static int ORTHO=0;
static inline float bright(float l){ float f=l/15.f; float b=f/(4.f-3.f*f); return powf(b,0.62f); }

static void trace(float ox,float oy,float oz,float dx,float dy,float dz,float out[3]){
  // Clip auf Volumen
  float t0=0, t1=1e9f; float o[3]={ox,oy,oz}, d[3]={dx,dy,dz}, mx[3]={W,H,L};
  for(int a=0;a<3;a++){
    if(fabsf(d[a])<1e-9f){ if(o[a]<0||o[a]>mx[a]){ out[0]=out[1]=out[2]=0.01f; return;} continue; }
    float ta=(0-o[a])/d[a], tb=(mx[a]-o[a])/d[a]; if(ta>tb){float s=ta;ta=tb;tb=s;}
    if(ta>t0)t0=ta; if(tb<t1)t1=tb;
  }
  float bg[3]={0.012f,0.012f,0.02f};
  if(t0>t1){ memcpy(out,bg,12); return; }
  float ts=t0+1e-4f; int c[3]; for(int a=0;a<3;a++){ c[a]=(int)floorf(o[a]+d[a]*ts); if(c[a]<0)c[a]=0; if(c[a]>=mx[a])c[a]=mx[a]-1; }
  int step[3]; float tmax[3], tdel[3];
  for(int a=0;a<3;a++){
    if(d[a]>0){ step[a]=1; tmax[a]=(c[a]+1-o[a])/d[a]; tdel[a]=1/d[a]; }
    else if(d[a]<0){ step[a]=-1; tmax[a]=(c[a]-o[a])/d[a]; tdel[a]=-1/d[a]; }
    else { step[a]=0; tmax[a]=1e30f; tdel[a]=1e30f; }
  }
  for(int it=0; it<3000; it++){
    int x=c[0],y=c[1],z=c[2];
    if(x<0||y<0||z<0||x>=W||y>=H||z>=L) break;
    int skip = cut && y>cut[x*L+z];
    uint16_t id = skip?0:vol[IDX(x,y,z)];
    if(id){
      Blk *b=&blk[id];
      // Ray-Box im Zellraum
      float tn=-1e30f, tf=1e30f; int na=0; float lo[3]={x+b->b0[0],y+b->b0[1],z+b->b0[2]}, hi[3]={x+b->b1[0],y+b->b1[1],z+b->b1[2]};
      int ok=1;
      for(int a=0;a<3;a++){
        if(fabsf(d[a])<1e-9f){ if(o[a]<lo[a]||o[a]>hi[a]) ok=0; continue; }
        float ta=(lo[a]-o[a])/d[a], tb=(hi[a]-o[a])/d[a]; if(ta>tb){float s=ta;ta=tb;tb=s;}
        if(ta>tn){tn=ta;na=a;} if(tb<tf)tf=tb;
      }
      if(ok && tn<=tf && tf>0){
        float t=tn; float p[3]={o[0]+d[0]*t,o[1]+d[1]*t,o[2]+d[2]*t};
        int sg = d[na]>0?-1:1; int face=na*2+(sg>0);
        float uu,vv; if(na==0){uu=p[2];vv=p[1];} else if(na==1){uu=p[0];vv=p[2];} else {uu=p[0];vv=p[1];}
        int u=(int)floorf((uu-floorf(uu))*16), v=(int)floorf((vv-floorf(vv))*16); if(u>15)u=15; if(v>15)v=15; if(u<0)u=0; if(v<0)v=0;
        int pass = b->alpha<1.f && rnd6(x,y,z,face+11,u,v) >= b->alpha;
        if(b->pat==7) pass = !((u%5==2) || v==1 || v==14);
        if(!pass){
          int sec; float tf_=texfac(b,x,y,z,face,u,v,&sec);
          float al[3]={ (sec?b->r2:b->r)/255.f, (sec?b->g2:b->g)/255.f, (sec?b->b2:b->b)/255.f };
          float fs = na==1 ? (sg>0?1.0f:0.5f) : (na==2?0.8f:0.62f);
          float lt[4]; sample_light(p[0]+sg*(na==0)*0.5f, p[1]+sg*(na==1)*0.5f, p[2]+sg*(na==2)*0.5f, lt);
          float lr=AMB, lg=AMB, lb=AMB*1.15f;
          if(ORTHO){ float sun = na==1&&sg>0 ? 1.f : (na==0? 0.7f:0.85f); lr+=0.42f*sun; lg+=0.42f*sun; lb+=0.45f*sun; }
          for(int k=0;k<4;k++){ float s=bright(lt[k]); lr+=LC[k][0]*s; lg+=LC[k][1]*s; lb+=LC[k][2]*s; }
          if(b->selflit){ float s=0.55f+0.45f*bright(b->emit); lr=fmaxf(lr,s*1.1f); lg=fmaxf(lg,s); lb=fmaxf(lb,s); }
          float col[3]={al[0]*tf_*fs*lr, al[1]*tf_*fs*lg, al[2]*tf_*fs*lb};
          int nx_=x+sg*(na==0), ny_=y+sg*(na==1), nz_=z+sg*(na==2);
          int realair = nx_>=0&&ny_>=0&&nz_>=0&&nx_<W&&ny_<H&&nz_<L && !blk[vol[IDX(nx_,ny_,nz_)]].opaque;
          if(cut && b->opaque && !realair){ float g=0.16f+0.03f*tf_; col[0]=g; col[1]=g; col[2]=g*1.08f; }
          if(b->selflit){ for(int k=0;k<3;k++) col[k]=al[k]*tf_*(b->emit>=14?1.25f:1.05f)*(ORTHO?1:fmaxf(0.8f,fs)); }
          float dist = ORTHO? 0 : t;
          float fg = 1.f-expf(-dist/FOGD);
          for(int k=0;k<3;k++) out[k]=col[k]*(1-fg)+bg[k]*fg;
          return;
        }
      }
    }
    int a = tmax[0]<tmax[1] ? (tmax[0]<tmax[2]?0:2) : (tmax[1]<tmax[2]?1:2);
    c[a]+=step[a]; tmax[a]+=tdel[a];
  }
  memcpy(out,bg,12);
}

int main(int argc,char**argv){
  if(argc<19){ fprintf(stderr,"args\n"); return 1; }
  W=atoi(argv[3]); H=atoi(argv[4]); L=atoi(argv[5]);
  size_t N=(size_t)W*H*L; vol=malloc(N*2); FILE*f=fopen(argv[1],"rb"); fread(vol,2,N,f); fclose(f);
  f=fopen(argv[2],"r"); fscanf(f,"%d",&nblk); blk=calloc(nblk,sizeof(Blk));
  for(int i=0;i<nblk;i++){ Blk*b=&blk[i];
    fscanf(f,"%f %f %f %f %f %f %d %f %f %f %f %f %f %f %d %d %d %d %d",&b->r,&b->g,&b->b,&b->r2,&b->g2,&b->b2,&b->pat,&b->b0[0],&b->b0[1],&b->b0[2],&b->b1[0],&b->b1[1],&b->b1[2],&b->alpha,&b->emit,&b->lcol,&b->opaque,&b->selflit,&b->present); }
  fclose(f);
  ORTHO = argv[6][0]=='o';
  float cx=atof(argv[7]),cy=atof(argv[8]),cz=atof(argv[9]),yaw=atof(argv[10])*M_PI/180,pitch=atof(argv[11])*M_PI/180,fov=atof(argv[12]);
  int IW=atoi(argv[13]), IH=atoi(argv[14]), SS=atoi(argv[15]); AMB=atof(argv[16]); FOGD=atof(argv[17]);
  if(argc>19){ cut=malloc((size_t)W*L*2); f=fopen(argv[19],"rb"); fread(cut,2,(size_t)W*L,f); fclose(f); }
  for(int k=0;k<4;k++){ light[k]=malloc(N); flood(k); }
  float fw[3]={cosf(pitch)*cosf(yaw), sinf(pitch), cosf(pitch)*sinf(yaw)};
  float rt[3]={-sinf(yaw),0,cosf(yaw)}; // rechts
  float up[3]={rt[1]*fw[2]-rt[2]*fw[1], rt[2]*fw[0]-rt[0]*fw[2], rt[0]*fw[1]-rt[1]*fw[0]};
  if(up[1]<0){ for(int k=0;k<3;k++) up[k]=-up[k]; }
  unsigned char *img=malloc((size_t)IW*IH*3);
  float th=tanf(fov*M_PI/360.f);
  #pragma omp parallel for schedule(dynamic,4)
  for(int py=0;py<IH;py++) for(int px=0;px<IW;px++){
    float acc[3]={0,0,0};
    for(int sy=0;sy<SS;sy++) for(int sx=0;sx<SS;sx++){
      float u=((px+(sx+0.5f)/SS)/IW*2-1), v=(1-(py+(sy+0.5f)/SS)/IH*2)*IH/(float)IW;
      float o[3], d[3], col[3];
      if(ORTHO){ for(int k=0;k<3;k++){ o[k]=(k==0?cx:k==1?cy:cz)+ (rt[k]*u+up[k]*v)*fov*0.5f - fw[k]*600; d[k]=fw[k]; } }
      else { for(int k=0;k<3;k++){ o[k]= (k==0?cx:k==1?cy:cz); d[k]=fw[k]+(rt[k]*u+up[k]*v)*th; }
             float n=sqrtf(d[0]*d[0]+d[1]*d[1]+d[2]*d[2]); for(int k=0;k<3;k++) d[k]/=n; }
      trace(o[0],o[1],o[2],d[0],d[1],d[2],col);
      for(int k=0;k<3;k++) acc[k]+=col[k];
    }
    for(int k=0;k<3;k++){ float vv=acc[k]/(SS*SS); vv = vv/(1+0.25f*vv)*1.12f; if(vv>1)vv=1; img[((size_t)py*IW+px)*3+k]=(unsigned char)(powf(vv,1/1.15f)*255+0.5f); }
  }
  f=fopen(argv[18],"wb"); fprintf(f,"P6\n%d %d\n255\n",IW,IH); fwrite(img,1,(size_t)IW*IH*3,f); fclose(f);
  return 0;
}
